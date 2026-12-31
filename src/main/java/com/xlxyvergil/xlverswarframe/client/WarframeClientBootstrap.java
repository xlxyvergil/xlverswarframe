package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.equipment.WarframeMenu;
import com.xlxyvergil.xlverswarframe.workbench.WarframePage;
import com.xlxyvergil.xlvlib.client.workbench.NativePanels;
import java.util.List;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;

import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.fml.ModLoadingContext;
@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WarframeClientBootstrap {
    private WarframeClientBootstrap() {}
    static final KeyMapping OPEN = new KeyMapping("key.xlverswarframe.open", -1, "key.categories.inventory");
    @SubscribeEvent public static void registerKey(RegisterKeyMappingsEvent event) { event.register(OPEN); }
    @SubscribeEvent public static void registerScreens(FMLClientSetupEvent event) {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(EntryConfig::new));
        event.enqueueWork(() -> {
            MenuScreens.register(WarframeMenu.TYPE.get(), WarframeScreen::new);
            NativePanels.register(WarframePage.ID, List.of(NativePanels.grid(WarframePage.ID, 4,
                    List.of(8, 9, 10, 11, 0, 1, 2, 3, 4, 5, 6, 7))));
            var predicate = new net.minecraft.resources.ResourceLocation(Xlverswarframe.MODID, "variant");
            net.minecraft.client.renderer.item.ItemProperties.register(
                    com.xlxyvergil.xlverswarframe.content.WarframeItems.WARFRAME.get(), predicate,
                    (stack, level, entity, seed) -> {
                        var def = com.xlxyvergil.xlverswarframe.content.WarframeVariants.frame(stack);
                        return def == null ? 0 : def.modelPredicateValue();
                    });
            net.minecraft.client.renderer.item.ItemProperties.register(
                    com.xlxyvergil.xlverswarframe.content.WarframeItems.WARFRAME_MOD.get(), predicate,
                    (stack, level, entity, seed) -> {
                        var def = com.xlxyvergil.xlverswarframe.content.WarframeVariants.mod(stack);
                        return def == null ? 0 : def.modelPredicateValue();
                    });
        });
    }
}
