package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.equipment.WarframeMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Menu type for the Curios-style Warframe inventory screen. */
public final class WarframeMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, Xlverswarframe.MODID);
    public static final RegistryObject<MenuType<WarframeMenu>> WARFRAME =
            MENUS.register("warframe", () -> IForgeMenuType.create((id, inventory, buf) -> new WarframeMenu(id, inventory)));

    private WarframeMenus() {
    }
}
