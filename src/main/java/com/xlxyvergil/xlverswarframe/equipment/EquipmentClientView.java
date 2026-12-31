package com.xlxyvergil.xlverswarframe.equipment;

import net.minecraft.world.item.ItemStack;

/** Latest server-authoritative warframe equipment view for the client inventory side panel. */
public final class EquipmentClientView {
    private static volatile ItemStack stack = ItemStack.EMPTY;
    private static volatile boolean locked;
    private static volatile int pieces;
    private static volatile int total;

    private EquipmentClientView() {
    }

    static void accept(ItemStack synced, boolean lockedValue, int pieceCount, int totalCount) {
        stack = synced == null ? ItemStack.EMPTY : synced.copy();
        locked = lockedValue;
        pieces = Math.max(0, pieceCount);
        total = Math.max(0, totalCount);
    }

    public static ItemStack stack() {
        ItemStack value = stack;
        return value == null ? ItemStack.EMPTY : value.copy();
    }

    public static boolean locked() {
        return locked;
    }

    public static int pieces() {
        return pieces;
    }

    public static int total() {
        return total;
    }
}
