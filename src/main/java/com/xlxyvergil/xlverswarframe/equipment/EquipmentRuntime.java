package com.xlxyvergil.xlverswarframe.equipment;

import com.google.common.collect.MapMaker;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.contract.EquipmentService;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import com.xlxyvergil.xlvlib.sets.SetEffects;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Server-authoritative player slot. No per-tick scans. */
@EventBusSubscriber(modid = Xlverswarframe.MODID)
public final class EquipmentRuntime implements EquipmentService {
    /** 1.21.1 NeoForge 数据附件：挂在玩家实体上的私有装备容器（持久化、随死亡复制）。 */
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Xlverswarframe.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<EquipmentData>> EQUIPMENT =
            ATTACHMENT_TYPES.register("equipment", () -> AttachmentType.<CompoundTag, EquipmentData>serializable(
                    holder -> new EquipmentData((Player) holder)).copyOnDeath().build());

    private record Applied(Holder<Attribute> attribute, ResourceLocation id) { }
    private static final Map<ServerPlayer, List<Applied>> APPLIED = new MapMaker().weakKeys().makeMap();
    public static final EquipmentRuntime INSTANCE = new EquipmentRuntime();
    private EquipmentRuntime() {}

    static EquipmentData data(Player player) { return player.getData(EQUIPMENT); }
    @Override public ItemStack snapshot(ServerPlayer player) { return data(player).getItem(0).copy(); }
    static boolean valid(ItemStack stack) { return stack.isEmpty() || CandidateAdapter.bounded(stack) && WarframeVariants.frame(stack) != null; }
    static boolean writable(ServerPlayer player) { return data(player).writable(); }

    static void changed(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            WarframeSets.INSTANCE.refresh(serverPlayer);
            pushView(serverPlayer);
        }
    }

    static void pushView(ServerPlayer player) {
        EquipmentData data = data(player);
        WarframeNetwork.sendSync(player, data.getItem(0).copy(), !data.writable(),
                WarframeSets.activeSets(player));
    }

    /** Server main thread; opens the inventory menu with the real Warframe slot. */
    static void openMenu(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator() || player.hasDisconnected()) return;
        if (!(player.containerMenu instanceof net.minecraft.world.inventory.InventoryMenu)) return;
        ItemStack carried = player.containerMenu.getCarried();
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> new WarframeMenu(id, inventory),
                Component.translatable("container.crafting")));
        if (player.containerMenu instanceof WarframeMenu) {
            if (!carried.isEmpty()) player.containerMenu.setCarried(carried);
            player.containerMenu.sendAllDataToRemote();
            pushView(player);
        } else if (!carried.isEmpty()) {
            player.containerMenu.setCarried(carried);
        }
    }

    /** Server main thread; returns to the vanilla inventory menu without sending a close packet. */
    static void closeMenu(ServerPlayer player) {
        if (player == null || !(player.containerMenu instanceof WarframeMenu menu)) return;
        ItemStack carried = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        player.doCloseContainer();
        if (!carried.isEmpty()) player.containerMenu.setCarried(carried);
        player.containerMenu.sendAllDataToRemote();
    }

    static Set<ResourceLocation> equippedMembers(ServerPlayer player) {
        EquipmentData data = data(player);
        if (!data.writable() || data.getItem(0).isEmpty()) return Set.of();
        return WarframeSets.members(CandidateAdapter.read(data.getItem(0)));
    }

    // Login, respawn and reload run after Lib's HIGH priority aggregate refresh.
    public static void refresh(ServerPlayer player) {
        apply(player, data(player).getItem(0));
    }

    private static void apply(ServerPlayer player, ItemStack stack) {
        float before = player.getHealth();
        for (Applied entry : APPLIED.getOrDefault(player, List.of())) {
            AttributeInstance instance = player.getAttribute(entry.attribute());
            if (instance != null) instance.removeModifier(entry.id());
        }
        List<Applied> applied = new ArrayList<>();
        var definition = WarframeVariants.frame(stack);
        var snapshot = definition == null ? null : CandidateAdapter.read(stack);
        InstalledMods.refresh(player, snapshot);
        if (definition != null) {
            var raw = WarframeVariants.FRAMES.rawJson(definition.id());
            // A known frame keeps its own stats even if the entire MOD layout is inactive.
            emit(player, applied, "frame/" + definition.id(), StaticAttributeModifiers.resolveFromJson(definition.id(), raw, null));
            if (snapshot.status() == CandidateAdapter.Status.OK) {
                boolean umbral = SetEffects.live(player, UmbralSet.ID).count() >= UmbralSet.TWO_PIECE_COUNT;
                for (var card : snapshot.contributions()) {
                    var attributes = umbral && UmbralSet.isMember(card.variant())
                            ? UmbralSet.scale(card.attributes(), UmbralSet.TWO_PIECE_MULTIPLIER)
                            : card.attributes();
                    emit(player, applied, "mod/" + card.slot() + "/" + card.variant(), attributes);
                }
            }
        }
        APPLIED.put(player, applied);
        if (before > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void emit(ServerPlayer player, List<Applied> applied, String source, StaticAttributeModifiers.Result result) {
        StaticAttributeModifiers.emit(result, (Holder<Attribute> attribute, AttributeModifier.Operation operation,
                                               double amount, String key) -> {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) return;
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID,
                    "modifier/" + UUID.nameUUIDFromBytes(("xlverswarframe:" + source + "/" + key).getBytes(StandardCharsets.UTF_8)));
            instance.removeModifier(id);
            instance.addTransientModifier(new AttributeModifier(id, amount, operation));
            applied.add(new Applied(attribute, id));
        });
    }

    @SubscribeEvent public static void reload(OnDatapackSyncEvent event) {
        ServerPlayer single = event.getPlayer();
        if (single != null) {
            WarframeSets.INSTANCE.refresh(single);
            pushView(single);
        } else {
            for (ServerPlayer player : event.getPlayerList().getPlayers()) {
                WarframeSets.INSTANCE.refresh(player);
                pushView(player);
            }
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { CatalyzingShields.install(); CardCombat.install(); WarframeSets.INSTANCE.refresh(player); pushView(player); }
    }

    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { WarframeSets.INSTANCE.refresh(player); pushView(player); }
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) InstalledMods.clear(player);
    }

    @SubscribeEvent public static void clone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer player) InstalledMods.clear(player);
    }

    // The demo set reads main/off-hand weapon cards; the registrant (this mod) owns that trigger.
    @SubscribeEvent public static void equipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSlot() != EquipmentSlot.MAINHAND
                && event.getSlot() != EquipmentSlot.OFFHAND) return;
        // The demo set and the warframe panel both read the hand weapon's cards; refresh and push
        // the panel view whenever the hand equipment changes (even if the item has no mods).
        WarframeSets.INSTANCE.refresh(player);
        pushView(player);
    }
}
