package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlvlib.client.CreativeTabWeaponMods;
import com.xlxyvergil.xlvlib.client.LibCreativeTabs;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Warframe 的两个创造页（{@code warframe} / {@code cards}）。
 *
 * <p>页本身、页内条目排序与页间相邻位置全部交给 {@link LibCreativeTabs}：
 * 本类只在模组构造期登记「页 id + 标题/图标 + 条目收集器」，不写排序规则，
 * 也不写 {@code withTabsBefore/withTabsAfter}。</p>
 */
public final class WarframeCreativeTab {

    public static final ResourceLocation WARFRAME_ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "warframe");
    public static final ResourceLocation CARDS_ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "cards");
    private static final ResourceLocation ICON_FRAME_ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "ash");
    private static final ResourceLocation ICON_CARD_ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "vitality");

    private WarframeCreativeTab() { }

    /** 在 {@link Xlverswarframe} 构造期调用：把两个页登记进 XLVLib 的统一创造页表。 */
    public static void register() {
        LibCreativeTabs.register(WARFRAME_ID,
                builder -> builder
                        .title(Component.translatable("itemGroup.xlverswarframe.warframe"))
                        .icon(() -> WarframeVariants.createFrame(ICON_FRAME_ID)),
                WarframeCreativeTab::frameEntries);
        LibCreativeTabs.register(CARDS_ID,
                builder -> builder
                        .title(Component.translatable("itemGroup.xlverswarframe.cards"))
                        .icon(() -> WarframeVariants.createMod(ICON_CARD_ID)),
                WarframeCreativeTab::cardEntries);
    }

    private static List<ItemStack> frameEntries() {
        List<ItemStack> stacks = new ArrayList<>();
        CreativeTabWeaponMods.sortedVariants(WarframeVariants.FRAMES, null, WarframeVariants::createFrame)
                .forEach(entry -> stacks.add(entry.stack()));
        stacks.add(new ItemStack(WarframeItems.REACTOR.get()));
        return stacks;
    }

    private static List<ItemStack> cardEntries() {
        List<ItemStack> stacks = new ArrayList<>();
        CreativeTabWeaponMods.sortedVariants(WarframeVariants.MODS, null, WarframeVariants::createMod)
                .forEach(entry -> stacks.add(entry.stack()));
        return stacks;
    }
}
