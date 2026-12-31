package com.xlxyvergil.xlverswarframe.equipment;

import net.minecraft.nbt.CompoundTag;

/** Envelope validation, independent of registry initialization. */
final class EquipmentFormat {
    private EquipmentFormat() {}
    static boolean supported(CompoundTag tag) {
        return tag.isEmpty() || (tag.contains("version", 3) && tag.getInt("version") == 1
                && (!tag.contains("item") || tag.contains("item", 10)));
    }
}
