package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.contract.EffectsService;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlvlib.sets.SetEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Server-side source and sole owner of the provisional armor demonstration. */
public enum WarframeSets implements EffectsService {
    INSTANCE;
    static final ResourceLocation SLOT = new ResourceLocation(Xlverswarframe.MODID, "equipped");
    static final ResourceLocation DEMO = new ResourceLocation(Xlverswarframe.MODID, "demo_armor");
    private static final UUID ARMOR = UUID.nameUUIDFromBytes((DEMO + "/armor").getBytes(StandardCharsets.UTF_8));

    public static void register() {
        SetEffects.registerSource(SLOT, INSTANCE::equippedMembers);
        SetEffects.registerOwner(DEMO, (player, result) -> {
            replace(player.getAttribute(Attributes.ARMOR), result);
            if (player.containerMenu instanceof WarframeMenu menu) menu.summary(result);
        });
    }

    static void replace(AttributeInstance armor, SetEffects.Result result) {
        if (armor == null) return;
        armor.removeModifier(ARMOR);
        if (result.count() > 0) armor.addTransientModifier(new AttributeModifier(ARMOR,
                DEMO.toString(), result.count(), AttributeModifier.Operation.ADDITION));
    }

    static SetEffects.Result result(ServerPlayer player) { return SetEffects.result(player, DEMO); }

    static Set<ResourceLocation> members(CandidateAdapter.Snapshot snapshot) {
        if (snapshot.status() != CandidateAdapter.Status.OK) return Set.of();
        return snapshot.contributions().stream().map(CandidateAdapter.Contribution::variant).collect(Collectors.toUnmodifiableSet());
    }

    @Override public Set<ResourceLocation> equippedMembers(ServerPlayer player) {
        return EquipmentRuntime.equippedMembers(player);
    }

    @Override public void refresh(ServerPlayer player) {
        SetEffects.refresh(player);
        EquipmentRuntime.refresh(player);
    }
}
