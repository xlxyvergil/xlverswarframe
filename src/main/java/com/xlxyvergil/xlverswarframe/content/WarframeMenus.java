package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.equipment.WarframeMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Menu type for the Warframe inventory screen. */
public final class WarframeMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Xlverswarframe.MODID);
    public static final DeferredHolder<MenuType<?>, MenuType<WarframeMenu>> WARFRAME =
            MENUS.register("warframe", () -> IMenuTypeExtension.create((id, inventory, buf) -> new WarframeMenu(id, inventory)));

    private WarframeMenus() {
    }
}
