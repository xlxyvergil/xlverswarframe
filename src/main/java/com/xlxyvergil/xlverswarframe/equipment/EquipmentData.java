package com.xlxyvergil.xlverswarframe.equipment;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Private player storage; unknown format is preserved and locked. */
final class EquipmentData extends SimpleContainer {
    private final Player owner;
    private CompoundTag preserved;
    private boolean loading;

    EquipmentData(Player owner) { super(1); this.owner = owner; }

    boolean writable() { return preserved == null; }

    CompoundTag save() {
        if (preserved != null) return preserved.copy();
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", 1);
        if (!getItem(0).isEmpty()) tag.put("item", getItem(0).save(new CompoundTag()));
        return tag;
    }

    void load(CompoundTag tag) {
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
                CompoundTag serialized = tag.getCompound("item").copy();
                boolean legacy = "xlverswarframe:test_warframe".equals(serialized.getString("id"));
                if (legacy) serialized.putString("id", "xlverswarframe:warframe");
                ItemStack item = ItemStack.of(serialized);
                if (legacy && !item.isEmpty() && (item.getTag() == null
                        || (!item.getTag().contains("xlcc_variant") && !item.getTag().contains("xlcc_series")))) {
                    com.xlxyvergil.xlvlib.variant.plain.ItemVariantNbt.write(item,
                            new net.minecraft.resources.ResourceLocation("xlverswarframe", "frame_alpha"), "warframe");
                }
                if (item.isEmpty()) {
                    preserved = tag.copy();
                    return;
                }
                super.setItem(0, item);
            }
        } finally { loading = false; }
    }

    @Override public void setChanged() {
        super.setChanged();
        if (!loading) EquipmentRuntime.changed(owner);
    }
}
