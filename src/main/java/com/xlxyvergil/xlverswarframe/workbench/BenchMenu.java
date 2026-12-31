package com.xlxyvergil.xlverswarframe.workbench;

import com.xlxyvergil.xlvlib.workbench.WorkbenchCoreBlockEntity;
import com.xlxyvergil.xlvlib.workbench.menu.TeshinPages;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.content.WarframeItems;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.contract.WorkbenchService;
import com.xlxyvergil.xlverswarframe.equipment.WarframeMenu;
import com.xlxyvergil.xlverswarframe.workbench.BenchExchange.Cell;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter.Status;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.RegistryObject;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicLong;

/** Slots 1..10 are hitboxes only. No inventory, capability or network stack backs a card view. */
public final class BenchMenu extends AbstractContainerMenu {
    public static final RegistryObject<MenuType<BenchMenu>> TYPE = WarframeMenu.MENUS.register("bench",
            () -> IForgeMenuType.create((id, inv, buf) -> new BenchMenu(id, inv, null, buf.readLong())));
    private static final AtomicLong NEXT = new AtomicLong();
    private static final String TITLE = "menu.xlverswarframe.bench";
    public static final int INVENTORY = 11, PICK = 0, SHIFT = 1, BACK = 2, HOTBAR = 3;
    private static final int CURSOR = -1;
    private final Inventory inventory;
    private final WorkbenchCoreBlockEntity core;
    private final Object frames = WarframeVariants.FRAMES.variants(), mods = WarframeVariants.MODS.variants();
    private final SimpleContainer host = new SimpleContainer(1);
    private final BenchExchange<ItemStack> exchange = new BenchExchange<>(ItemStack::matches, ItemStack::copy);
    private final DataSlot message = DataSlot.standalone();
    public final long session;

