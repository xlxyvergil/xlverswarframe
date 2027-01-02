package com.xlxyvergil.xlverswarframe.workbench;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import com.xlxyvergil.xlvlib.fusion.FusionData;
import com.xlxyvergil.xlvlib.fusion.FusionUpgradeUtil;
import com.xlxyvergil.xlvlib.modding.ModdingCapacity;
import com.xlxyvergil.xlvlib.modding.ModdingMetadata;
import com.xlxyvergil.xlvlib.modding.ModdingPolarity;
import com.xlxyvergil.xlvlib.weapon.api.WeaponModDefinitionHeader;
import com.xlxyvergil.xlvlib.registry.LibRarities;
import com.xlxyvergil.xlvlib.util.ItemNbtHelper;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.contract.WorkbenchService;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import java.util.*;

/** Trusted server-thread operations. Read-only; inventory ownership is enforced by Lib. */
public final class CandidateAdapter implements WorkbenchService {
    public static final CandidateAdapter INSTANCE = new CandidateAdapter();
    private static final String ALLOW = "xlverswarframe_applicability";
    private static final String UNLOCKED = "xlverswarframe_unlocked", CAPACITY = "xlverswarframe_capacity";
    private static final Set<String> COMMON = Set.of("series", "translationKey", "rarity", "icon", "modelPredicateValue", "xlvlib_attribute_modifiers");
    private static final Set<String> FRAME = Set.of(UNLOCKED, CAPACITY, "xlverswarframe_initial_polarities");
    private static final Set<String> MOD = Set.of(ALLOW, "slotGroup", "group", "maxLevel", ModdingMetadata.JSON_KEY);
    private CandidateAdapter() {}

