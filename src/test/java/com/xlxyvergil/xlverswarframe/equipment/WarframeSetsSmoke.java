package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import com.xlxyvergil.xlvlib.sets.SetDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class WarframeSetsSmoke {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }

    public static void checkRank(ResourceLocation card, StaticAttributeModifiers.Result stats) {
        String path = "/data/xlverswarframe/xlvlib_set_effects/" + WarframeSets.DEMO.getPath() + ".json";
        try (var reader = new InputStreamReader(Objects.requireNonNull(WarframeSetsSmoke.class.getResourceAsStream(path)), StandardCharsets.UTF_8)) {
            var definition = SetDefinition.parse(reader);
            var items = List.of(new CandidateAdapter.Contribution(1, card, stats));
            var snapshot = new CandidateAdapter.Snapshot(CandidateAdapter.Status.OK, List.of(), Map.of(), List.of(), items, 0, 30, 0, false, List.of(), 0);
            var frame = WarframeSets.members(snapshot);
            check(frame.equals(Set.of(card)));
            try { frame.clear(); throw new AssertionError(); } catch (UnsupportedOperationException expected) { }
            for (var status : CandidateAdapter.Status.values()) if (status != CandidateAdapter.Status.OK)
                check(WarframeSets.members(new CandidateAdapter.Snapshot(status, List.of(), Map.of(), List.of(), items, 0, 0, 0, false, List.of(), 0)).isEmpty());
            var weapon = Set.of(new ResourceLocation("xlcustom:gladiator_might"));
            var main = new ResourceLocation("xlvlib:main_hand");
            var off = new ResourceLocation("xlvlib:off_hand");
            var none = definition.count(slot -> Set.of());
            var one = definition.count(slot -> slot.equals(WarframeSets.SLOT) ? frame : Set.of());
            var two = definition.count(slot -> slot.equals(WarframeSets.SLOT) ? frame : weapon);
            check(none.count() == 0 && one.count() == 1 && one.total() == 2 && two.count() == 2);
            for (var hand : List.of(main, off)) {
                check(definition.count(slot -> hand.equals(slot) ? weapon : Set.of()).count() == 1);
                check(definition.count(slot -> hand.equals(slot) ? frame : weapon).count() == 1);
            }
            var armor = new AttributeInstance(new RangedAttribute("test.armor", 4, 0, 30), ignored -> {});
            for (var result : List.of(none, one, two, two, one, none)) {
                WarframeSets.replace(armor, result);
                check(armor.getValue() == 4 + result.count() && armor.getBaseValue() == 4);
                check(armor.getModifiers().size() == (result.count() == 0 ? 0 : 1));
            }
            System.out.println("WarframeSetsSmoke PASS, regular health=" + stats.find("health").amount());
        } catch (IOException ex) { throw new AssertionError(ex); }
    }
}
