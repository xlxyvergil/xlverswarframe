package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class WarframeItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, Xlverswarframe.MODID);
    public static final DeferredHolder<Item, Item> WARFRAME =
            ITEMS.register("warframe", () -> new VariantItem(true));

    // Slot hosts: item id equals slot group id, matching XLVLib's pure-datapack card contract.
    public static final DeferredHolder<Item, Item> NORMAL = ITEMS.register("normal", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> AURA = ITEMS.register("aura", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> SPECIAL = ITEMS.register("special", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> ARCANE = ITEMS.register("arcane", WarframeModItem::new);

    public static final List<DeferredHolder<Item, Item>> MOD_ITEMS = List.of(NORMAL, AURA, SPECIAL, ARCANE);

    /** 战甲专用的容量翻倍材料，由本模组自行注册，战利品箱获取。 */
    public static final DeferredHolder<Item, Item> REACTOR = ITEMS.register("orokin_reactor",
            () -> new OrokinReactorItem(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));

    private WarframeItems() {}
}
