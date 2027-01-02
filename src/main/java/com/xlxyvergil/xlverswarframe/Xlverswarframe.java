package com.xlxyvergil.xlverswarframe;

import com.xlxyvergil.xlverswarframe.content.WarframeCreativeTab;
import com.xlxyvergil.xlverswarframe.content.WarframeItems;
import com.xlxyvergil.xlverswarframe.content.WarframeMenus;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.effects.WarframeMobEffects;
import com.xlxyvergil.xlverswarframe.equipment.EquipmentRuntime;
import com.xlxyvergil.xlverswarframe.equipment.WarframeNetwork;
import com.xlxyvergil.xlverswarframe.equipment.WarframeSets;
import com.xlxyvergil.xlverswarframe.workbench.WarframePage;
import com.xlxyvergil.xlverswarframe.workbench.WarframeShops;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(Xlverswarframe.MODID)
public class Xlverswarframe {
    public static final String MODID = "xlverswarframe";

    public Xlverswarframe(IEventBus modEventBus, ModContainer modContainer) {
        // 卡牌元数据要求 xlvlib_modding 字段（缺失 fail-closed，不静默免费）。
        com.xlxyvergil.xlvlib.modding.ModdingMetadataResolver.requireMetadataFor(MODID);
        WarframeItems.ITEMS.register(modEventBus);
        WarframeMobEffects.EFFECTS.register(modEventBus);
        // 创造页：页的注册、页内排序与页间相邻均由 XLVLib 的 LibCreativeTabs 统一接管
        WarframeCreativeTab.register();
        WarframeMenus.MENUS.register(modEventBus);
        EquipmentRuntime.ATTACHMENT_TYPES.register(modEventBus);
        WarframeVariants.FRAMES.directory();
        WarframePage.register();
        WarframeShops.register();
        WarframeSets.register();
        com.xlxyvergil.xlverswarframe.config.WarframeConfig.register(modContainer);
        modEventBus.addListener(WarframeNetwork::register);
        // [mc:init]
    }
}
