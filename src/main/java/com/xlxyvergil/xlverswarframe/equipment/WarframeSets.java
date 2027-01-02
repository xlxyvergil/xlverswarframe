package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.contract.EffectsService;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlvlib.sets.SlotProvider;
import com.xlxyvergil.xlvlib.sets.SetEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Server-side equipped-frame slot provider and owner of the Warframe-owned Umbral set. */
public enum WarframeSets implements EffectsService {
    INSTANCE;

    /** Source slot key declared to Lib for cards installed on the equipped Warframe. */
    public static final ResourceLocation SLOT = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "equipped");

    public static void register() {
        SetEffects.registerProvider(new SlotProvider() {
            @Override public String modId() { return Xlverswarframe.MODID; }
            @Override public Set<String> slots() { return Set.of("equipped"); }
            @Override public Set<ResourceLocation> contents(ServerPlayer player, String slot) {
                return "equipped".equals(slot) ? INSTANCE.equippedMembers(player) : Set.of();
            }
        });
        SetEffects.registerSet(UmbralSet.ID);
        SetEffects.registerSet(InstalledMods.AUGUR_SET);
    }

    static SetEffects.Result result(ServerPlayer player) { return SetEffects.live(player, UmbralSet.ID); }

    /**
     * Every resolved set that uses the warframe slot and currently has at least one piece active
     * (counted across all of its sources, e.g. main-hand weapon cards + the equipped warframe).
     * Rows are sorted by set id; {@code total} is the resolved member count of the set.
     */
    static List<EquipmentClientView.SetRow> activeSets(ServerPlayer player) {
        List<EquipmentClientView.SetRow> rows = new ArrayList<>();
        for (SetEffects.SetInfo info : SetEffects.setsUsing(SLOT)) {
            SetEffects.Result result = SetEffects.live(player, info.id());
            if (result.count() > 0) {
                rows.add(new EquipmentClientView.SetRow(info.translationKey(), result.count(), result.total()));
            }
        }
        return rows;
    }

    static Set<ResourceLocation> members(CandidateAdapter.Snapshot snapshot) {
        if (snapshot.status() != CandidateAdapter.Status.OK) return Set.of();
        return snapshot.contributions().stream().map(CandidateAdapter.Contribution::variant).collect(Collectors.toUnmodifiableSet());
    }

    @Override public Set<ResourceLocation> equippedMembers(ServerPlayer player) {
        return EquipmentRuntime.equippedMembers(player);
    }

    @Override public void refresh(ServerPlayer player) {
        EquipmentRuntime.refresh(player);
    }
}
