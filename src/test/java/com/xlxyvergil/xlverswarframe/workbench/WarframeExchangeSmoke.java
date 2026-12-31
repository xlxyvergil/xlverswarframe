package com.xlxyvergil.xlverswarframe.workbench;

import com.xlxyvergil.xlvlib.modding.ModdingPolarity;
import net.minecraft.nbt.CompoundTag;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** W-specific pure checks: current 12-slot v2 format, aura math and arcane admission. */
public final class WarframeExchangeSmoke {
    private WarframeExchangeSmoke() {}
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }

    static void run(CompoundTag frame, CompoundTag card) {
        // Aura capacity rule: none on either side is base, equal polarities double, mismatched is floor(4/5).
        check(CandidateAdapter.auraBonus(5, ModdingPolarity.NONE, ModdingPolarity.NONE) == 5);
        check(CandidateAdapter.auraBonus(5, ModdingPolarity.MADURAI, ModdingPolarity.NONE) == 5);
        check(CandidateAdapter.auraBonus(5, ModdingPolarity.NONE, ModdingPolarity.MADURAI) == 5);
        check(CandidateAdapter.auraBonus(5, ModdingPolarity.MADURAI, ModdingPolarity.MADURAI) == 10);
        check(CandidateAdapter.auraBonus(5, ModdingPolarity.MADURAI, ModdingPolarity.VAZARIN) == 4);
        check(CandidateAdapter.auraBonus(9, ModdingPolarity.MADURAI, ModdingPolarity.VAZARIN) == 7);
        check(CandidateAdapter.auraBonus(0, ModdingPolarity.MADURAI, ModdingPolarity.VAZARIN) == 0);
        check(CandidateAdapter.auraBonus(60, ModdingPolarity.UMBRA, ModdingPolarity.UMBRA) == 120);

        // Only the current v2 12-slot format is writable; old v1 / ten-slot data stays read-only.
        CompoundTag old = frame.copy();
        CompoundTag root = new CompoundTag(), cards = new CompoundTag(), overrides = new CompoundTag();
        root.putInt("version", 1);
        cards.put("0", card.copy());
        overrides.putString("1", "vazarin");
        root.put("cards", cards);
        root.put("overrides", overrides);
        old.put(ModFormat.KEY, root);
        check(ModFormat.read(old).state() == ModFormat.State.UNKNOWN_VERSION);
        check(ModFormat.stage(old, Map.of(), Map.of(), false) == null);
        check(old.getCompound(ModFormat.KEY).getInt("version") == 1);

        CompoundTag stored = ModFormat.stage(frame, Map.of(0, card.copy()), Map.of(1, ModdingPolarity.VAZARIN), false);
        check(stored != null);
        var rootV2 = stored.getCompound(ModFormat.KEY);
        check(rootV2.getInt("version") == 2 && rootV2.contains("catalyzed", 1)
                && ModFormat.read(stored).cards().keySet().equals(java.util.Set.of(0)));
        CompoundTag catalyzed = ModFormat.stage(frame, Map.of(0, card.copy()), Map.of(1, ModdingPolarity.VAZARIN), true);
        check(catalyzed != null && ModFormat.read(catalyzed).catalyzed());

        // Twelve ordinals are writable; two-digit overrides and out-of-range card slots are not.
        check(ModFormat.stage(frame, Map.of(10, card.copy(), 11, card.copy()), Map.of(), false) != null);
        check(ModFormat.stage(frame, Map.of(12, card.copy()), Map.of(), false) == null);
        check(ModFormat.stage(frame, Map.of(), Map.of(10, ModdingPolarity.MADURAI), false) == null);
        CompoundTag corrupt = catalyzed.copy();
        corrupt.getCompound(ModFormat.KEY).putByte("catalyzed", (byte) 2);
        check(ModFormat.read(corrupt).state() == ModFormat.State.CORRUPT);
        corrupt.getCompound(ModFormat.KEY).putBoolean("catalyzed", true);
        corrupt.getCompound(ModFormat.KEY).remove("catalyzed");
        check(ModFormat.read(corrupt).state() == ModFormat.State.CORRUPT);
        CompoundTag badSlot = catalyzed.copy();
        badSlot.getCompound(ModFormat.KEY).getCompound("cards").put("12", card.copy());
        check(ModFormat.stage(badSlot, Map.of(), Map.of(), false) == null);

        // Candidate rules: arcanes cost nothing and carry no aura capacity, duplicates are rejected by id.
        List<CandidateRules.Slot> slots = empty();
        var normal = new CandidateRules.Card("test:normal", "test:family", CandidateRules.Kind.NORMAL, true, 12, 0);
        var arcaneA = new CandidateRules.Card("test:arcane_a", null, CandidateRules.Kind.ARCANE, true, 0, 0);
        var arcaneB = new CandidateRules.Card("test:arcane_b", null, CandidateRules.Kind.ARCANE, true, 0, 0);
        var aura = new CandidateRules.Card("test:aura", null, CandidateRules.Kind.AURA, true, 0, 5);
        slots.set(0, new CandidateRules.Slot(true, normal));
        slots.set(8, new CandidateRules.Slot(true, aura));
        slots.set(10, new CandidateRules.Slot(true, arcaneA));
        slots.set(11, new CandidateRules.Slot(true, arcaneB));
        expect(CandidateRules.Result.ACCEPT, slots, 10);
        slots.set(10, new CandidateRules.Slot(true, arcaneA));
        expect(CandidateRules.Result.ACCEPT, slots, 10);
        slots.set(11, new CandidateRules.Slot(true, arcaneA));
        expect(CandidateRules.Result.INVALID, slots, 10);
        slots.set(11, new CandidateRules.Slot(true, normal));
        expect(CandidateRules.Result.INVALID, slots, 10);
        slots.set(10, new CandidateRules.Slot(true, aura));
        expect(CandidateRules.Result.INVALID, slots, 10);
        slots.set(10, new CandidateRules.Slot(true, new CandidateRules.Card("test:paid", null, CandidateRules.Kind.ARCANE, true, 1, 0)));
        expect(CandidateRules.Result.INVALID, slots, 10);
        slots.set(10, new CandidateRules.Slot(true, new CandidateRules.Card("test:grants", null, CandidateRules.Kind.ARCANE, true, 0, 5)));
        expect(CandidateRules.Result.INVALID, slots, 10);
        // An aura card can never occupy an ordinary slot.
        slots.set(10, new CandidateRules.Slot(true, null));
        slots.set(11, new CandidateRules.Slot(true, null));
        slots.set(1, new CandidateRules.Slot(true, aura));
        expect(CandidateRules.Result.INVALID, slots, 10);
        slots.set(1, new CandidateRules.Slot(true, null));
        slots.set(8, new CandidateRules.Slot(true, null));
        expect(CandidateRules.Result.OVER_CAPACITY, slots, 10);
        System.out.println("WarframeExchangeSmoke PASS: 12 slots, v2-only strict byte, aura math, arcanes");
    }

    private static List<CandidateRules.Slot> empty() {
        List<CandidateRules.Slot> slots = new ArrayList<>();
        for (int i = 0; i < CandidateRules.SLOT_COUNT; i++) slots.add(new CandidateRules.Slot(true, null));
        return slots;
    }
    private static void expect(CandidateRules.Result result, List<CandidateRules.Slot> slots, long capacity) {
        if (CandidateRules.validate(slots, capacity) != result) throw new AssertionError("expected " + result);
    }
}
