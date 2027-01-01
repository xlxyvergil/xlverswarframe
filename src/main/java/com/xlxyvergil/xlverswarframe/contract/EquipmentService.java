package com.xlxyvergil.xlverswarframe.contract;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Read-only public API. Real transfers are exclusively handled by the server menu. */
public interface EquipmentService {
    ItemStack snapshot(ServerPlayer player);
}
