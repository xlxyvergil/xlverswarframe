package com.xlxyvergil.xlverswarframe.workbench;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import com.xlxyvergil.xlvlib.fusion.FusionData;
import com.xlxyvergil.xlvlib.fusion.FusionUpgradeUtil;
import com.xlxyvergil.xlvlib.modding.ModdingCapacity;
import com.xlxyvergil.xlvlib.modding.ModdingMetadata;
import com.xlxyvergil.xlvlib.modding.ModdingPolarity;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.contract.WorkbenchService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import java.util.*;

/** Trusted server-thread operations. Neither validation nor commit proves inventory ownership. */
public final class CandidateAdapter implements WorkbenchService {
    public static final CandidateAdapter INSTANCE = new CandidateAdapter();
    private static final String ALLOW = "xlverswarframe_applicability", GROUP = "xlverswarframe_exclusive_group";
    private static final String UNLOCKED = "xlverswarframe_unlocked", CAPACITY = "xlverswarframe_capacity";
    private static final Set<String> COMMON = Set.of("series", "translationKey", "rarity", "icon", "modelPredicateValue", "xlvlib_attribute_modifiers");
    private static final Set<String> FRAME = Set.of(UNLOCKED, CAPACITY, "xlverswarframe_initial_polarities");
    private static final Set<String> MOD = Set.of(ALLOW, GROUP, "slotGroups", "maxLevel", ModdingMetadata.JSON_KEY);
    private CandidateAdapter() {}

    public enum Status { OK, INVALID_HOST, UNKNOWN_VERSION, CORRUPT, LIMIT, UNKNOWN_CARD, INVALID_LEVEL,
        INVALID_LAYOUT, UNSUPPORTED_DECLARATION, POLARIZED_AURA, INAPPLICABLE, LOCKED, INVALID_ATTRIBUTES,
        INVALID_CONFIGURATION, OVER_CAPACITY, STALE, NO_SPACE }
    public record Contribution(int slot, ResourceLocation variant, StaticAttributeModifiers.Result attributes) {}
    public record Snapshot(Status status, List<ItemStack> cards, Map<Integer, ModdingPolarity> overrides,
                           List<ModdingPolarity> polarities, List<Contribution> contributions,
                           long used, long capacity, int unlockedMask) {
        public Snapshot {
            cards = copy(cards);
            overrides = Map.copyOf(overrides);
            polarities = List.copyOf(polarities);
            contributions = List.copyOf(contributions);
        }
        private Snapshot(Status error) { this(error, List.of(), Map.of(), List.of(), List.of(), 0, 0, 0); }
        private static List<ItemStack> copy(List<ItemStack> items) { return items.stream().map(ItemStack::copy).toList(); }
        @Override public List<ItemStack> cards() { return copy(cards); }
    }

