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

    // One item per mod family; conflicting variants (for example Vitality / Umbral Vitality) share the same item ID.
    public static final DeferredHolder<Item, Item> VITALITY = ITEMS.register("vitality", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> STEEL_FIBER = ITEMS.register("steel_fiber", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> RUSH = ITEMS.register("rush", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> GLADIATOR_AEGIS = ITEMS.register("gladiator_aegis", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> CARNIS_CARAPACE = ITEMS.register("carnis_carapace", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> ARMORED_AGILITY = ITEMS.register("armored_agility", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> CORROSIVE_PROJECTION = ITEMS.register("corrosive_projection", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> UMBRAL_VITALITY = ITEMS.register("umbral_vitality", WarframeModItem::new);
    public static final DeferredHolder<Item, Item> UMBRAL_FIBER = ITEMS.register("umbral_fiber", WarframeModItem::new);

    public static final List<DeferredHolder<Item, Item>> MOD_ITEMS = List.of(
            VITALITY, STEEL_FIBER, RUSH, GLADIATOR_AEGIS, CARNIS_CARAPACE, ARMORED_AGILITY, CORROSIVE_PROJECTION,
            UMBRAL_VITALITY, UMBRAL_FIBER);

    /** 战甲专用的容量翻倍材料，由本模组自行注册，战利品箱获取。 */
    public static final DeferredHolder<Item, Item> REACTOR = ITEMS.register("orokin_reactor",
            () -> new OrokinReactorItem(new Item.Properties().stacksTo(64).rarity(Rarity.RARE)));

    private WarframeItems() {}
}