    public static void register() {
        TeshinPages.register(new ResourceLocation(Xlverswarframe.MODID, "bench"), TITLE, 64, BenchMenu::open);
        MinecraftForge.EVENT_BUS.addListener(BenchMenu::reload);
    }
    private static void reload(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) for (ServerPlayer player : event.getPlayerList().getPlayers())
            if (player.containerMenu instanceof BenchMenu) player.closeContainer();
    }
    private static void open(ServerPlayer player, WorkbenchCoreBlockEntity core) {
        long token = NEXT.incrementAndGet();
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inv, p) -> new BenchMenu(id, inv, core, token),
                Component.translatable(TITLE)), buf -> buf.writeLong(token));
    }
    private BenchMenu(int id, Inventory inventory, WorkbenchCoreBlockEntity core, long token) {
        super(TYPE.get(), id);
        this.inventory = inventory;
        this.core = core;
        this.session = token;
        addDataSlot(message);
        var display = new SimpleContainer(INVENTORY);
        for (int i = 0; i < INVENTORY; i++) {
            int x = i == 0 ? 12 : i > 8 ? 213 : 31 + (i - 1) % 4 * 37;
            int y = i == 0 ? 27 : 52 + (i > 8 ? i - 9 : (i - 1) / 4) * 36;
            addSlot(new Slot(display, i, x, y) {
                @Override public ItemStack getItem() {
                    return core != null && index == 0 ? host.getItem(0).copy() : super.getItem();
                }
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public ItemStack remove(int count) { return ItemStack.EMPTY; }
                @Override public void set(ItemStack stack) { if (core == null && index == 0) super.set(stack); }
            });
        }
        for (int i = 0; i < 36; i++) addSlot(new Slot(inventory, (i + 9) % 36, 39 + 18 * (i % 9),
                i < 27 ? 149 + 18 * (i / 9) : 207));
    }
    public Status status() { return Status.values()[message.get()]; }
    @Override public boolean stillValid(Player player) {
        return player == inventory.player && !exchange.closed() && (!(player instanceof ServerPlayer server)
                || frames == WarframeVariants.FRAMES.variants() && mods == WarframeVariants.MODS.variants()
                && TeshinPages.valid(server, core));
    }
    @Override public void removed(Player player) {
        if (player == inventory.player) exchange.close(() -> {
            if (player instanceof ServerPlayer) clearContainer(player, host);
            super.removed(player);
        });
    }
    @Override public void clicked(int slot, int button, ClickType type, Player player) { /* no vanilla writes */ }
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
    @Override public boolean canDragTo(Slot slot) { return false; }
    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return false; }

    public void request(ServerPlayer player, long token, int state, int slot, int op) {
        if (player.containerMenu != this || !stillValid(player)) return;
        if (!exchange.fresh(session, token, getStateId(), state)) {
            message.set(Status.STALE.ordinal());
        } else if (op == BACK && slot == -1) {
            TeshinPages.back(player, core);
            return;
        } else {
            Status result = transact(player, slot, op);
            if (result == Status.OK) inventory.setChanged();
            message.set(result.ordinal());
        }
        // One authoritative slot/cursor packet updates the client's vanilla stateId even on rejection.
        sendAllDataToRemote();
    }
    private Cell<ItemStack> cell(int index) {
        if (index == CURSOR) return new Cell<>(this::getCarried, this::setCarried);
        if (index == 0) return new Cell<>(() -> host.getItem(0), s -> host.setItem(0, s));
        if (index < INVENTORY || index >= slots.size()) throw new IllegalArgumentException("Not an owned slot");
        int inv = getSlot(index).getContainerSlot();
        return new Cell<>(() -> inventory.getItem(inv), s -> inventory.setItem(inv, s));
    }
    // CandidateAdapter.bounded requires a tag for storage. Empty cells and ordinary untagged
    // inventory items are valid exchange endpoints, but never bypass candidate validation.
    private static boolean safeEndpoint(ItemStack stack) {
        return stack.isEmpty() || stack.getTag() == null || CandidateAdapter.bounded(stack);
    }
    private Status transact(ServerPlayer player, int target, int op) {
        if (target < 0 || target >= slots.size()) return Status.INVALID_CONFIGURATION;
        int other = CURSOR;
        boolean auto = false;
        if (op == SHIFT) {
            if (target >= INVENTORY) {
                other = target;
                ItemStack incoming = getSlot(target).getItem();
                if (incoming.isEmpty()) return Status.INVALID_CONFIGURATION;
                if (incoming.getItem() == WarframeItems.WARFRAME.get()) {
                    if (!host.isEmpty()) return Status.INVALID_HOST;
                    target = 0;
                } else {
                    auto = true;
                    target = 1;
                }
            } else {
                other = INVENTORY;
                while (other < slots.size() && getSlot(other).hasItem()) other++;
                if (other == slots.size()) return Status.NO_SPACE;
            }
        } else if (op >= HOTBAR && op < HOTBAR + 9) {
            other = INVENTORY + 27 + op - HOTBAR;
        } else if (op != PICK) return Status.INVALID_CONFIGURATION;
        if (other == target) return Status.INVALID_CONFIGURATION;
        boolean card = target > 0 && target < INVENTORY;
        var a = cell(card ? 0 : target);
        var b = cell(other);
        if (!safeEndpoint(a.get().get()) || !safeEndpoint(b.get().get())) return Status.LIMIT;
        var plan = exchange.new Plan(a, b);
        java.util.function.BooleanSupplier valid = () -> player.containerMenu == this && stillValid(player);
        if (!card) {
            ItemStack in = plan.beforeB;
            if (target == 0 && !in.isEmpty() && (in.getCount() != 1 || in.getItem() != WarframeItems.WARFRAME.get()))
                return Status.INVALID_HOST;
            return plan.swap(valid) ? Status.OK : Status.STALE;
        }
        var snapshot = CandidateAdapter.read(plan.beforeA);
        if (snapshot.status() != Status.OK) return snapshot.status();
        var cards = new ArrayList<>(snapshot.cards());
        Status failure = Status.INVALID_CONFIGURATION;
        for (int i = target - 1; i < (auto ? 10 : target); i++) {
            if (auto && !cards.get(i).isEmpty()) continue;
            if (cards.get(i).isEmpty() && plan.beforeB.isEmpty()) return Status.INVALID_CONFIGURATION;
            ItemStack displaced = cards.set(i, plan.beforeB);
            ItemStack staged = plan.beforeA.copy();
            Status result = CandidateAdapter.commit(staged, plan.beforeA, cards, snapshot.overrides());
            if (result != Status.OK) {
                cards.set(i, displaced);
                if (result != Status.INVALID_CONFIGURATION) failure = result;
                continue;
            }
            if (CandidateAdapter.INSTANCE.validateCandidate(plan.beforeA, staged) != WorkbenchService.Verdict.ACCEPT)
                return Status.INVALID_CONFIGURATION;
            var readback = CandidateAdapter.read(staged);
            if (readback.status() != Status.OK || !readback.overrides().equals(snapshot.overrides())) return Status.STALE;
            var installed = readback.cards();
            for (int n = 0; n < 10; n++) if (!ItemStack.matches(cards.get(n), installed.get(n))) return Status.STALE;
            return plan.publish(staged, displaced, valid) ? Status.OK : Status.STALE;
        }
        return failure;
    }
}