    static boolean supported(JsonObject json, boolean frame) {
        return json != null && json.keySet().stream().allMatch(k -> COMMON.contains(k) || (frame ? FRAME : MOD).contains(k));
    }
    private static String fullId(JsonElement value) {
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) return null;
        String id = value.getAsString();
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed != null && !parsed.getPath().isEmpty() && parsed.toString().equals(id) ? id : null;
    }
    static Status applicability(JsonObject raw, String host) {
        if (!supported(raw, false) || raw.has(GROUP) && fullId(raw.get(GROUP)) == null) return Status.UNSUPPORTED_DECLARATION;
        if (!raw.has(ALLOW)) return Status.OK;
        if (!raw.get(ALLOW).isJsonArray()) return Status.UNSUPPORTED_DECLARATION;
        boolean found = false;
        for (JsonElement value : raw.getAsJsonArray(ALLOW)) {
            String id = fullId(value);
            if (id == null) return Status.UNSUPPORTED_DECLARATION;
            found |= host.equals(id);
        }
        return found ? Status.OK : Status.INAPPLICABLE;
    }
    static List<ModdingPolarity> effective(List<ModdingPolarity> defaults, Map<Integer, ModdingPolarity> overrides) {
        List<ModdingPolarity> result = new ArrayList<>(defaults);
        overrides.forEach(result::set);
        return List.copyOf(result);
    }
    static FusionData fusion(CompoundTag tag, int max, Rarity rarity, int ebc) {
        // FusionData.from delegates maxLevel to WeaponModItem. Use this source's cap and reject, never clamp.
        int level = tag.getInt(ModFormat.LEVEL);
        if (level < 0 || level > max || level == Integer.MAX_VALUE) return null;
        return new FusionData(level, rarity, max, ebc);
    }
    private static int integer(JsonElement value, int fallback) {
        if (value == null) return fallback;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber() || !value.getAsString().matches("[0-9]+")) return -1;
        try { return Integer.parseInt(value.getAsString()); } catch (NumberFormatException invalid) { return -1; }
    }
    public static boolean bounded(ItemStack stack) { return stack != null && ModFormat.bounded(stack.getTag()); }

    /** Only OK has usable cards or contributions. Even one unknown definition locks the entire layout. */
    public static Snapshot read(ItemStack host) {
        var frame = WarframeVariants.frame(host);
        if (frame == null || !frame.id().toString().equals(host.getTag().getString("xlcc_variant"))) return new Snapshot(Status.INVALID_HOST);
        var stored = ModFormat.read(host.getTag());
        if (stored.state() != ModFormat.State.OK) return new Snapshot(Status.valueOf(stored.state().name()));
        JsonObject layout = WarframeVariants.FRAMES.rawJson(frame.id());
        if (!supported(layout, true)) return new Snapshot(Status.UNSUPPORTED_DECLARATION);
        var defaults = WarframeVariants.initialPolarities(host);
        int capacity = integer(layout.get(CAPACITY), (int) ModdingCapacity.BASE_CAPACITY);
        if (defaults.size() != 10 || capacity < 0 || capacity > ModdingCapacity.MAX_COST) return new Snapshot(Status.INVALID_LAYOUT);
        var polarities = effective(defaults, stored.overrides());
        JsonElement unlocks = layout.get(UNLOCKED);
        if (unlocks != null && (!unlocks.isJsonArray() || unlocks.getAsJsonArray().size() != 10)) return new Snapshot(Status.INVALID_LAYOUT);
        List<CandidateRules.Slot> slots = new ArrayList<>();
        List<ItemStack> cards = new ArrayList<>();
        List<Contribution> contributions = new ArrayList<>();
        for (int i = 0; i < CandidateRules.SLOT_COUNT; i++) {
            boolean unlocked = true;
            if (unlocks != null) {
                JsonElement flag = unlocks.getAsJsonArray().get(i);
                if (!flag.isJsonPrimitive() || !flag.getAsJsonPrimitive().isBoolean()) return new Snapshot(Status.INVALID_LAYOUT);
                unlocked = flag.getAsBoolean();
            }
            CompoundTag saved = stored.cards().get(i);
            if (!unlocked && (saved != null || stored.overrides().containsKey(i))) return new Snapshot(Status.LOCKED);
            if (saved == null) {
                cards.add(ItemStack.EMPTY);
                slots.add(new CandidateRules.Slot(unlocked, null));
                continue;
            }
            ItemStack card = ItemStack.of(saved.copy());
            var def = WarframeVariants.mod(card);
            if (def == null || !saved.equals(card.save(new CompoundTag()))) return new Snapshot(Status.UNKNOWN_CARD);
            JsonObject raw = WarframeVariants.MODS.rawJson(def.id());
            Status allowed = applicability(raw, frame.id().toString());
            if (allowed != Status.OK) return new Snapshot(allowed);
            if (def.slotGroups().size() != 1 || !raw.has("slotGroups") || !raw.get("slotGroups").isJsonArray()
                    || raw.getAsJsonArray("slotGroups").size() != 1) return new Snapshot(Status.UNSUPPORTED_DECLARATION);
            CandidateRules.Kind kind = switch (def.slotGroups().iterator().next().toString()) {
                case "xlvlib:normal" -> CandidateRules.Kind.NORMAL;
                case "xlverswarframe:aura" -> CandidateRules.Kind.AURA;
                case "xlverswarframe:special" -> CandidateRules.Kind.SPECIAL;
                default -> null;
            };
            ModdingMetadata meta = ModdingMetadata.fromDefinitionJson(raw);
            if (kind == null || meta == null || raw.getAsJsonObject(ModdingMetadata.JSON_KEY).size() != 3) return new Snapshot(Status.UNSUPPORTED_DECLARATION);
            boolean aura = kind == CandidateRules.Kind.AURA;
            if (aura && (!meta.polarity().isNone() || !polarities.get(i).isNone())) return new Snapshot(Status.POLARIZED_AURA);
            Rarity rarity = card.getRarity();
            FusionData fusion = fusion(card.getTag(), def.maxLevel(), rarity, FusionUpgradeUtil.getEBC(rarity));
            if (fusion == null || integer(raw.get("maxLevel"), 0) != def.maxLevel()) return new Snapshot(Status.INVALID_LEVEL);
            long base = ModdingCapacity.baseCost(meta, fusion.level() + 1);
            long cost = ModdingCapacity.quote(base, meta.polarity(), polarities.get(i), true).actual();
            var resolved = StaticAttributeModifiers.resolveFromJson(def.id(), raw, fusion);
            if (resolved.status() == StaticAttributeModifiers.Status.INVALID) return new Snapshot(Status.INVALID_ATTRIBUTES);
            contributions.add(new Contribution(i, def.id(), resolved));
            cards.add(card);
            slots.add(new CandidateRules.Slot(unlocked, new CandidateRules.Card(def.id().toString(), fullId(raw.get(GROUP)),
                    kind, allowed == Status.OK, aura ? 0 : cost, aura ? cost : 0)));
        }
        return switch (CandidateRules.validate(slots, capacity)) {
            case INVALID -> new Snapshot(Status.INVALID_CONFIGURATION);
            case OVER_CAPACITY -> new Snapshot(Status.OVER_CAPACITY);
            case ACCEPT -> {
                long used = 0, total = capacity;
                int mask = 0;
                for (int i = 0; i < slots.size(); i++) {
                    if (slots.get(i).unlocked()) mask |= 1 << i;
                    var card = slots.get(i).card();
                    if (card != null) { used += card.cost(); total += card.auraCapacity(); }
                }
                yield new Snapshot(Status.OK, cards, stored.overrides(), polarities, contributions, used, total, mask);
            }
        };
    }

    @Override public Verdict validateCandidate(ItemStack currentHost, ItemStack candidateHost) {
        Status current = read(currentHost).status();
        if (current == Status.INVALID_HOST) return Verdict.INVALID_HOST;
        if (current != Status.OK) return Verdict.STALE_OR_CORRUPT;
        Status proposed = read(candidateHost).status();
        if (proposed == Status.INVALID_HOST) return Verdict.INVALID_HOST;
        if (!bounded(candidateHost)) return Verdict.STALE_OR_CORRUPT;
        ItemStack left = currentHost.copy(), right = candidateHost.copy();
        left.removeTagKey(ModFormat.KEY);
        right.removeTagKey(ModFormat.KEY);
        if (!ItemStack.matches(left, right)) return Verdict.STALE_OR_CORRUPT;
        return switch (proposed) {
            case OK -> Verdict.ACCEPT;
            case OVER_CAPACITY -> Verdict.OVER_CAPACITY;
            case CORRUPT, UNKNOWN_VERSION, LIMIT -> Verdict.STALE_OR_CORRUPT;
            default -> Verdict.INVALID_CONFIGURATION;
        };
    }

    /** One tag swap on success. Server session supplies owned cards and pays any polarization cost.
     * For previews call on a detached host copy. This never moves inventory or emits notifications. */
    public static Status commit(ItemStack live, ItemStack expected, List<ItemStack> cards, Map<Integer, ModdingPolarity> overrides) {
        Status current = read(live).status();
        if (current != Status.OK) return current;
        if (!bounded(expected) || !ItemStack.matches(live, expected)) return Status.STALE;
        if (cards == null || cards.size() != 10 || overrides == null || overrides.size() > 10) return Status.INVALID_CONFIGURATION;
        for (var entry : overrides.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || !entry.getValue().isSelectable()) return Status.INVALID_CONFIGURATION;
        }
        Map<Integer, CompoundTag> items = new HashMap<>();
        for (int i = 0; i < 10; i++) {
            ItemStack card = cards.get(i);
            if (card == ItemStack.EMPTY) continue;
            if (!bounded(card) || WarframeVariants.mod(card) == null) return Status.UNKNOWN_CARD;
            items.put(i, card.save(new CompoundTag()));
        }
        CompoundTag staged = ModFormat.stage(live.getTag(), items, overrides);
        if (staged == null) return Status.CORRUPT;
        ItemStack proposed = live.copy();
        proposed.setTag(staged);
        Status status = read(proposed).status();
        if (status != Status.OK) return status;
        if (!ItemStack.matches(live, expected)) return Status.STALE;
        live.setTag(staged);
        return Status.OK;
    }
}
