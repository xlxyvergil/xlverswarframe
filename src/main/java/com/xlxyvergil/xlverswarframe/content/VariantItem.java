package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlvlib.variant.plain.ItemVariantDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Shared presentation for the two data-backed hosts.
 *
 * <p>1.21.1：{@code Item} 不再有可覆写的 {@code getRarity(ItemStack)}；变体稀有度在造栈时写入
 * {@code minecraft:rarity} 数据组件（{@link WarframeVariants}）。</p>
 */
public class VariantItem extends Item implements com.xlxyvergil.xlvlib.modding.LibTooltipItem {
    private final boolean frame;

    public VariantItem(boolean frame) {
        super(new Item.Properties().stacksTo(1));
        this.frame = frame;
    }

    private ItemVariantDefinition definition(ItemStack stack) {
        return frame ? WarframeVariants.frame(stack) : WarframeVariants.mod(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemVariantDefinition definition = definition(stack);
        return definition == null ? super.getName(stack) : Component.translatable(definition.translationKey());
    }
}
