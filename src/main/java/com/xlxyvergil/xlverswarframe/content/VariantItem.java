package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlvlib.registry.LibRarities;
import com.xlxyvergil.xlvlib.variant.plain.ItemVariantDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/** Shared presentation for the two data-backed hosts. */
public class VariantItem extends Item implements com.xlxyvergil.xlvlib.modding.LibTooltipItem {
    private final boolean frame;
    public VariantItem(boolean frame) { super(new Item.Properties().stacksTo(1)); this.frame = frame; }
    private ItemVariantDefinition definition(ItemStack stack) {
        return frame ? WarframeVariants.frame(stack) : WarframeVariants.mod(stack);
    }
    @Override public Component getName(ItemStack stack) {
        ItemVariantDefinition definition = definition(stack);
        return definition == null ? super.getName(stack) : Component.translatable(definition.translationKey());
    }
    @Override public Rarity getRarity(ItemStack stack) {
        ItemVariantDefinition definition = definition(stack);
        Rarity rarity = definition == null ? null : LibRarities.get(definition.rarityId());
        return rarity == null ? super.getRarity(stack) : rarity;
    }
}
