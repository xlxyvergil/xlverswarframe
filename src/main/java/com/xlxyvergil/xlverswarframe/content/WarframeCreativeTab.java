package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WarframeCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Xlverswarframe.MODID);
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN =
            TABS.register("main", WarframeCreativeTab::create);

    private WarframeCreativeTab() { }

    private static CreativeModeTab create() {
        return CreativeModeTab.builder().title(Component.translatable("itemGroup.xlverswarframe.main"))
                .icon(() -> new ItemStack(WarframeItems.WARFRAME.get()))
                .displayItems((parameters, output) -> {
                    WarframeVariants.FRAMES.variants().keySet().forEach(id -> {
                        ItemStack stack = WarframeVariants.createFrame(id);
                        if (!stack.isEmpty()) output.accept(stack);
                    });
                    WarframeVariants.MODS.variants().keySet().forEach(id -> {
                        ItemStack stack = WarframeVariants.createMod(id);
                        if (!stack.isEmpty()) output.accept(stack);
                    });
                    output.accept(WarframeItems.REACTOR.get());
                }).build();
    }
}
