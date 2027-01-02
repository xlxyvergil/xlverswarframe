package com.xlxyvergil.xlverswarframe.effects;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlvlib.util.MobEffectPoolHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Supplier;

/** Register EFFECTS on the mod event bus during mod construction. */
public final class WarframeMobEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Xlverswarframe.MODID);
    private static final AttributeModifier.Operation BASE = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
    private static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE;
    public static final DeferredHolder<MobEffect, MobEffect> SWIFT_MOMENTUM = attribute("swift_momentum", "xlvlib:combo_duration", 1, ADD);
    public static final DeferredHolder<MobEffect, MobEffect> READY_STEEL = attribute("ready_steel", "xlvlib:initial_combo", 4, ADD);
    public static final DeferredHolder<MobEffect, MobEffect> SPRINT_BOOST = attribute("sprint_boost", "minecraft:generic.movement_speed", .025, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> PHYSIQUE = attribute("physique", "minecraft:generic.max_health", .2 / 6, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> STAND_UNITED = attribute("stand_united", "minecraft:generic.armor", .25 / 6, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> WORTHY_COMRADERY = attribute("worthy_comradery", "fusedcritical:crit_chance", .125, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> DEAD_EYE = attribute("dead_eye", "taa:bullet_gundamage_sniper", .0875, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> SHOTGUN_AMP = attribute("shotgun_amp", "taa:bullet_gundamage_shotgun", .03, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> RIFLE_AMP = attribute("rifle_amp", "taa:bullet_gundamage_rifle", .045, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> PISTOL_AMP = attribute("pistol_amp", "taa:bullet_gundamage_pistol", .045, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> STEEL_CHARGE = attribute("steel_charge", "minecraft:generic.attack_damage", .1, BASE);
    public static final DeferredHolder<MobEffect, MobEffect> REJUVENATION = register("rejuvenation", () -> new Regen(.5));
    public static final DeferredHolder<MobEffect, MobEffect> DREAMERS_BOND = register("dreamers_bond", () -> new Regen(.25));
    public static final DeferredHolder<MobEffect, MobEffect> ENEMY_RADAR = register("enemy_radar", Radar::new);
    public static final DeferredHolder<MobEffect, MobEffect> EVASIVE_RECOVERY = register("evasive_recovery", Evasive::new);
    private WarframeMobEffects() { }
    private static DeferredHolder<MobEffect, MobEffect> register(String name, Supplier<MobEffect> effect) { return EFFECTS.register(name, effect); }
    private static DeferredHolder<MobEffect, MobEffect> attribute(String name, String id, double amount, AttributeModifier.Operation operation) {
        return register(name, () -> new AttributeEffect(name, id, amount, operation));
    }

    /** Runtime lookup makes external attributes optional, on both apply and remove. */
    private static class AttributeEffect extends MobEffect {
        private final ResourceLocation attribute;
        private final ResourceLocation uuid;
        private final double amount;
        private final AttributeModifier.Operation operation;
        AttributeEffect(String name, String attribute, double amount, AttributeModifier.Operation operation) {
            super(MobEffectCategory.BENEFICIAL, 0x59a9cb);
            this.attribute = ResourceLocation.parse(attribute);
            this.uuid = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "effect/" + name);
            this.amount = amount;
            this.operation = operation;
        }
        private AttributeInstance resolve(AttributeMap map) {
            return BuiltInRegistries.ATTRIBUTE.getHolder(attribute).map(map::getInstance).orElse(null);
        }
        @Override public void addAttributeModifiers(AttributeMap map, int amplifier) {
            super.addAttributeModifiers(map, amplifier);
            AttributeInstance instance = resolve(map);
            if (instance == null) return;
            instance.removeModifier(uuid);
            instance.addTransientModifier(new AttributeModifier(uuid, amount * (amplifier + 1), operation));
        }
        @Override public void removeAttributeModifiers(AttributeMap map) {
            AttributeInstance instance = resolve(map);
            if (instance != null) instance.removeModifier(uuid);
            super.removeAttributeModifiers(map);
        }
    }
    private static class Regen extends MobEffect {
        private final double perSecond;
        Regen(double perSecond) { super(MobEffectCategory.BENEFICIAL, 0x70c98c); this.perSecond = perSecond; }
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }
        @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (!entity.level().isClientSide && entity.tickCount % 20 == 0 && entity.isAlive() && entity.getHealth() < entity.getMaxHealth())
                entity.heal((float) (perSecond * (amplifier + 1)));
            return true;
        }
    }
    private static final class Evasive extends AttributeEffect {
        Evasive() { super("evasive_recovery", "minecraft:generic.armor", 75, ADD); }
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }
        @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (!entity.level().isClientSide && entity.tickCount % 20 == 0 && entity.isAlive() && entity.getHealth() < entity.getMaxHealth())
                entity.heal(5F * (amplifier + 1));
            return true;
        }
    }
    private static final class Radar extends MobEffect {
        Radar() { super(MobEffectCategory.BENEFICIAL, 0xe0ca4f); }
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }
        @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide || entity.tickCount % 40 != 0) return true;
            double radius = 5D * (amplifier + 1), radiusSq = radius * radius;
            for (LivingEntity target : entity.level().getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(radius),
                    e -> e instanceof Enemy && !(e instanceof Player) && e.isAlive())) {
                if (entity.distanceToSqr(target) <= radiusSq) MobEffectPoolHelper.applyEffect(target, MobEffects.GLOWING.value(), 200, 0, entity);
            }
            return true;
        }
    }
}
