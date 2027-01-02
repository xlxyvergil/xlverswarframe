package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlvlib.client.CreativeTabWeaponMods;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WarframeCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Xlverswarframe.MODID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> WARFRAME =
            TABS.register("warframe", WarframeCreativeTab::createWarframe);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CARDS =
            TABS.register("cards", WarframeCreativeTab::createCards);

    private WarframeCreativeTab() { }

    private static CreativeModeTab createWarframe() {
        return CreativeModeTab.builder().title(Component.translatable("itemGroup.xlverswarframe.warframe"))
                .icon(() -> new ItemStack(WarframeItems.WARFRAME.get()))
                .displayItems((parameters, output) -> {
                    CreativeTabWeaponMods.sortedVariants(WarframeVariants.FRAMES, null, WarframeVariants::createFrame)
                            .forEach(entry -> output.accept(entry.stack()));
                    output.accept(WarframeItems.REACTOR.get());
                }).build();
    }
    private static CreativeModeTab createCards() {
        return CreativeModeTab.builder().title(Component.translatable("itemGroup.xlverswarframe.cards"))
                .icon(() -> new ItemStack(WarframeItems.NORMAL.get()))
                .displayItems((parameters, output) ->
                        CreativeTabWeaponMods.sortedVariants(WarframeVariants.MODS, null, WarframeVariants::createMod)
                                .forEach(entry -> output.accept(entry.stack())))
                .build();
    }
}
