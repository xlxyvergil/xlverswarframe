package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Optional;

/**
 * Inventory side-panel protocol (v6).
 * C2S transfer: 0 = swap equipped with cursor, 1 = unequip to free slot, 2 = quick-equip inventory index.
 * S2C sync: equipped stack, locked flag and demo-set counts for the side panel.
 */
public final class WarframeNetwork {
    private static final String VERSION = "6";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Xlverswarframe.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
    private WarframeNetwork() {}

    public record TransferRequest(int action, int index) {}
    public record SyncData(ItemStack stack, boolean locked, int pieces, int total) {}

    public static void register() {
        CHANNEL.registerMessage(0, TransferRequest.class,
                (msg, buf) -> { buf.writeVarInt(msg.action()); buf.writeVarInt(msg.index()); },
                buf -> new TransferRequest(buf.readVarInt(), buf.readVarInt()),
                (msg, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> EquipmentRuntime.transfer(ctx.getSender(), msg.action(), msg.index()));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, SyncData.class,
                (msg, buf) -> {
                    buf.writeItem(msg.stack());
                    buf.writeBoolean(msg.locked());
                    buf.writeVarInt(msg.pieces());
                    buf.writeVarInt(msg.total());
                },
                buf -> new SyncData(buf.readItem(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt()),
                (msg, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> EquipmentClientView.accept(msg.stack(), msg.locked(), msg.pieces(), msg.total()));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void requestTransfer(int action, int index) {
        CHANNEL.sendToServer(new TransferRequest(action, index));
    }

    /** Server main thread only. */
    static void sendSync(ServerPlayer player, ItemStack stack, boolean locked, int pieces, int total) {
        if (player == null || player.connection == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncData(stack.copy(), locked, pieces, total));
    }
}
