package com.xlxyvergil.xlverswarframe.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** Common config for Warframe event-function cards. */
public final class WarframeConfig {
    private static final String DEFAULT_WHITELIST = "touhou_little_maid:maid";
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> CORROSIVE_PROJECTION_WHITELIST;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> SHIELD_DISRUPTION_WHITELIST;
    private static final ModConfigSpec.IntValue REACTOR_LOOT_NETHER_MIN;
    private static final ModConfigSpec.IntValue REACTOR_LOOT_NETHER_MAX;
    private static final ModConfigSpec.IntValue REACTOR_LOOT_END_MIN;
    private static final ModConfigSpec.IntValue REACTOR_LOOT_END_MAX;
    private static final ModConfigSpec.DoubleValue REACTOR_LOOT_NETHER_CHANCE;
    private static final ModConfigSpec.DoubleValue REACTOR_LOOT_END_CHANCE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Corrosive Projection affects non-player entities on entity join.")
                .push("corrosive_projection");
        CORROSIVE_PROJECTION_WHITELIST = builder
                .comment("Entity type IDs that are immune to Corrosive Projection (default: Touhou Little Maid).")
                .defineListAllowEmpty("whitelist", List.of(DEFAULT_WHITELIST), () -> DEFAULT_WHITELIST,
                        WarframeConfig::validEntityId);
        builder.pop();
        builder.comment("Shield Disruption affects non-player entities on entity join.").push("shield_disruption");
        SHIELD_DISRUPTION_WHITELIST = builder.defineListAllowEmpty("whitelist", List.of(), () -> "minecraft:pig", WarframeConfig::validEntityId);
        builder.pop();
        builder.comment("Orokin Reactor loot follows Lib's Orokin Catalyst chest sources.").push("orokin_reactor_loot");
        REACTOR_LOOT_NETHER_MIN = builder.defineInRange("netherMin", 1, 1, 64);
        REACTOR_LOOT_NETHER_MAX = builder.defineInRange("netherMax", 1, 1, 64);
        REACTOR_LOOT_END_MIN = builder.defineInRange("endMin", 1, 1, 64);
        REACTOR_LOOT_END_MAX = builder.defineInRange("endMax", 1, 1, 64);
        REACTOR_LOOT_NETHER_CHANCE = builder.defineInRange("netherChance", 0.05D, 0.0D, 1.0D);
        REACTOR_LOOT_END_CHANCE = builder.defineInRange("endChance", 0.05D, 0.0D, 1.0D);
        builder.pop();
        SPEC = builder.build();
    }

    private WarframeConfig() {
    }

    public static void register(ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, SPEC);
    }

    private static boolean validEntityId(Object value) {
        return value instanceof String text && ResourceLocation.tryParse(text) != null;
    }

    public static boolean isShieldDisruptionWhitelisted(Entity entity) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null) return false;
        try { return SHIELD_DISRUPTION_WHITELIST.get().contains(id.toString()); }
        catch (IllegalStateException notLoaded) { return false; }
    }

    public static float orokinReactorLootNetherChance() {
        return SPEC.isLoaded() ? REACTOR_LOOT_NETHER_CHANCE.get().floatValue() : 0.05F;
    }

    public static float orokinReactorLootEndChance() {
        return SPEC.isLoaded() ? REACTOR_LOOT_END_CHANCE.get().floatValue() : 0.05F;
    }

    public static int orokinReactorLootNetherMin() {
        return SPEC.isLoaded() ? REACTOR_LOOT_NETHER_MIN.get() : 1;
    }

    public static int orokinReactorLootNetherMax() {
        return SPEC.isLoaded() ? REACTOR_LOOT_NETHER_MAX.get() : 1;
    }

    public static int orokinReactorLootEndMin() {
        return SPEC.isLoaded() ? REACTOR_LOOT_END_MIN.get() : 1;
    }

    public static int orokinReactorLootEndMax() {
        return SPEC.isLoaded() ? REACTOR_LOOT_END_MAX.get() : 1;
    }

    /** True when the entity's registry ID is listed in the Corrosive Projection whitelist. */
    public static boolean isCorrosiveProjectionWhitelisted(Entity entity) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (id == null) return false;
        try {
            for (String entry : CORROSIVE_PROJECTION_WHITELIST.get()) {
                if (id.toString().equals(entry)) return true;
            }
        } catch (IllegalStateException notLoaded) {
            return false;
        }
        return false;
    }
}
