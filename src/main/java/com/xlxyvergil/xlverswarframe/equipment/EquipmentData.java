package com.xlxyvergil.xlverswarframe.equipment;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** Private player storage; unknown format is preserved and locked. */
final class EquipmentData extends SimpleContainer implements INBTSerializable<CompoundTag> {
    private final Player owner;
    private CompoundTag preserved;
    private boolean loading;

    EquipmentData(Player owner) { super(1); this.owner = owner; }

    boolean writable() { return preserved == null; }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        if (preserved != null) return preserved.copy();
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", 1);
        if (!getItem(0).isEmpty()) tag.put("item", getItem(0).save(provider));
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        loading = true;
        try {
            preserved = null;
            super.setItem(0, ItemStack.EMPTY);
            if (tag.isEmpty()) return;
            if (!EquipmentFormat.supported(tag)) {
                preserved = tag.copy();
                return;
            }
            if (tag.contains("item", 10)) {
                ItemStack parsed = ItemStack.parseOptional(provider, tag.getCompound("item"));
                ItemStack item = parsed == null ? ItemStack.EMPTY : parsed;
                if (item.isEmpty()) {
                    preserved = tag.copy();
                    return;
                }
                super.setItem(0, item);
            }
        } finally {
            loading = false;
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!loading) EquipmentRuntime.changed(owner);
    }
}
