package com.xlxyvergil.xlverswarframe.equipment;

import com.google.common.collect.MapMaker;
import com.xlxyvergil.xlvlib.fusion.FusionUpgradeUtil;
import com.xlxyvergil.xlvlib.sets.SetEffects;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.effects.ModEffectRegistry;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlverswarframe.workbench.CandidateRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

/** Server-thread immutable card snapshot. Absence is distinct from rank zero. */
public final class InstalledMods {
    public static final ResourceLocation AUGUR_SET = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "augur");
    public record PeriodicSource(ResourceLocation variant, int rank, ModEffectRegistry.PeriodicSpec spec) { }
    public record Snapshot(Map<ResourceLocation, Integer> levels, Map<ResourceLocation, Integer> auras,
                           int augurCount, List<PeriodicSource> periodicSources) {
        public Snapshot {
            levels = Map.copyOf(levels);
            auras = Map.copyOf(auras);
            periodicSources = List.copyOf(periodicSources);
        }
    }
    private static final Snapshot EMPTY = new Snapshot(Map.of(), Map.of(), 0, List.of());
    private static final Map<ServerPlayer, Snapshot> CACHE = new MapMaker().weakKeys().makeMap();
    private InstalledMods() { }

    static void refresh(ServerPlayer player, CandidateAdapter.Snapshot candidate) {
        int augurCount = SetEffects.live(player, AUGUR_SET).count();
        if (candidate == null || candidate.status() != CandidateAdapter.Status.OK) {
            CACHE.put(player, new Snapshot(Map.of(), Map.of(), augurCount, List.of()));
            Adaptation.clear(player);
            return;
        }
        Map<ResourceLocation, Integer> levels = new HashMap<>(), auras = new HashMap<>();
        List<PeriodicSource> periodic = new ArrayList<>();
        var cards = candidate.cards();
        for (var contribution : candidate.contributions()) {
            int slot = contribution.slot();
            if (slot < 0 || slot >= cards.size()) continue;
            ItemStack card = cards.get(slot);
            if (card.isEmpty()) continue;
            int rank = FusionUpgradeUtil.getLevel(card);
            levels.put(contribution.variant(), rank);
            if (slot == CandidateRules.AURA_SLOT) auras.put(contribution.variant(), rank);
            var spec = ModEffectRegistry.periodic(contribution.variant());
            if (spec != null) periodic.add(new PeriodicSource(contribution.variant(), rank, spec));
        }
        CACHE.put(player, new Snapshot(levels, auras, augurCount, periodic));
        if (!levels.containsKey(Adaptation.CARD_ID)) Adaptation.clear(player);
    }

    /** Returns only cached data; handlers never parse item NBT. */
    public static Snapshot snapshot(ServerPlayer player) { return CACHE.getOrDefault(player, EMPTY); }
    public static boolean has(ServerPlayer player, ResourceLocation id) { return snapshot(player).levels().containsKey(id); }
    public static OptionalInt level(ServerPlayer player, ResourceLocation id) { return find(snapshot(player).levels(), id); }
    public static OptionalInt auraLevel(ServerPlayer player, ResourceLocation id) { return find(snapshot(player).auras(), id); }
    private static OptionalInt find(Map<ResourceLocation, Integer> map, ResourceLocation id) {
        Integer value = map.get(id);
        return value == null ? OptionalInt.empty() : OptionalInt.of(value);
    }
    static void clear(ServerPlayer player) { CACHE.remove(player); Adaptation.clear(player); }
}
