package com.xlxyvergil.xlverswarframe.content;

import net.minecraft.world.item.Item;

/** Marker item for a warframe; it is not an armor item or a weapon. */
public final class WarframeItem extends Item {
    public WarframeItem() {
        super(new Item.Properties().stacksTo(1));
    }
}
