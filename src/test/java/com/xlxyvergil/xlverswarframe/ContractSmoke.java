package com.xlxyvergil.xlverswarframe;

import com.xlxyvergil.xlverswarframe.workbench.CandidateRules;
import java.util.ArrayList;
import java.util.List;

/** Executable pure-rule checks; not a gameplay or transaction test. */
public final class ContractSmoke {
    private ContractSmoke() { }

    public static void main(String[] args) {
        com.xlxyvergil.xlverswarframe.client.EntryPositionSmoke.run();
        com.xlxyvergil.xlverswarframe.equipment.EquipmentStorageSmoke.run();
        com.xlxyvergil.xlverswarframe.workbench.ModStorageSmoke.run();
        if (!"xlverswarframe".equals(Xlverswarframe.MODID)) throw new AssertionError("unexpected mod id");
        List<CandidateRules.Slot> slots = new ArrayList<>();
        for (int i = 0; i < CandidateRules.SLOT_COUNT; i++) slots.add(new CandidateRules.Slot(true, null));
        var normal = new CandidateRules.Card("test:normal", "test:family", CandidateRules.Kind.NORMAL, true, 12, 0);
        var variant = new CandidateRules.Card("test:variant", "test:family", CandidateRules.Kind.NORMAL, true, 1, 0);
        var aura = new CandidateRules.Card("test:aura", null, CandidateRules.Kind.AURA, true, 0, 5);
        slots.set(0, new CandidateRules.Slot(true, normal));
        expect(CandidateRules.Result.OVER_CAPACITY, slots, 10);
        slots.set(8, new CandidateRules.Slot(true, aura));
        expect(CandidateRules.Result.ACCEPT, slots, 10);
        slots.set(1, new CandidateRules.Slot(true, normal));
        expect(CandidateRules.Result.INVALID, slots, 10);
        slots.set(1, new CandidateRules.Slot(true, variant));
        expect(CandidateRules.Result.INVALID, slots, 10);
        slots.set(1, new CandidateRules.Slot(true, null));
        slots.set(9, new CandidateRules.Slot(true, normal));
        expect(CandidateRules.Result.INVALID, slots, 10);
        slots.set(9, new CandidateRules.Slot(true, null));
        slots.set(0, new CandidateRules.Slot(false, normal));
        expect(CandidateRules.Result.INVALID, slots, 10);
    }

    private static void expect(CandidateRules.Result result, List<CandidateRules.Slot> slots, long capacity) {
        if (CandidateRules.validate(slots, capacity) != result) throw new AssertionError("expected " + result);
    }
}
