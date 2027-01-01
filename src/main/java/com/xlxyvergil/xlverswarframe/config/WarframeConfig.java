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

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("Corrosive Projection affects non-player entities on entity join.")
                .push("corrosive_projection");
        CORROSIVE_PROJECTION_WHITELIST = builder
                .comment("Entity type IDs that are immune to Corrosive Projection (default: Touhou Little Maid).")
                .defineListAllowEmpty("whitelist", List.of(DEFAULT_WHITELIST), () -> DEFAULT_WHITELIST,
                        WarframeConfig::validEntityId);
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
