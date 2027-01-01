package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlvlib.client.CreativeTabWeaponMods;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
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
                    CreativeTabWeaponMods.sortedVariants(WarframeVariants.FRAMES, null, WarframeVariants::createFrame,
                            new Item[]{WarframeItems.WARFRAME.get()})
                            .forEach(entry -> output.accept(entry.stack()));
                    CreativeTabWeaponMods.sortedVariants(WarframeVariants.MODS, null, WarframeVariants::createMod,
                            new Item[]{WarframeItems.VITALITY.get(), WarframeItems.STEEL_FIBER.get(),
                                    WarframeItems.RUSH.get(), WarframeItems.GLADIATOR_AEGIS.get(),
                                    WarframeItems.CARNIS_CARAPACE.get(), WarframeItems.ARMORED_AGILITY.get(),
                                    WarframeItems.CORROSIVE_PROJECTION.get()})
                            .forEach(entry -> output.accept(entry.stack()));
                    output.accept(WarframeItems.REACTOR.get());
                }).build();
    }
}
