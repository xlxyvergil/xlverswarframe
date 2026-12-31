package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WarframeCreativeTab {
    private static final ResourceLocation ID = new ResourceLocation(Xlverswarframe.MODID, "main");
    private WarframeCreativeTab() { }
    @SubscribeEvent public static void register(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB))
            event.register(Registries.CREATIVE_MODE_TAB, ID, WarframeCreativeTab::create);
    }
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
