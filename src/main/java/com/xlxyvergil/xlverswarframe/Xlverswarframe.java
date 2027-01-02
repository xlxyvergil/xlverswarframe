package com.xlxyvergil.xlverswarframe;

import com.xlxyvergil.xlverswarframe.content.WarframeItems;
import com.xlxyvergil.xlverswarframe.equipment.EquipmentRuntime;
import com.xlxyvergil.xlverswarframe.equipment.WarframeNetwork;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Xlverswarframe.MODID)
public class Xlverswarframe {
    // [mc:fields]
    public static final String MODID = "xlverswarframe";

    public Xlverswarframe() {
        com.xlxyvergil.xlvlib.modding.ModdingMetadataResolver.requireMetadataFor(MODID);
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        WarframeItems.ITEMS.register(bus);
        com.xlxyvergil.xlverswarframe.effects.WarframeMobEffects.EFFECTS.register(bus);
        com.xlxyvergil.xlverswarframe.content.WarframeMenus.MENUS.register(bus);
        com.xlxyvergil.xlverswarframe.content.WarframeVariants.FRAMES.directory();
        com.xlxyvergil.xlverswarframe.workbench.WarframePage.register();
        com.xlxyvergil.xlverswarframe.workbench.WarframeShops.register();
        com.xlxyvergil.xlverswarframe.equipment.WarframeSets.register();
        com.xlxyvergil.xlverswarframe.config.WarframeConfig.register(FMLJavaModLoadingContext.get());
        bus.addListener(EquipmentRuntime::register);
        WarframeNetwork.register();
        // [mc:init]
    }
}
