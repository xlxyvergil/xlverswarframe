package com.xlxyvergil.xlverswarframe.content;

import com.google.gson.JsonObject;
import com.xlxyvergil.xlvlib.registry.LibRarities;
import com.xlxyvergil.xlvlib.variant.plain.ItemVariantDatapackSource;
import com.xlxyvergil.xlvlib.variant.plain.ItemVariantDefinition;
import com.xlxyvergil.xlvlib.variant.plain.ItemVariantNbt;
import com.xlxyvergil.xlvlib.weapon.api.WeaponModDefinitionHeader;
import com.xlxyvergil.xlvlib.weapon.api.WeaponModDefinitionParser;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.workbench.CandidateRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** Distinct source-bound definitions; unknown stacks remain intact but inactive. */
public final class WarframeVariants {
    public static final String FRAME_SERIES = "warframe";
    public static final String MOD_SERIES = "warframe_mod";
    public static final ItemVariantDatapackSource FRAMES = ItemVariantDatapackSource.register(new ItemVariantDatapackSource("warframes"));
    public static final ItemVariantDatapackSource MODS = ItemVariantDatapackSource.register(
            new ItemVariantDatapackSource("warframe_mods", WeaponModDefinitionParser::parse));
    private WarframeVariants() { }

    public static ItemVariantDefinition frame(ItemStack stack) {
        return definition(stack, WarframeItems.WARFRAME.get(), FRAMES, FRAME_SERIES);
    }

    private static WeaponModDefinitionHeader modHeader(ResourceLocation id) {
        if (id == null) return null;
        ItemVariantDefinition def = MODS.find(id);
        if (def == null || !MOD_SERIES.equals(def.series())) return null;
        JsonObject raw = MODS.rawJson(id);
        if (raw == null) return null;
        try {
            return WeaponModDefinitionHeader.parse(id, raw);
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    /** Slot host item named by the definition's {@code slotGroup}; null if invalid. */
    public static Item modItem(ResourceLocation id) {
        WeaponModDefinitionHeader header = modHeader(id);
        if (header == null || !Xlverswarframe.MODID.equals(header.identity().slotGroupId().getNamespace())) return null;
        Item item = BuiltInRegistries.ITEM.get(header.identity().slotGroupId());
        return item instanceof WarframeModItem ? item : null;
    }

    public static ItemVariantDefinition mod(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof WarframeModItem) || stack.getCount() != 1) return null;
        ResourceLocation id = ItemVariantNbt.readVariantId(stack);
        ItemVariantDefinition definition = MODS.find(id);
        return definition != null && MOD_SERIES.equals(definition.series())
                && MOD_SERIES.equals(ItemVariantNbt.readSeries(stack)) && modItem(id) == stack.getItem() ? definition : null;
    }

    public static ItemStack createFrame(ResourceLocation id) {
        return create(id, FRAMES, FRAME_SERIES, WarframeItems.WARFRAME.get());
    }
    public static ItemStack createMod(ResourceLocation id) {
        ItemVariantDefinition def = MODS.find(id);
        if (def == null || !MOD_SERIES.equals(def.series())) return ItemStack.EMPTY;
        Item item = modItem(id);
        if (item == null) return ItemStack.EMPTY;
        return applyPresentation(new ItemStack(item), id, def, MOD_SERIES);
    }
    private static ItemStack create(ResourceLocation id, ItemVariantDatapackSource source, String series, Item item) {
        ItemVariantDefinition def = source.find(id);
        if (def == null || !series.equals(def.series())) return ItemStack.EMPTY;
        return applyPresentation(new ItemStack(item), id, def, series);
    }

    /** 写入变体 NBT 与稀有度数据组件（1.21.1 无可覆写的 getRarity，统一在造栈时声明）。 */
    private static ItemStack applyPresentation(ItemStack stack, ResourceLocation id, ItemVariantDefinition def, String series) {
        ItemVariantNbt.write(stack, id, series);
        Rarity rarity = LibRarities.get(def.rarityId());
        stack.set(DataComponents.RARITY, rarity == null ? Rarity.COMMON : rarity);
        return stack;
    }

    /** Definition defaults only: instance polarization must remain a separate override. */
    public static java.util.List<com.xlxyvergil.xlvlib.modding.ModdingPolarity> initialPolarities(ItemStack stack) {
        ItemVariantDefinition def = frame(stack);
        if (def == null) return java.util.List.of();
        var raw = FRAMES.rawJson(def.id());
        if (raw == null || !raw.has("xlverswarframe_initial_polarities") || !raw.get("xlverswarframe_initial_polarities").isJsonArray()) return java.util.List.of();
        var array = raw.getAsJsonArray("xlverswarframe_initial_polarities");
        if (array.size() != CandidateRules.SLOT_COUNT) return java.util.List.of();
        var result = new java.util.ArrayList<com.xlxyvergil.xlvlib.modding.ModdingPolarity>();
        for (var element : array) {
            if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) return java.util.List.of();
            var polarity = com.xlxyvergil.xlvlib.modding.ModdingPolarity.byId(element.getAsString());
            if (polarity == null || result.size() >= CandidateRules.ARCANE_START && !polarity.isNone()) return java.util.List.of();
            result.add(polarity);
        }
        return java.util.List.copyOf(result);
    }

    private static ItemVariantDefinition definition(ItemStack stack, Item item,
                                                    ItemVariantDatapackSource source, String series) {
        if (stack == null || stack.isEmpty() || stack.getItem() != item || stack.getCount() != 1) return null;
        ResourceLocation id = ItemVariantNbt.readVariantId(stack);
        ItemVariantDefinition definition = source.find(id);
        return definition != null && series.equals(definition.series())
                && series.equals(ItemVariantNbt.readSeries(stack)) ? definition : null;
    }
}
