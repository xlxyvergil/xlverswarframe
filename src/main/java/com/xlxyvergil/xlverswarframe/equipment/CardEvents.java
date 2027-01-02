package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import com.xlxyvergil.xlverswarframe.effects.WarframeMobEffects;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Server-side card effects backed exclusively by the installed-card snapshot. */
@EventBusSubscriber(modid = Xlverswarframe.MODID)
public final class CardEvents {
    private static final ResourceLocation SURE = id("sure_footed");
    private static final ResourceLocation PRIMED_SURE = id("primed_sure_footed");
    private static final ResourceLocation FORTITUDE = id("fortitude");
    private static final ResourceLocation REGENERATING = id("regenerating_vitality");
    private static final ResourceLocation RAPID = id("rapid_resilience");
    private static final ResourceLocation EVASIVE = id("evasive_recovery");
    private CardEvents() { }
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, path); }

    @SubscribeEvent public static void knockback(LivingKnockBackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (roll(player, SURE, .60D, 4) || roll(player, PRIMED_SURE, 1.0D, 11)
                || roll(player, FORTITUDE, .40D, 4)) event.setCanceled(true);
    }
    private static boolean roll(ServerPlayer player, ResourceLocation id, double max, int levels) {
        var rank = InstalledMods.level(player, id);
        return rank.isPresent() && player.getRandom().nextDouble() < max * (rank.getAsInt() + 1) / levels;
    }
    @SubscribeEvent public static void effectAdded(MobEffectEvent.Added event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var rank = InstalledMods.level(player, RAPID);
        MobEffectInstance incoming = event.getEffectInstance();
        if (rank.isEmpty() || incoming.getEffect().value().getCategory() != MobEffectCategory.HARMFUL
                || incoming.getEffect().value().isInstantenous() || incoming.getDuration() <= 0) return;
        // Forge fires Added before merging the incoming instance into activeEffects.
        // The project AT must expose MobEffectInstance.duration to this mod.
        incoming.duration = Math.max(1, (int) Math.ceil(incoming.getDuration() * (1D - .75D * (rank.getAsInt() + 1) / 6D)));
    }
    @SubscribeEvent public static void jump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isSprinting()) return;
        var rank = InstalledMods.level(player, EVASIVE);
        if (rank.isPresent()) {
            var effect = WarframeMobEffects.EVASIVE_RECOVERY;
            MobEffectInstance current = player.getEffect(effect);
            if (current != null && current.getAmplifier() != rank.getAsInt()) player.removeEffect(effect);
            player.addEffect(new MobEffectInstance(effect, 100, rank.getAsInt(), false, false, true));
        }
    }
    @SubscribeEvent public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        Adaptation.settle(player);
        if (player.tickCount % 20 != 0) return;
        var rank = InstalledMods.level(player, REGENERATING);
        if (rank.isPresent() && player.getHealth() < player.getMaxHealth()) {
            player.heal((float) (25D * (rank.getAsInt() + 1) / 11D));
        }
    }
}
