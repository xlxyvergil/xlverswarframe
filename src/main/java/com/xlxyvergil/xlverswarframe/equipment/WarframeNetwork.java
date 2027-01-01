package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventory side-panel protocol (NeoForge 1.21.1 payloads, protocol v1).
 * C2S: open the Warframe inventory menu / close it back to the vanilla inventory menu.
 * S2C: equipped state view (locked flag and the active set rows) for the side panel.
 */
public final class WarframeNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private WarframeNetwork() {}

    /** Client → server: open the Warframe inventory menu. */
    public record OpenRequest() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<OpenRequest> TYPE = new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "open_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenRequest> STREAM_CODEC =
                StreamCodec.unit(new OpenRequest());

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

        public static void handle(OpenRequest packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    EquipmentRuntime.openMenu(player);
                }
            });
        }
    }

    /** Client → server: close the Warframe menu back to the vanilla inventory menu. */
    public record CloseRequest() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<CloseRequest> TYPE = new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "close_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CloseRequest> STREAM_CODEC =
                StreamCodec.unit(new CloseRequest());

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

        public static void handle(CloseRequest packet, IPayloadContext context) {
            context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    EquipmentRuntime.closeMenu(player);
                }
            });
        }
    }

    /** Server → client: equipped state view for the side panel. */
    public record SyncData(ItemStack stack, boolean locked, List<EquipmentClientView.SetRow> sets)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<SyncData> TYPE = new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "sync_data"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SyncData> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public SyncData decode(RegistryFriendlyByteBuf buf) {
                ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                boolean locked = buf.readBoolean();
                int count = buf.readVarInt();
                List<EquipmentClientView.SetRow> rows = new ArrayList<>(Math.min(count, 64));
                for (int i = 0; i < count && i < 64; i++) {
                    rows.add(new EquipmentClientView.SetRow(buf.readUtf(256), buf.readVarInt(), buf.readVarInt()));
                }
                return new SyncData(stack, locked, rows);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, SyncData packet) {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, packet.stack());
                buf.writeBoolean(packet.locked());
                buf.writeVarInt(packet.sets().size());
                for (var row : packet.sets()) {
                    buf.writeUtf(row.translationKey(), 256);
                    buf.writeVarInt(row.pieces());
                    buf.writeVarInt(row.total());
                }
            }
        };

        @Override public CustomPacketPayload.Type<? extends CustomPacketPayload> type() { return TYPE; }

        public static void handle(SyncData packet, IPayloadContext context) {
            context.enqueueWork(() -> EquipmentClientView.accept(packet.stack(), packet.locked(), packet.sets()));
        }
    }

    /** 在 mod 总线注册三个载荷（打开 / 关闭 / 同步）。 */
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);
        registrar.playToServer(OpenRequest.TYPE, OpenRequest.STREAM_CODEC, OpenRequest::handle);
        registrar.playToServer(CloseRequest.TYPE, CloseRequest.STREAM_CODEC, CloseRequest::handle);
        registrar.playToClient(SyncData.TYPE, SyncData.STREAM_CODEC, SyncData::handle);
    }

    public static void requestOpen() {
        PacketDistributor.sendToServer(new OpenRequest());
    }

    public static void requestClose() {
        PacketDistributor.sendToServer(new CloseRequest());
    }

    /** Server main thread only. */
    static void sendSync(ServerPlayer player, ItemStack stack, boolean locked, List<EquipmentClientView.SetRow> sets) {
        if (player == null || player.connection == null) return;
        PacketDistributor.sendToPlayer(player, new SyncData(stack.copy(), locked, List.copyOf(sets)));
    }
}