    public enum Status { OK, INVALID_HOST, UNKNOWN_VERSION, CORRUPT, LIMIT, UNKNOWN_CARD, INVALID_LEVEL,
        INVALID_LAYOUT, UNSUPPORTED_DECLARATION, INAPPLICABLE, LOCKED, INVALID_ATTRIBUTES,
        INVALID_CONFIGURATION, OVER_CAPACITY }
    public record Contribution(int slot, ResourceLocation variant, StaticAttributeModifiers.Result attributes) {}
    public record Snapshot(Status status, List<ItemStack> cards, Map<Integer, ModdingPolarity> overrides,
                           List<ModdingPolarity> polarities, List<Contribution> contributions,
                           long used, long capacity, int unlockedMask, boolean catalyzed,
                           List<ModdingCapacity.SlotQuote> quotes, long auraBonus) {
        public Snapshot {
            cards = copy(cards);
            overrides = Map.copyOf(overrides);
            polarities = List.copyOf(polarities);
            contributions = List.copyOf(contributions);
            quotes = List.copyOf(quotes);
        }
        private Snapshot(Status error) { this(error, List.of(), Map.of(), List.of(), List.of(), 0, 0, 0, false, List.of(), 0); }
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
        if (!supported(raw, false)) return Status.UNSUPPORTED_DECLARATION;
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
    public static boolean bounded(ItemStack stack) {
        return stack != null && !stack.isEmpty() && ModFormat.bounded(ItemNbtHelper.getTag(stack));
    }

    /** Only OK has usable cards or contributions. Even one unknown definition locks the entire layout. */
    public static Snapshot read(ItemStack host) {
        var frame = WarframeVariants.frame(host);
        if (frame == null || !frame.id().toString().equals(ItemNbtHelper.getTag(host).getString("xlvlib_variant"))) return new Snapshot(Status.INVALID_HOST);
        var stored = ModFormat.read(ItemNbtHelper.getTag(host));
        if (stored.state() != ModFormat.State.OK) return new Snapshot(Status.valueOf(stored.state().name()));
        JsonObject layout = WarframeVariants.FRAMES.rawJson(frame.id());
        if (!supported(layout, true)) return new Snapshot(Status.UNSUPPORTED_DECLARATION);
        var defaults = WarframeVariants.initialPolarities(host);
        int capacity = integer(layout.get(CAPACITY), (int) ModdingCapacity.BASE_CAPACITY);
        if (defaults.size() != CandidateRules.SLOT_COUNT || capacity < 0 || capacity > ModdingCapacity.MAX_COST) return new Snapshot(Status.INVALID_LAYOUT);
        var polarities = effective(defaults, stored.overrides());
        JsonElement unlocks = layout.get(UNLOCKED);
        if (unlocks != null && (!unlocks.isJsonArray() || unlocks.getAsJsonArray().size() != CandidateRules.SLOT_COUNT)) return new Snapshot(Status.INVALID_LAYOUT);
        long baseCapacity = stored.catalyzed() ? 2L * capacity : capacity;
        List<ModdingCapacity.SlotQuote> quotes = new ArrayList<>();
        List<CandidateRules.Slot> slots = new ArrayList<>();
        List<ItemStack> cards = new ArrayList<>();
        List<Contribution> contributions = new ArrayList<>();
        for (int i = 0; i < CandidateRules.SLOT_COUNT; i++) {
            boolean unlocked = true;
            if (unlocks != null && i < unlocks.getAsJsonArray().size()) {
                JsonElement flag = unlocks.getAsJsonArray().get(i);
                if (!flag.isJsonPrimitive() || !flag.getAsJsonPrimitive().isBoolean()) return new Snapshot(Status.INVALID_LAYOUT);
                unlocked = flag.getAsBoolean();
            }
            CompoundTag saved = stored.cards().get(i);
            if (!unlocked && (saved != null || stored.overrides().containsKey(i))) return new Snapshot(Status.LOCKED);
            if (saved == null) {
                cards.add(ItemStack.EMPTY);
                quotes.add(ModdingCapacity.SlotQuote.EMPTY);
                slots.add(new CandidateRules.Slot(unlocked, null));
                continue;
            }
            ItemStack card = StackNbt.parse(saved.copy());
            var def = WarframeVariants.mod(card);
            if (def == null || !saved.equals(StackNbt.save(card))) return new Snapshot(Status.UNKNOWN_CARD);
            JsonObject raw = WarframeVariants.MODS.rawJson(def.id());
            if (raw == null) return new Snapshot(Status.UNKNOWN_CARD);
            Status allowed = applicability(raw, frame.id().toString());
            if (allowed != Status.OK) return new Snapshot(allowed);
            WeaponModDefinitionHeader header;
            try {
                header = WeaponModDefinitionHeader.parse(def.id(), raw);
            } catch (RuntimeException invalid) {
                return new Snapshot(Status.UNSUPPORTED_DECLARATION);
            }
            ResourceLocation slotGroup = header.identity().slotGroupId();
            CandidateRules.Kind kind = switch (slotGroup.toString()) {
                case "xlverswarframe:normal" -> CandidateRules.Kind.NORMAL;
                case "xlverswarframe:aura" -> CandidateRules.Kind.AURA;
                case "xlverswarframe:special" -> CandidateRules.Kind.SPECIAL;
                case "xlverswarframe:arcane" -> CandidateRules.Kind.ARCANE;
                default -> null;
            };
            ModdingMetadata meta = ModdingMetadata.fromDefinitionJson(raw);
            if (kind == null || meta == null || raw.getAsJsonObject(ModdingMetadata.JSON_KEY).size() != 3) return new Snapshot(Status.UNSUPPORTED_DECLARATION);
            boolean aura = kind == CandidateRules.Kind.AURA;
            boolean arcane = kind == CandidateRules.Kind.ARCANE;
            if (arcane && !meta.polarity().isNone()) return new Snapshot(Status.INVALID_CONFIGURATION);
            Rarity rarity = LibRarities.get(def.rarityId());
            if (rarity == null) rarity = Rarity.COMMON;
            FusionData fusion = fusion(ItemNbtHelper.getTag(card), def.maxLevel(), rarity, FusionUpgradeUtil.getEBC(rarity));
            if (fusion == null || integer(raw.get("maxLevel"), 0) != def.maxLevel()) return new Snapshot(Status.INVALID_LEVEL);
            long base = ModdingCapacity.baseCost(meta, fusion.level() + 1);
            var quote = ModdingCapacity.quote(base, meta.polarity(), polarities.get(i), !aura && !arcane);
            quotes.add(quote);
            long bonus = aura ? auraBonus(base, meta.polarity(), polarities.get(i)) : 0;
            var resolved = StaticAttributeModifiers.resolveFromJson(def.id(), raw, fusion);
            if (resolved.status() == StaticAttributeModifiers.Status.INVALID) return new Snapshot(Status.INVALID_ATTRIBUTES);
            contributions.add(new Contribution(i, def.id(), resolved));
            cards.add(card);
            var itemKey = BuiltInRegistries.ITEM.getKey(card.getItem());
            if (itemKey == null || !itemKey.equals(slotGroup)) return new Snapshot(Status.UNKNOWN_CARD);
            slots.add(new CandidateRules.Slot(unlocked, new CandidateRules.Card(def.id().toString(), header.groupKey().toString(),
                    kind, true, quote.actual(), bonus)));
        }
        return switch (CandidateRules.validate(slots, baseCapacity)) {
            case INVALID -> new Snapshot(Status.INVALID_CONFIGURATION);
            case OVER_CAPACITY -> new Snapshot(Status.OVER_CAPACITY);
            case ACCEPT -> {
                long used = 0, total = baseCapacity;
                int mask = 0;
                for (int i = 0; i < slots.size(); i++) {
                    if (slots.get(i).unlocked()) mask |= 1 << i;
                    var card = slots.get(i).card();
                    if (card != null) { used += card.cost(); total += card.auraCapacity(); }
                }
                yield new Snapshot(Status.OK, cards, stored.overrides(), polarities, contributions, used, total, mask,
                        stored.catalyzed(), quotes, total - baseCapacity);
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
        ItemNbtHelper.updateTag(left, tag -> tag.remove(ModFormat.KEY));
        ItemNbtHelper.updateTag(right, tag -> tag.remove(ModFormat.KEY));
        if (!ItemStack.matches(left, right)) return Verdict.STALE_OR_CORRUPT;
        return switch (proposed) {
            case OK -> Verdict.ACCEPT;
            case OVER_CAPACITY -> Verdict.OVER_CAPACITY;
            case CORRUPT, UNKNOWN_VERSION, LIMIT -> Verdict.STALE_OR_CORRUPT;
            default -> Verdict.INVALID_CONFIGURATION;
        };
    }

    static long auraBonus(long base, ModdingPolarity card, ModdingPolarity slot) {
        if (base < 0 || base > ModdingCapacity.MAX_COST) throw new IllegalArgumentException("invalid aura base");
        if (card.isNone() || slot.isNone()) return base;
        return card == slot ? base * 2L : base * 4L / 5L;
    }
}
