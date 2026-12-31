package com.xlxyvergil.xlverswarframe.content;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

public final class WarframeItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Xlverswarframe.MODID);
    public static final RegistryObject<Item> WARFRAME = ITEMS.register("warframe", () -> new VariantItem(true));

    // One item per mod family; conflicting variants (for example Vitality / Umbral Vitality) share the same item ID.
    public static final RegistryObject<Item> VITALITY = ITEMS.register("vitality", WarframeModItem::new);
    public static final RegistryObject<Item> STEEL_FIBER = ITEMS.register("steel_fiber", WarframeModItem::new);
    public static final RegistryObject<Item> RUSH = ITEMS.register("rush", WarframeModItem::new);
    public static final RegistryObject<Item> GLADIATOR_AEGIS = ITEMS.register("gladiator_aegis", WarframeModItem::new);
    public static final RegistryObject<Item> CARNIS_CARAPACE = ITEMS.register("carnis_carapace", WarframeModItem::new);
    public static final RegistryObject<Item> ARMORED_AGILITY = ITEMS.register("armored_agility", WarframeModItem::new);

    // Placeholder fixture cards, each its own item so they follow the same item-identity conflict rule.
    public static final RegistryObject<Item> MOD_NORMAL = ITEMS.register("mod_normal", WarframeModItem::new);
    public static final RegistryObject<Item> MOD_AURA = ITEMS.register("mod_aura", WarframeModItem::new);
    public static final RegistryObject<Item> MOD_SPECIAL = ITEMS.register("mod_special", WarframeModItem::new);
    public static final RegistryObject<Item> MOD_ARCANE_VITAL = ITEMS.register("mod_arcane_vital", WarframeModItem::new);
    public static final RegistryObject<Item> MOD_ARCANE_WARD = ITEMS.register("mod_arcane_ward", WarframeModItem::new);

    public static final List<RegistryObject<Item>> MOD_ITEMS = List.of(
            VITALITY, STEEL_FIBER, RUSH, GLADIATOR_AEGIS, CARNIS_CARAPACE, ARMORED_AGILITY,
            MOD_NORMAL, MOD_AURA, MOD_SPECIAL, MOD_ARCANE_VITAL, MOD_ARCANE_WARD);

    /** 战甲专用的容量翻倍材料，由本模组自行注册，战利品箱获取。 */
    public static final RegistryObject<Item> REACTOR = ITEMS.register("orokin_reactor",
            () -> new OrokinReactorItem(new Item.Properties().stacksTo(64)));

    private WarframeItems() {}
}
