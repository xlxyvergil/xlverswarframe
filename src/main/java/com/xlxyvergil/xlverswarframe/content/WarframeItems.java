package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

public final class WarframeItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Xlverswarframe.MODID);
    public static final RegistryObject<Item> WARFRAME = ITEMS.register("warframe", () -> new VariantItem(true));

    // Slot hosts: item id equals slot group id, matching XLVLib's pure-datapack card contract.
    public static final RegistryObject<Item> NORMAL = ITEMS.register("normal", WarframeModItem::new);
    public static final RegistryObject<Item> AURA = ITEMS.register("aura", WarframeModItem::new);
    public static final RegistryObject<Item> SPECIAL = ITEMS.register("special", WarframeModItem::new);
    public static final RegistryObject<Item> ARCANE = ITEMS.register("arcane", WarframeModItem::new);

    public static final List<RegistryObject<Item>> MOD_ITEMS = List.of(NORMAL, AURA, SPECIAL, ARCANE);

    /** 战甲专用的容量翻倍材料，由本模组自行注册，战利品箱获取。 */
    public static final RegistryObject<Item> REACTOR = ITEMS.register("orokin_reactor",
            () -> new OrokinReactorItem(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));

    private WarframeItems() {}
}
