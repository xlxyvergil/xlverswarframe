package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import com.xlxyvergil.xlverswarframe.workbench.BenchMenu;
import static com.xlxyvergil.xlvlib.workbench.menu.TeshinPages.transferCursor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Optional;

public final class WarframeNetwork {
    private static final String VERSION = "4";
    private record BenchAction(int menu, long session, int state, int slot, int op) {}
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(Xlverswarframe.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private WarframeNetwork() {}
    public record OpenRequest() {}
    private record BackRequest(int menuId) {}

    public static void bench(BenchMenu menu, int slot, int op) {
        CHANNEL.sendToServer(new BenchAction(menu.containerId, menu.session, menu.getStateId(), slot, op));
    }

    public static void register() {
        CHANNEL.registerMessage(2, BenchAction.class, (msg, buf) -> {
            buf.writeVarInt(msg.menu());
            buf.writeLong(msg.session());
            buf.writeVarInt(msg.state());
            buf.writeByte(msg.slot());
            buf.writeByte(msg.op());
        }, buf -> new BenchAction(buf.readVarInt(), buf.readLong(), buf.readVarInt(), buf.readByte(), buf.readByte()),
                (msg, context) -> {
            var ctx = context.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (available(player) && player.containerMenu instanceof BenchMenu menu && menu.containerId == msg.menu())
                    menu.request(player, msg.session(), msg.state(), msg.slot(), msg.op());
            });
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(0, OpenRequest.class, (msg, buf) -> {}, buf -> new OpenRequest(), (msg, context) -> {
            var ctx = context.get();
            ctx.enqueueWork(() -> open(ctx.getSender()));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, BackRequest.class, (msg, buf) -> buf.writeVarInt(msg.menuId()),
                buf -> new BackRequest(buf.readVarInt()), (msg, context) -> {
            var ctx = context.get();
            ctx.enqueueWork(() -> {
                ServerPlayer player = ctx.getSender();
                if (available(player) && player.containerMenu instanceof WarframeMenu menu
                        && menu.containerId == msg.menuId() && menu.stillValid(player)) {
                    switchMenu(player, player::doCloseContainer);
                }
            });
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void requestOpen() { CHANNEL.sendToServer(new OpenRequest()); }
    public static void requestBack(int id) { CHANNEL.sendToServer(new BackRequest(id)); }

    private static boolean available(ServerPlayer player) {
        return player != null && player.isAlive() && !player.isSpectator() && !player.hasDisconnected();
    }

    public static void open(ServerPlayer player) {
        if (!available(player) || player.containerMenu != player.inventoryMenu) return;
        switchMenu(player, () -> NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inv, p) -> new WarframeMenu(id, inv), Component.translatable("menu.xlverswarframe.equipment"))));
    }

    // Both Forge openScreen and vanilla doCloseContainer run removed(), which would return/drop the cursor.
    // Transfer the exact server stack once, including if creation fails or another mod changes the destination.
    private static void switchMenu(ServerPlayer player, Runnable change) {
        transferCursor(player, change);
    }
}
