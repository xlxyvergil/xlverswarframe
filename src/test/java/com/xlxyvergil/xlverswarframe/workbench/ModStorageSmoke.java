package com.xlxyvergil.xlverswarframe.workbench;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import com.xlxyvergil.xlvlib.modding.ModdingCapacity;
import com.xlxyvergil.xlvlib.modding.ModdingMetadata;
import com.xlxyvergil.xlvlib.modding.ModdingPolarity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Rarity;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Registry-independent checks use actual serialized stack format, data resources and Lib math. */
public final class ModStorageSmoke {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    private static JsonObject resource(String path) {
        try (var in = ModStorageSmoke.class.getResourceAsStream("/data/xlverswarframe/" + path + ".json")) {
            return JsonParser.parseString(new String(Objects.requireNonNull(in).readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException ex) { throw new AssertionError(ex); }
    }
    private static void locked(CompoundTag host, ModFormat.State expected) {
        CompoundTag before = host.copy();
        check(ModFormat.read(host).state() == expected);
        check(ModFormat.stage(host, Map.of(), Map.of(), false) == null && before.equals(host));
    }
    public static void run() {
        CompoundTag host = new CompoundTag(), item = new CompoundTag(), tag = new CompoundTag();
        host.putString("xlcc_variant", "xlverswarframe:frame_alpha");
        host.putString("xlcc_series", "warframe");
        item.putString("id", "xlverswarframe:warframe_mod");
        item.putByte("Count", (byte) 1);
        item.put("tag", tag);
        tag.putString("xlcc_variant", "xlverswarframe:mod_normal");
        tag.putString("xlcc_series", "warframe_mod");
        tag.putInt(ModFormat.LEVEL, 3);
        WarframeExchangeSmoke.run(host, item);
        CompoundTag stored = ModFormat.stage(host, Map.of(0, item), Map.of(0, ModdingPolarity.VAZARIN), false);
        check(!host.contains(ModFormat.KEY));
        var data = ModFormat.read(stored);
        check(data.state() == ModFormat.State.OK && data.cards().get(0).equals(item));
        check(ModFormat.stage(stored, data.cards(), data.overrides(), data.catalyzed()).equals(stored));
        tag.putInt(ModFormat.LEVEL, 0);
        data.cards().get(0).remove("tag");
        check(ModFormat.read(stored).cards().get(0).getCompound("tag").getInt(ModFormat.LEVEL) == 3);
        var frame = resource("warframes/frame_alpha");
        var defaults = new ArrayList<ModdingPolarity>();
        frame.getAsJsonArray("xlverswarframe_initial_polarities").forEach(p -> defaults.add(ModdingPolarity.byId(p.getAsString())));
        check(CandidateAdapter.effective(defaults, data.overrides()).get(0) == ModdingPolarity.VAZARIN);
        check(defaults.get(0) == ModdingPolarity.MADURAI && frame.equals(resource("warframes/frame_alpha")));
        CompoundTag bad = stored.copy();
        bad.getCompound(ModFormat.KEY).putInt("version", 3);
        locked(bad, ModFormat.State.UNKNOWN_VERSION);
        bad.getCompound(ModFormat.KEY).putByte("version", (byte) 2);
        locked(bad, ModFormat.State.CORRUPT);
        bad = stored.copy();
        var saved = bad.getCompound(ModFormat.KEY).getCompound("cards").getCompound("0");
        saved.putByte("Count", (byte) 2);
        locked(bad, ModFormat.State.CORRUPT);
        saved.putByte("Count", (byte) 1);
        saved.getCompound("tag").put(ModFormat.KEY, new CompoundTag());
        locked(bad, ModFormat.State.CORRUPT);
        bad = stored.copy();
        bad.putString("big", "x".repeat(40000));
        locked(bad, ModFormat.State.LIMIT);
        bad = stored.copy();
        CompoundTag child = bad;
        for (int i = 0; i < 18; i++) { child.put("inner", new CompoundTag()); child = child.getCompound("inner"); }
        locked(bad, ModFormat.State.LIMIT);
        check(ModFormat.stage(host, Map.of(12, item), Map.of(), false) == null);
        check(ModFormat.stage(host, Map.of(), Map.of(2, ModdingPolarity.NONE), false) == null);
        var raw = resource("warframe_mods/mod_normal");
        var id = new ResourceLocation("xlverswarframe", "mod_normal");
        var metadata = ModdingMetadata.fromDefinitionJson(raw);
        for (int level : new int[]{0, 3, 5}) {
            tag.putInt(ModFormat.LEVEL, level);
            var fusion = CandidateAdapter.fusion(tag, 5, Rarity.COMMON, 0);
            var stats = StaticAttributeModifiers.resolveFromJson(id, raw, fusion);
            check(stats.isValid() && stats.find("health").amount() == level + 1);
            com.xlxyvergil.xlverswarframe.equipment.WarframeSetsSmoke.checkRank(id, stats);
            long cost = ModdingCapacity.baseCost(metadata, fusion.level() + 1);
            check(cost == 4 + level && ModdingCapacity.quote(cost, metadata.polarity(), defaults.get(0), true).actual() == (cost + 1) / 2);
        }
        tag.putInt(ModFormat.LEVEL, 6);
        check(CandidateAdapter.fusion(tag, 5, Rarity.COMMON, 0) == null);
        raw.add("xlverswarframe_applicability", JsonParser.parseString("[\"test:alpha\"]"));
        check(CandidateAdapter.applicability(raw, "test:alpha") == CandidateAdapter.Status.OK);
        check(CandidateAdapter.applicability(raw, "test:beta") == CandidateAdapter.Status.INAPPLICABLE);
        raw.addProperty("xlverswarframe_exclusive_group", "bare");
        check(CandidateAdapter.applicability(raw, "test:alpha") == CandidateAdapter.Status.UNSUPPORTED_DECLARATION);
        raw.addProperty("xlverswarframe_exclusive_group", "test:group");
        raw.addProperty("future_rule", true);
        check(CandidateAdapter.applicability(raw, "test:alpha") == CandidateAdapter.Status.UNSUPPORTED_DECLARATION);
        List<CandidateRules.Slot> full = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            var kind = i == 8 ? CandidateRules.Kind.AURA : i == 9 ? CandidateRules.Kind.SPECIAL
                    : i >= 10 ? CandidateRules.Kind.ARCANE : CandidateRules.Kind.NORMAL;
            full.add(new CandidateRules.Slot(true, new CandidateRules.Card("test:" + i, null, kind, true,
                    i == 8 || i >= 10 ? 0 : 4, i == 8 ? 6 : 0)));
        }
        check(CandidateRules.validate(full, 30) == CandidateRules.Result.ACCEPT);
        full.set(8, new CandidateRules.Slot(true, null));
        check(CandidateRules.validate(full, 30) == CandidateRules.Result.OVER_CAPACITY);
        System.out.println("ModStorageSmoke PASS: NBT, bounds, snapshots, polarity, declarations, fusion ranks, twelve-slot capacity");
    }
}
