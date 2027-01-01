package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.content.WarframeMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Player inventory menu. Everything from {@link InventoryMenu} (crafting, armor,
 * offhand, main inventory, hotbar) is kept untouched; the equipped Warframe is one extra real
 * slot backed by the player's equipment capability, so pickup / place / swap / shift / number
 * keys / drop all go through the vanilla slot click path.
 */
public final class WarframeMenu extends InventoryMenu {

    /** Side panel geometry relative to the screen's leftPos/topPos: [-120, 0) x [0, 166). */
    public static final int PANEL_WIDTH = 120;
    public static final int PANEL_HEIGHT = 166;

    /** Slot item coordinates relative to leftPos/topPos (the 18x18 frame is drawn at x-1/y-1). */
    public static final int SLOT_X = -(PANEL_WIDTH - (PANEL_WIDTH - 18) / 2) + 1;
    public static final int SLOT_Y = 21;

    /** InventoryMenu already uses 0..45 (result, craft, armor, main inventory, hotbar, offhand). */
    public static final int EQUIP_SLOT = 46;

    public WarframeMenu(int containerId, Inventory inventory) {
        super(inventory, true, inventory.player);
        // InventoryMenu's constructor passes a null menu type; Forge's openScreen calls getType().
        // The access transformer widens AbstractContainerMenu.menuType so it can be set here.
        this.menuType = WarframeMenus.WARFRAME.get();
        // InventoryMenu's super(null, 0) also hard-codes containerId 0; restore the real window id
        // so container content packets and slot clicks match the client menu.
        this.containerId = containerId;
        this.addSlot(new EquipmentSlot(equipmentContainer(inventory.player), inventory.player));
    }

    /** The real equipment slot (always at {@link #EQUIP_SLOT}). */
    public Slot equipmentSlot() {
        return this.getSlot(EQUIP_SLOT);
    }

    /** Client side only mirrors the synced stack; the server side is the capability storage itself. */
    static Container equipmentContainer(Player player) {
        if (player instanceof ServerPlayer server) {
            return EquipmentRuntime.data(server);
        }
        return new SimpleContainer(1);
    }

    /** Locked (unreadable) capability data refuses every equipment slot interaction. */
    public static boolean mayEquip(Player player) {
        return !(player instanceof ServerPlayer server) || EquipmentRuntime.writable(server);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index == EQUIP_SLOT) {
            Slot slot = this.getSlot(EQUIP_SLOT);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack moved = stack.copy();
            if (!this.moveItemStackTo(stack, INV_SLOT_START, USE_ROW_SLOT_END, true)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            slot.onTake(player, stack);
            return moved;
        }
        ItemStack stack = this.slots.get(index).getItem();
        if (!stack.isEmpty() && EquipmentRuntime.valid(stack) && !this.getSlot(EQUIP_SLOT).hasItem()) {
            Slot equipment = this.getSlot(EQUIP_SLOT);
            if (equipment.mayPlace(stack)) {
                int count = stack.getCount();
                this.moveItemStackTo(stack, EQUIP_SLOT, EQUIP_SLOT + 1, false);
                if (count != stack.getCount()) {
                    return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
                }
            }
        }
        return super.quickMoveStack(player, index);
    }

    /** Real equipment slot: the capability container persists the stack, so removals only refresh. */
    private static final class EquipmentSlot extends Slot {
        private final Player owner;

        EquipmentSlot(Container container, Player owner) {
            super(container, 0, SLOT_X, SLOT_Y);
            this.owner = owner;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return WarframeMenu.mayEquip(this.owner) && stack.getCount() == 1 && EquipmentRuntime.valid(stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return WarframeMenu.mayEquip(player);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
