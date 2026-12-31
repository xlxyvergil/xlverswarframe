package com.xlxyvergil.xlverswarframe.content;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.xlxyvergil.xlvlib.variant.plain.ItemVariantDatapackSource;
import com.xlxyvergil.xlvlib.variant.plain.ItemVariantDefinition;
import com.xlxyvergil.xlvlib.variant.plain.ItemVariantNbt;
import com.xlxyvergil.xlverswarframe.workbench.CandidateRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Distinct source-bound definitions; unknown stacks remain intact but inactive. */
public final class WarframeVariants {
    public static final String FRAME_SERIES = "warframe";
    public static final String MOD_SERIES = "warframe_mod";
    public static final String ITEM_FIELD = "item";
    public static final ItemVariantDatapackSource FRAMES = ItemVariantDatapackSource.register(new ItemVariantDatapackSource("warframes"));
    public static final ItemVariantDatapackSource MODS = ItemVariantDatapackSource.register(new ItemVariantDatapackSource("warframe_mods"));
    private WarframeVariants() { }

    public static ItemVariantDefinition frame(ItemStack stack) {
        return definition(stack, WarframeItems.WARFRAME.get(), FRAMES, FRAME_SERIES);
    }

    /** Item that owns this card variant (from the definition's {@code item} field); null if invalid. */
    public static Item modItem(ResourceLocation id) {
        if (id == null) return null;
        ItemVariantDefinition def = MODS.find(id);
        if (def == null || !MOD_SERIES.equals(def.series())) return null;
        JsonObject raw = MODS.rawJson(id);
        if (raw == null || !raw.has(ITEM_FIELD)) return null;
        JsonElement value = raw.get(ITEM_FIELD);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) return null;
        ResourceLocation itemId = ResourceLocation.tryParse(value.getAsString());
        Item item = itemId == null ? null : ForgeRegistries.ITEMS.getValue(itemId);
        return item instanceof WarframeModItem ? item : null;
    }

    public static ItemVariantDefinition mod(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof WarframeModItem) || stack.getCount() != 1) return null;
        ResourceLocation id = ItemVariantNbt.readVariantId(stack);
        ItemVariantDefinition definition = MODS.find(id);
        return definition != null && MOD_SERIES.equals(definition.series())
                && MOD_SERIES.equals(ItemVariantNbt.readSeries(stack)) && modItem(id) == stack.getItem() ? definition : null;
    }

    public static ItemStack createFrame(ResourceLocation id) { return create(id, FRAMES, FRAME_SERIES, WarframeItems.WARFRAME.get()); }
    public static ItemStack createMod(ResourceLocation id) {
        ItemVariantDefinition def = MODS.find(id);
        if (def == null || !MOD_SERIES.equals(def.series())) return ItemStack.EMPTY;
        Item item = modItem(id);
        if (item == null) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        ItemVariantNbt.write(stack, id, MOD_SERIES);
        return stack;
    }
    private static ItemStack create(ResourceLocation id, ItemVariantDatapackSource source, String series, net.minecraft.world.item.Item item) {
        ItemVariantDefinition def = source.find(id);
        if (def == null || !series.equals(def.series())) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        ItemVariantNbt.write(stack, id, series);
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

    private static ItemVariantDefinition definition(ItemStack stack, net.minecraft.world.item.Item item,
                                                    ItemVariantDatapackSource source, String series) {
        if (stack == null || stack.isEmpty() || stack.getItem() != item || stack.getCount() != 1) return null;
        ResourceLocation id = ItemVariantNbt.readVariantId(stack);
        ItemVariantDefinition definition = source.find(id);
        return definition != null && series.equals(definition.series())
                && series.equals(ItemVariantNbt.readSeries(stack)) ? definition : null;
    }
}
