package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlvlib.attribute.LibAttributes;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.config.WarframeConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** One-time join/load snapshot, intentionally not refreshed as players move. */
@EventBusSubscriber(modid = Xlverswarframe.MODID)
public final class ShieldDisruptionAura {
    public static final ResourceLocation CARD_ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "shield_disruption");
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "shield_disruption");
    private ShieldDisruptionAura() { }

    @SubscribeEvent public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof LivingEntity target)
                || target instanceof Player || WarframeConfig.isShieldDisruptionWhitelisted(target)) return;
        AttributeInstance shield = target.getAttribute(LibAttributes.SHIELD_CAPACITY);
        if (shield == null) return;
        double reduction = 0;
        for (Player player : target.level().players()) {
            if (!(player instanceof ServerPlayer server) || !server.isAlive() || server.isSpectator()
                    || server.distanceToSqr(target) > 64.0D * 64.0D) continue;
            var level = InstalledMods.auraLevel(server, CARD_ID);
            if (level.isPresent()) reduction += 0.03D * (Math.min(5, Math.max(0, level.getAsInt())) + 1);
        }
        shield.removeModifier(ID);
        if (reduction > 0) shield.addTransientModifier(new AttributeModifier(ID, -Math.min(0.72D, reduction), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
}
