package com.xlxyvergil.xlverswarframe.equipment;

import com.google.common.collect.MapMaker;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.contract.EquipmentService;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import com.xlxyvergil.xlvlib.sets.SetEffects;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Server-authoritative player slot. No per-tick scans. */
@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID)
public final class EquipmentRuntime implements EquipmentService {
    private static final class Token {
        static final Capability<EquipmentData> CAP = CapabilityManager.get(new CapabilityToken<>() {});
    }
    private static final ResourceLocation KEY = new ResourceLocation(Xlverswarframe.MODID, "equipment");
    private record Applied(Attribute attribute, UUID id) { }
    private static final Map<ServerPlayer, List<Applied>> APPLIED = new MapMaker().weakKeys().makeMap();
    // Forge removes the old player before restoreFrom/Clone. Index just our provider's data by
    // identity (entity IDs change); weak values avoid retaining the owner through its container.
    private static final Map<ServerPlayer, EquipmentData> CLONE_SOURCE = new MapMaker().weakKeys().weakValues().makeMap();
    public static final EquipmentRuntime INSTANCE = new EquipmentRuntime();
    private EquipmentRuntime() {}

    public static void register(RegisterCapabilitiesEvent event) { event.register(EquipmentData.class); }
    static EquipmentData data(Player player) { return player.getCapability(Token.CAP).orElseThrow(() -> new IllegalStateException("Missing equipment capability")); }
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
        player.getCapability(Token.CAP).ifPresent(data -> {
            WarframeNetwork.sendSync(player, data.getItem(0).copy(), !data.writable(),
                    WarframeSets.activeSets(player));
        });
    }

    /** Server main thread; opens the inventory menu with the real Warframe slot. */
    static void openMenu(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator() || player.hasDisconnected()) return;
        if (!(player.containerMenu instanceof net.minecraft.world.inventory.InventoryMenu)) return;
        ItemStack carried = player.containerMenu.getCarried();
        player.containerMenu.setCarried(ItemStack.EMPTY);
        net.minecraftforge.network.NetworkHooks.openScreen(player, new net.minecraft.world.SimpleMenuProvider(
                (id, inventory, p) -> new WarframeMenu(id, inventory),
                net.minecraft.network.chat.Component.translatable("container.crafting")));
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
        return player.getCapability(Token.CAP).map(data -> {
            if (!data.writable() || data.getItem(0).isEmpty()) return Set.<ResourceLocation>of();
            return WarframeSets.members(CandidateAdapter.read(data.getItem(0)));
        }).orElse(Set.of());
    }

    // Login, respawn and reload run after Lib's HIGH priority aggregate refresh.
    public static void refresh(ServerPlayer player) {
        player.getCapability(Token.CAP).ifPresent(data -> apply(player, data.getItem(0)));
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
        StaticAttributeModifiers.emit(result, (attribute, operation, amount, key) -> {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) return;
            UUID id = UUID.nameUUIDFromBytes(("xlverswarframe:" + source + "/" + key).getBytes(StandardCharsets.UTF_8));
            instance.removeModifier(id);
            instance.addTransientModifier(new AttributeModifier(id, "xlverswarframe " + key, amount, operation));
            applied.add(new Applied(attribute, id));
        });
    }

    @SubscribeEvent public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof ServerPlayer player)) return;
        EquipmentData data = new EquipmentData(player);
        CLONE_SOURCE.put(player, data);
        Provider provider = new Provider(data);
        event.addCapability(KEY, provider);
        event.addListener(provider::invalidate);
    }

    static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final EquipmentData data;
        private LazyOptional<EquipmentData> ref;
        Provider(EquipmentData data) { this.data = data; }
        @Override public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return cap == Token.CAP ? handle().cast() : LazyOptional.empty();
        }
        LazyOptional<EquipmentData> handle() {
            // Same player may be accessible again after vanilla dimension transfer.
            if (ref == null) ref = LazyOptional.of(() -> data);
            return ref;
        }
        void invalidate() {
            var previous = ref;
            ref = null;
            if (previous != null) previous.invalidate();
        }
        @Override public CompoundTag serializeNBT() { return data.save(); }
        @Override public void deserializeNBT(CompoundTag nbt) { data.load(nbt); }
    }

    @SubscribeEvent public static void clone(PlayerEvent.Clone event) {
        if (!(event.getOriginal() instanceof ServerPlayer old) || !(event.getEntity() instanceof ServerPlayer next) || old == next) return;
        InstalledMods.clear(old);
        EquipmentData source = CLONE_SOURCE.get(old);
        if (source != null) next.getCapability(Token.CAP).ifPresent(target -> target.load(source.save()));
    }

    @SubscribeEvent public static void reload(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) event.getPlayers().forEach(player -> { WarframeSets.INSTANCE.refresh(player); pushView(player); });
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

    // The demo set reads main/off-hand weapon cards; the registrant (this mod) owns that trigger.
    @SubscribeEvent public static void equipmentChange(net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSlot() != net.minecraft.world.entity.EquipmentSlot.MAINHAND
                && event.getSlot() != net.minecraft.world.entity.EquipmentSlot.OFFHAND) return;
        // The demo set and the warframe panel both read the hand weapon's cards; refresh and push
        // the panel view whenever the hand equipment changes (even if the item has no mods).
        WarframeSets.INSTANCE.refresh(player);
        pushView(player);
    }

    private static Object weaponMods(ItemStack stack) {
        return stack != null && com.xlxyvergil.xlvlib.weapon.WeaponMods.hasModsKey(stack)
                ? stack.getTag().get(com.xlxyvergil.xlvlib.weapon.WeaponMods.KEY) : null;
    }
}
