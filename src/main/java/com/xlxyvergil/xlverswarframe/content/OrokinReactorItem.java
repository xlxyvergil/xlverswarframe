package com.xlxyvergil.xlverswarframe.content;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 奥罗金反应堆：战甲专用的容量翻倍材料（替代武器用的奥罗金催化剂）。 */
public final class OrokinReactorItem extends Item implements com.xlxyvergil.xlvlib.modding.LibTooltipItem {
    public OrokinReactorItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("item.xlverswarframe.orokin_reactor.desc1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.xlverswarframe.orokin_reactor.desc2").withStyle(ChatFormatting.GRAY));
    }
}
