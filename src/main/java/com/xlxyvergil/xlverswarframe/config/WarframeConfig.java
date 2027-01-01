package com.xlxyvergil.xlverswarframe.config;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Common config for Warframe event-function cards. */
public final class WarframeConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CORROSIVE_PROJECTION_WHITELIST;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Corrosive Projection affects non-player entities on entity join.")
                .push("corrosive_projection");
        CORROSIVE_PROJECTION_WHITELIST = builder
                .comment("Entity type IDs that are immune to Corrosive Projection (default: Touhou Little Maid).")
                .defineListAllowEmpty("whitelist", List.of("touhou_little_maid:maid"), WarframeConfig::validEntityId);
        builder.pop();
        SPEC = builder.build();
    }

    private WarframeConfig() {
    }

    public static void register(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, SPEC);
    }

    private static boolean validEntityId(Object value) {
        return value instanceof String text && ResourceLocation.tryParse(text) != null;
    }

    /** True when the entity's registry ID is listed in the Corrosive Projection whitelist. */
    public static boolean isCorrosiveProjectionWhitelisted(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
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
