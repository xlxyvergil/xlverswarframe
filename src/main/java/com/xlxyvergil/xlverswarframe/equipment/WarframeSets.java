package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.contract.EffectsService;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlvlib.sets.SlotProvider;
import com.xlxyvergil.xlvlib.sets.SetEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import java.util.Set;
import java.util.stream.Collectors;

/** Server-side equipped-frame slot provider and owner of the Warframe-owned Umbral set. */
public enum WarframeSets implements EffectsService {
    INSTANCE;

    public static void register() {
        SetEffects.registerProvider(new SlotProvider() {
            @Override public String modId() { return Xlverswarframe.MODID; }
            @Override public Set<String> slots() { return Set.of("equipped"); }
            @Override public Set<ResourceLocation> contents(ServerPlayer player, String slot) {
                return "equipped".equals(slot) ? INSTANCE.equippedMembers(player) : Set.of();
            }
        });
        SetEffects.registerSet(UmbralSet.ID);
    }

    static SetEffects.Result result(ServerPlayer player) { return SetEffects.live(player, UmbralSet.ID); }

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
