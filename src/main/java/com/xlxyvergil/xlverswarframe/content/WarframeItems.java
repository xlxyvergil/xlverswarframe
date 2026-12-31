package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class WarframeItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Xlverswarframe.MODID);
    public static final RegistryObject<Item> WARFRAME = ITEMS.register("warframe", () -> new VariantItem(true));
    public static final RegistryObject<Item> WARFRAME_MOD = ITEMS.register("warframe_mod", WarframeModItem::new);
    /** 战甲专用的容量翻倍材料，由本模组自行注册，战利品箱获取。 */
    public static final RegistryObject<Item> REACTOR = ITEMS.register("orokin_reactor",
            () -> new OrokinReactorItem(new Item.Properties().stacksTo(64)));
    // Legacy registry entry retained solely to avoid losing existing test saves.
    public static final RegistryObject<Item> TEST_WARFRAME = ITEMS.register("test_warframe", WarframeItem::new);

    private WarframeItems() {}
}
