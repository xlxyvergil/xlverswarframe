package com.xlxyvergil.xlverswarframe.client;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.content.WarframeItems;
import com.xlxyvergil.xlverswarframe.content.WarframeMenus;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.workbench.WarframePage;
import com.xlxyvergil.xlvlib.client.workbench.NativePanels;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Xlverswarframe.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Xlverswarframe.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WarframeClientBootstrap {
    private WarframeClientBootstrap() {}
    static final KeyMapping OPEN = new KeyMapping("key.xlverswarframe.open", -1, "key.categories.inventory");

    public WarframeClientBootstrap(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (ModContainer mod, Screen parent) -> new EntryConfig(parent));
    }

    @SubscribeEvent public static void registerKey(RegisterKeyMappingsEvent event) { event.register(OPEN); }

    @SubscribeEvent public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(WarframeMenus.WARFRAME.get(), WarframeScreen::new);
    }

    @SubscribeEvent public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            NativePanels.register(WarframePage.ID, List.of(NativePanels.grid(WarframePage.ID, 4,
                    List.of(8, 9, 10, 11, 0, 1, 2, 3, 4, 5, 6, 7))));
            var predicate = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "variant");
            ItemProperties.register(WarframeItems.WARFRAME.get(), predicate,
                    (stack, level, entity, seed) -> {
                        var def = WarframeVariants.frame(stack);
                        return def == null ? 0 : def.modelPredicateValue();
                    });
            for (var modItem : WarframeItems.MOD_ITEMS) {
                ItemProperties.register(modItem.get(), predicate,
                        (stack, level, entity, seed) -> {
                            var def = WarframeVariants.mod(stack);
                            return def == null ? 0 : def.modelPredicateValue();
                        });
            }
        });
    }
}
