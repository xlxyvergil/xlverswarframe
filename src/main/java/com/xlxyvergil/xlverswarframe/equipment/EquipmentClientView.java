package com.xlxyvergil.xlverswarframe.equipment;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Latest server-authoritative warframe equipment view for the client inventory side panel. */
public final class EquipmentClientView {
    /** One active set effect shown in the side panel: display key and current piece count / total. */
    public record SetRow(String translationKey, int pieces, int total) {
    }

    private static volatile ItemStack stack = ItemStack.EMPTY;
    private static volatile boolean locked;
    private static volatile List<SetRow> sets = List.of();

    private EquipmentClientView() {
    }

    static void accept(ItemStack synced, boolean lockedValue, List<SetRow> rows) {
        stack = synced == null ? ItemStack.EMPTY : synced.copy();
        locked = lockedValue;
        sets = rows == null ? List.of() : List.copyOf(rows);
    }

    public static ItemStack stack() {
        ItemStack value = stack;
        return value == null ? ItemStack.EMPTY : value.copy();
    }

    public static boolean locked() {
        return locked;
    }

    /** Active set effects (piece count > 0) of every set that uses the warframe slot. */
    public static List<SetRow> sets() {
        return sets;
    }
}
