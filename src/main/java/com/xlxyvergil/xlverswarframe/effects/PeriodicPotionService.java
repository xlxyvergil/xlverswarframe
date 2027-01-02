package com.xlxyvergil.xlverswarframe.effects;

import com.xlxyvergil.xlvlib.util.MobEffectPoolHelper;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.equipment.InstalledMods;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import java.util.HashMap;
import java.util.Map;

/** One server-thread pass every 40 ticks, independent of equipment slot. */
@EventBusSubscriber(modid = Xlverswarframe.MODID)
public final class PeriodicPotionService {
    private record Key(LivingEntity target, MobEffect effect) { }
    private static final class Desired {
        int amplifier = -1;
        int duration;
        boolean due;
        ServerPlayer source;
        void merge(int amplifier, int duration, boolean due, ServerPlayer source) {
            if (amplifier > this.amplifier) { this.amplifier = amplifier; this.source = source; }
            this.duration = Math.max(this.duration, duration);
            this.due |= due;
        }
    }
    private PeriodicPotionService() { }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        long now = event.getServer().overworld().getGameTime();
        if (now % 40 != 0) return;
        Map<Key, Desired> desired = new HashMap<>();
        for (ServerPlayer carrier : event.getServer().getPlayerList().getPlayers()) {
            if (!carrier.isAlive() || carrier.isSpectator() || carrier.hasDisconnected()) continue;
            for (var source : InstalledMods.snapshot(carrier).periodicSources()) {
                var spec = source.spec();
                if (spec.intervalTicks() <= 0 || spec.durationTicks() <= 0) continue;
                MobEffect effect = spec.effect().get();
                double radius = spec.radius(source.rank()), squared = radius * radius;
                // Specs are evaluated on the shared 40-tick cadence, including intervals
                // that are not exact multiples of that cadence.
                boolean due = Math.floorDiv(now, spec.intervalTicks()) != Math.floorDiv(now - 40, spec.intervalTicks());
                if (spec.target() == ModEffectRegistry.Target.PLAYER) {
                    for (Player player : carrier.level().players()) {
                        if (!(player instanceof ServerPlayer target) || !target.isAlive() || target.isSpectator()
                                || (!spec.includeSelf() && target == carrier) || carrier.distanceToSqr(target) > squared) continue;
                        add(desired, target, effect, spec.amplifier(source.rank()), spec.durationTicks(), due, carrier);
                    }
                } else {
                    for (LivingEntity target : carrier.level().getEntitiesOfClass(LivingEntity.class,
                            carrier.getBoundingBox().inflate(radius), e -> e instanceof Enemy && !(e instanceof Player) && e.isAlive())) {
                        if (carrier.distanceToSqr(target) <= squared)
                            add(desired, target, effect, spec.amplifier(source.rank()), spec.durationTicks(), due, carrier);
                    }
                }
            }
        }
        desired.forEach((key, value) -> {
            if (!value.due) return;
            var holder = BuiltInRegistries.MOB_EFFECT.wrapAsHolder(key.effect());
            MobEffectInstance current = key.target().getEffect(holder);
            // Glowing can also originate outside this service: never remove it.
            if (key.effect() != MobEffects.GLOWING.value() && current != null && current.getAmplifier() != value.amplifier)
                key.target().removeEffect(holder);
            MobEffectPoolHelper.applyEffect(key.target(), key.effect(), value.duration, value.amplifier, value.source);
        });
    }
    private static void add(Map<Key, Desired> desired, LivingEntity target, MobEffect effect,
                            int amplifier, int duration, boolean due, ServerPlayer source) {
        desired.computeIfAbsent(new Key(target, effect), ignored -> new Desired()).merge(amplifier, duration, due, source);
    }
}
