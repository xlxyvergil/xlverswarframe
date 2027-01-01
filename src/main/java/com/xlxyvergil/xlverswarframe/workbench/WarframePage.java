package com.xlxyvergil.xlverswarframe.workbench;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.content.WarframeItems;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.contract.WorkbenchService.Verdict;
import com.xlxyvergil.xlverswarframe.equipment.UmbralSet;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import com.xlxyvergil.xlvlib.modding.ModdingPolarity;
import com.xlxyvergil.xlvlib.util.AttributeHelper;
import com.xlxyvergil.xlvlib.util.ItemNbtHelper;
import com.xlxyvergil.xlvlib.workbench.menu.NativeHostAdapter;
import com.xlxyvergil.xlvlib.workbench.menu.NativePage;
import com.xlxyvergil.xlvlib.workbench.menu.TeshinPages;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.xlxyvergil.xlverswarframe.workbench.CandidateRules.*;

/** A local shape and pure proposals. Lib alone publishes, debits and returns items. */
public final class WarframePage implements NativeHostAdapter {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "bench");
    public static final WarframePage INSTANCE = new WarframePage();
    private Object frames, mods, token;
    private WarframePage() {}

    public static void register() {
        List<NativePage.SlotSpec> specs = new ArrayList<>();
        for (int i = 0; i < SLOT_COUNT; i++) {
            String group = i < NORMAL_SLOTS ? "normal" : i == AURA_SLOT ? "aura" : i == SPECIAL_SLOT ? "special" : "arcane";
            int index = i < NORMAL_SLOTS ? i : Math.max(0, i - ARCANE_START);
            specs.add(new NativePage.SlotSpec(i,
                    ResourceLocation.fromNamespaceAndPath(i < NORMAL_SLOTS ? "xlvlib" : Xlverswarframe.MODID, group),
                    index, i < ARCANE_START, "bench.xlverswarframe." + group));
        }
        TeshinPages.registerNative(new NativePage(ID, "menu.xlverswarframe.bench", 64, specs, INSTANCE));
    }

    @Override public net.minecraft.world.item.Item catalyzeMaterial() {
        return WarframeItems.REACTOR.get();
    }

    @Override public boolean accepts(ItemStack host) {
        return host != null && !host.isEmpty() && host.getCount() == 1 && host.getItem() == WarframeItems.WARFRAME.get();
    }

    @Override public synchronized Object generation() {
        var nextFrames = WarframeVariants.FRAMES.variants();
        var nextMods = WarframeVariants.MODS.variants();
        if (frames != nextFrames || mods != nextMods) {
            frames = nextFrames;
            mods = nextMods;
            token = new Object();
        }
        return token;
    }

    @Override public HostView inspect(ItemStack host) {
        if (!accepts(host)) return new HostView(Status.INVALID_HOST, List.of(), 0, 0, false);
        var snapshot = CandidateAdapter.read(host);
        if (snapshot.status() != CandidateAdapter.Status.OK) return new HostView(Status.READ_ONLY, List.of(), 0, 0, false);
        List<SlotView> slots = new ArrayList<>();
        var cards = snapshot.cards();
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots.add(new SlotView(cards.get(i), (snapshot.unlockedMask() & (1 << i)) == 0,
                    snapshot.polarities().get(i), snapshot.quotes().get(i), i == AURA_SLOT ? snapshot.auraBonus() : 0));
        }
        return new HostView(Status.OK, slots, snapshot.used(), snapshot.capacity(), snapshot.catalyzed());
    }

    private static Proposal reject(Status status) { return new Proposal(status, ItemStack.EMPTY, -1); }

    /** Read-only frame base plus every installed card, aggregated per attribute for the panel's left column. */
    @Override public List<Stat> stats(ItemStack host) {
        if (!accepts(host)) return List.of();
        var definition = WarframeVariants.frame(host);
        var snapshot = CandidateAdapter.read(host);
        if (definition == null || snapshot.status() != CandidateAdapter.Status.OK) return List.of();
        Map<Holder<Attribute>, Double> flat = new LinkedHashMap<>(), scaled = new LinkedHashMap<>();
        add(flat, scaled, StaticAttributeModifiers.resolveFromJson(definition.id(),
                WarframeVariants.FRAMES.rawJson(definition.id()), null));
        boolean umbral = UmbralSet.twoPieceActive(snapshot.contributions().stream()
                .map(CandidateAdapter.Contribution::variant).toList());
        for (var contribution : snapshot.contributions()) {
            var attributes = umbral && UmbralSet.isMember(contribution.variant())
                    ? UmbralSet.scale(contribution.attributes(), UmbralSet.TWO_PIECE_MULTIPLIER)
                    : contribution.attributes();
            add(flat, scaled, attributes);
        }
        List<Stat> result = new ArrayList<>();
        for (var entry : flat.entrySet()) {
            if (Double.isFinite(entry.getValue()) && entry.getValue() != 0.0D)
                result.add(new Stat(entry.getKey(), entry.getValue(), StatFormat.FLAT));
        }
        for (var entry : scaled.entrySet()) {
            if (Double.isFinite(entry.getValue()) && entry.getValue() != 0.0D)
                result.add(new Stat(entry.getKey(), entry.getValue(), StatFormat.PERCENT));
        }
        return List.copyOf(result);
    }

    private static void add(Map<Holder<Attribute>, Double> flat, Map<Holder<Attribute>, Double> scaled,
                            StaticAttributeModifiers.Result result) {
        if (result == null || !result.isValid()) return;
        for (var value : result.modifiers()) {
            Holder<Attribute> attribute = AttributeHelper.resolveAttribute(value.declaration().attributeId().toString());
            if (attribute == null || !Double.isFinite(value.amount())) continue;
            var totals = value.declaration().operation() == StaticAttributeModifiers.Operation.ADD_VALUE
                    ? flat : scaled;
            totals.merge(attribute, value.amount(), Double::sum);
        }
    }

    @Override public Proposal stage(ItemStack expected, Edit edit) {
        var before = inspect(expected);
        if (before.status() != Status.OK) return reject(before.status());
        var data = ModFormat.read(ItemNbtHelper.getTag(expected));
        var cards = new HashMap<>(data.cards());
        var overrides = new HashMap<>(data.overrides());
        boolean catalyzed = before.catalyzed();
        if (edit instanceof Catalyze) {
            if (catalyzed) return reject(Status.ALREADY_CATALYZED);
            catalyzed = true;
        } else {
            int target = edit instanceof Replace r ? r.ordinal() : edit instanceof Polarize p ? p.ordinal() : -1;
            if (target < 0 || target >= SLOT_COUNT) return reject(Status.INVALID_SLOT);
            var slot = before.slots().get(target);
            if (slot.locked()) return reject(Status.LOCKED);
            if (edit instanceof Replace replace) {
                ItemStack card = replace.card();
                if (ItemStack.matches(card, slot.card())) return reject(Status.NO_CHANGE);
                if (card.isEmpty()) cards.remove(target);
                else {
                    if (!CandidateAdapter.bounded(card) || WarframeVariants.mod(card) == null) return reject(Status.INVALID_CARD);
                    cards.put(target, StackNbt.save(card));
                }
            } else if (edit instanceof Polarize polarize) {
                var polarity = polarize.polarity();
                if (target >= ARCANE_START || polarity == null || !polarity.isSelectable()) return reject(Status.INVALID_SLOT);
                if (slot.polarity() == polarity) return reject(Status.NO_CHANGE);
                overrides.put(target, polarity);
            }
        }
        var proposed = validate(expected, cards, overrides, catalyzed, -1);
        if (proposed.status() == Status.OVER_CAPACITY && edit instanceof Polarize p
                && before.slots().get(p.ordinal()).quote().countsTowardCapacity()) {
            cards.remove(p.ordinal());
            return validate(expected, cards, overrides, catalyzed, p.ordinal());
        }
        return proposed;
    }

    // The maps start as exact serialized copies. Compare the entire intended delta after ItemStack round-trip.
    private static Proposal validate(ItemStack expected, Map<Integer, CompoundTag> cards,
                                     Map<Integer, ModdingPolarity> overrides, boolean catalyzed, int unload) {
        var tag = ModFormat.stage(ItemNbtHelper.getTag(expected), cards, overrides, catalyzed);
        if (tag == null) return reject(Status.INVALID_STATE);
        var candidate = expected.copy();
        ItemNbtHelper.setTag(candidate, tag);
        var verdict = CandidateAdapter.INSTANCE.validateCandidate(expected, candidate);
        if (verdict == Verdict.OVER_CAPACITY) return reject(Status.OVER_CAPACITY);
        if (verdict != Verdict.ACCEPT) return reject(Status.INVALID_CARD);
        var restored = StackNbt.parse(StackNbt.save(candidate));
        if (!ItemStack.matches(candidate, restored)) return reject(Status.INVALID_STATE);
        var readback = ModFormat.read(ItemNbtHelper.getTag(restored));
        if (readback.state() != ModFormat.State.OK || !cards.equals(readback.cards())
                || !overrides.equals(readback.overrides()) || readback.catalyzed() != catalyzed
                || ItemNbtHelper.getTag(restored).getCompound(ModFormat.KEY).getInt("version") != 2) return reject(Status.INVALID_STATE);
        return new Proposal(Status.OK, candidate, unload);
    }
}
