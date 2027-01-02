package com.xlxyvergil.xlverswarframe.workbench;

import com.xlxyvergil.xlvlib.workbench.menu.TeshinPages;
import net.minecraft.resources.ResourceLocation;

/** Registers the addon's shop tabs; Lib owns the shop UI, sorting and purchase flow. */
public final class WarframeShops {
    public static final ResourceLocation WARFRAME =
            ResourceLocation.fromNamespaceAndPath("xlverswarframe", "warframe_shop");
    public static final ResourceLocation CARDS =
            ResourceLocation.fromNamespaceAndPath("xlverswarframe", "card_shop");

    private WarframeShops() {
    }

    public static void register() {
        TeshinPages.registerShop(WARFRAME, "tab.xlverswarframe.warframe_shop", 65);
        TeshinPages.registerShop(CARDS, "tab.xlverswarframe.card_shop", 66);
    }
}
