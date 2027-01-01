package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Inventory side-panel protocol (v8).
 * C2S: 0 = open the Warframe inventory menu, 2 = close it back to the vanilla inventory menu.
 * S2C: 1 = equipped state view (locked flag and the active set rows) for the side panel.
 */
public final class WarframeNetwork {
    private static final String VERSION = "8";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Xlverswarframe.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private WarframeNetwork() {}

    public record OpenRequest() {}
    public record CloseRequest() {}
    public record SyncData(ItemStack stack, boolean locked, List<EquipmentClientView.SetRow> sets) {}

    public static void register() {
        CHANNEL.registerMessage(0, OpenRequest.class,
                (msg, buf) -> { },
                buf -> new OpenRequest(),
                (msg, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> EquipmentRuntime.openMenu(ctx.getSender()));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, SyncData.class,
                (msg, buf) -> {
                    buf.writeItem(msg.stack());
                    buf.writeBoolean(msg.locked());
                    buf.writeVarInt(msg.sets().size());
                    for (var row : msg.sets()) {
                        buf.writeUtf(row.translationKey(), 256);
                        buf.writeVarInt(row.pieces());
                        buf.writeVarInt(row.total());
                    }
                },
                buf -> {
                    ItemStack stack = buf.readItem();
                    boolean locked = buf.readBoolean();
                    int count = buf.readVarInt();
                    List<EquipmentClientView.SetRow> rows = new ArrayList<>(Math.min(count, 64));
                    for (int i = 0; i < count && i < 64; i++) {
                        rows.add(new EquipmentClientView.SetRow(buf.readUtf(256), buf.readVarInt(), buf.readVarInt()));
                    }
                    return new SyncData(stack, locked, rows);
                },
                (msg, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> EquipmentClientView.accept(msg.stack(), msg.locked(), msg.sets()));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, CloseRequest.class,
                (msg, buf) -> { },
                buf -> new CloseRequest(),
                (msg, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> EquipmentRuntime.closeMenu(ctx.getSender()));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void requestOpen() {
        CHANNEL.sendToServer(new OpenRequest());
    }

    public static void requestClose() {
        CHANNEL.sendToServer(new CloseRequest());
    }

    /** Server main thread only. */
    static void sendSync(ServerPlayer player, ItemStack stack, boolean locked, List<EquipmentClientView.SetRow> sets) {
        if (player == null || player.connection == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncData(stack.copy(), locked, List.copyOf(sets)));
    }
}
