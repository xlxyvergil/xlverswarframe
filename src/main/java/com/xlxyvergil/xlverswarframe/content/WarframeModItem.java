package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlvlib.attribute.StaticAttributeTooltips;
import com.xlxyvergil.xlverswarframe.equipment.CorrosiveProjectionAura;
import com.xlxyvergil.xlvlib.fusion.FusionData;
import com.xlxyvergil.xlvlib.modding.ModCardItem;
import com.xlxyvergil.xlvlib.variant.plain.ItemVariantDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 战甲改装件：接入 Lib 通用改装件等级、内融核心出售/升级与标准 tooltip 行。 */
public final class WarframeModItem extends VariantItem implements ModCardItem {
    public WarframeModItem() {
        super(false);
    }

    @Override
    public @Nullable ItemVariantDefinition modCardDefinition(ItemStack stack) {
        return WarframeVariants.mod(stack);
    }

    @Override
    public List<Component> modCardRestrictionLines(ItemStack stack) {
        if (WarframeVariants.mod(stack) == null) {
            return List.of();
        }
        Language language = Language.getInstance();
        String first = "tooltip.xlverswarframe.restricted_warframe.line1";
        String second = "tooltip.xlverswarframe.restricted_warframe.line2";
        if (!language.has(first) || !language.has(second)) {
            return List.of();
        }
        return List.of(Component.translatable(first), Component.translatable(second));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        ItemVariantDefinition definition = WarframeVariants.mod(stack);
        if (definition == null) {
            return;
        }
        FusionData fusion = FusionData.from(stack);
        List<Component> lines = new ArrayList<>(StaticAttributeTooltips.lines(
                definition.id(), WarframeVariants.MODS.rawJson(definition.id()), fusion));
        if (definition.id().equals(CorrosiveProjectionAura.CARD_ID)) {
            String percent = String.format(Locale.ROOT, "%.0f",
                    CorrosiveProjectionAura.reductionForLevel(fusion.level()) * 100.0D);
            lines.add(Component.translatable("tooltip.xlverswarframe.corrosive_projection", percent)
                    .withStyle(ChatFormatting.GOLD));
        }
        if (!lines.isEmpty()) {
            tooltip.add(Component.literal(""));
            tooltip.addAll(lines);
            tooltip.add(Component.literal(""));
        }
    }
}
