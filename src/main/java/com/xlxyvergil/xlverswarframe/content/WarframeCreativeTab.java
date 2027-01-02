package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlvlib.client.CreativeTabWeaponMods;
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
    private static final ResourceLocation WARFRAME_ID = new ResourceLocation(Xlverswarframe.MODID, "warframe");
    private static final ResourceLocation CARDS_ID = new ResourceLocation(Xlverswarframe.MODID, "cards");
    private WarframeCreativeTab() { }
    @SubscribeEvent public static void register(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.CREATIVE_MODE_TAB)) {
            event.register(Registries.CREATIVE_MODE_TAB, WARFRAME_ID, WarframeCreativeTab::createWarframe);
            event.register(Registries.CREATIVE_MODE_TAB, CARDS_ID, WarframeCreativeTab::createCards);
        }
    }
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
