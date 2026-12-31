package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class WarframeMenu extends AbstractContainerMenu {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Xlverswarframe.MODID);
    public static final RegistryObject<MenuType<WarframeMenu>> TYPE = MENUS.register("equipment", () -> IForgeMenuType.create(WarframeMenu::new));
    private final Player owner;
    private final net.minecraft.world.inventory.DataSlot locked = net.minecraft.world.inventory.DataSlot.standalone();
    public boolean locked() { return locked.get() != 0; }
    private final net.minecraft.world.inventory.DataSlot pieces = net.minecraft.world.inventory.DataSlot.standalone();
    private final net.minecraft.world.inventory.DataSlot total = net.minecraft.world.inventory.DataSlot.standalone();
    public int pieces() { return pieces.get(); }
    public int total() { return total.get(); }
    void summary(com.xlxyvergil.xlvlib.sets.SetEffects.Result result) {
        pieces.set(Math.min(Short.MAX_VALUE, result.count()));
        total.set(Math.min(Short.MAX_VALUE, result.total()));
    }

    public WarframeMenu(int id, Inventory inventory, FriendlyByteBuf ignored) {
        this(id, inventory, new SimpleContainer(1));
    }

    public WarframeMenu(int id, Inventory inventory) {
        this(id, inventory, EquipmentRuntime.data(inventory.player));
    }

    private WarframeMenu(int id, Inventory inventory, Container equipment) {
        super(TYPE.get(), id);
        owner = inventory.player;
        if (equipment instanceof EquipmentData data && !data.writable()) locked.set(1);
        addDataSlot(locked);
        if (owner instanceof net.minecraft.server.level.ServerPlayer player) summary(WarframeSets.result(player));
        addDataSlot(pieces);
        addDataSlot(total);
        addSlot(new Slot(equipment, 0, 42, 27) {
            @Override public boolean mayPlace(ItemStack stack) {
                return EquipmentRuntime.valid(stack) && !stack.isEmpty() && !locked();
            }
            @Override public boolean mayPickup(Player player) {
                return player == owner && !locked();
            }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
    }

    @Override public boolean stillValid(Player player) { return player == owner && player.isAlive(); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (player != owner || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, 37, true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
