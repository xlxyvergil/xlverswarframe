package com.xlxyvergil.xlverswarframe.effects;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.function.Supplier;

/** Card-driven periodic specifications and rank-dependent behavior descriptions. */
public final class ModEffectRegistry {
    public enum Target { PLAYER, MONSTER }
    public record PeriodicSpec(Target target, Supplier<MobEffect> effect, double radiusPerRank,
                               boolean includeSelf, int durationTicks, int intervalTicks, boolean rankAmplifier) {
        public double radius(int rank) { return radiusPerRank < 0 ? -radiusPerRank : radiusPerRank * (rank + 1); }
        public int amplifier(int rank) { return rankAmplifier ? rank : 0; }
    }
    private static PeriodicSpec player(Supplier<MobEffect> effect) {
        return new PeriodicSpec(Target.PLAYER, effect, -64D, true, 100, 40, true);
    }
    private static PeriodicSpec monster() {
        return new PeriodicSpec(Target.MONSTER, () -> MobEffects.GLOWING.value(), 5D, false, 200, 40, false);
    }
    private static final Map<String, PeriodicSpec> SPECS = Map.ofEntries(
            Map.entry("swift_momentum", player(WarframeMobEffects.SWIFT_MOMENTUM)),
            Map.entry("ready_steel", player(WarframeMobEffects.READY_STEEL)),
            Map.entry("sprint_boost", player(WarframeMobEffects.SPRINT_BOOST)),
            Map.entry("physique", player(WarframeMobEffects.PHYSIQUE)),
            Map.entry("stand_united", player(WarframeMobEffects.STAND_UNITED)),
            Map.entry("worthy_comradery", player(WarframeMobEffects.WORTHY_COMRADERY)),
            Map.entry("rejuvenation", player(WarframeMobEffects.REJUVENATION)),
            Map.entry("dreamers_bond", player(WarframeMobEffects.DREAMERS_BOND)),
            Map.entry("enemy_radar", player(WarframeMobEffects.ENEMY_RADAR)),
            Map.entry("dead_eye", player(WarframeMobEffects.DEAD_EYE)),
            Map.entry("shotgun_amp", player(WarframeMobEffects.SHOTGUN_AMP)),
            Map.entry("rifle_amp", player(WarframeMobEffects.RIFLE_AMP)),
            Map.entry("pistol_amp", player(WarframeMobEffects.PISTOL_AMP)),
            Map.entry("steel_charge", player(WarframeMobEffects.STEEL_CHARGE)),
            Map.entry("enemy_sense", monster()), Map.entry("vigilante_pursuit", monster()));
    private ModEffectRegistry() { }
    public static PeriodicSpec periodic(ResourceLocation id) {
        return id != null && Xlverswarframe.MODID.equals(id.getNamespace()) ? SPECS.get(id.getPath()) : null;
    }
    private static String number(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        return text.endsWith(".00") ? text.substring(0, text.length() - 3) : text.endsWith("0") ? text.substring(0, text.length() - 1) : text;
    }
    public static List<Component> tooltip(ResourceLocation id, int rank) {
        if (id == null || !Xlverswarframe.MODID.equals(id.getNamespace())) return List.of();
        int n = Math.max(0, rank) + 1;
        String path = id.getPath();
        double a;
        switch (path) {
            case "adaptation": return line(path, number(10D*n/11), number(20D*n/11));
            case "rapid_resilience": a = 75D*n/6; break;
            case "evasive_recovery": return line(path, number(75D*n), number(5D*n));
            case "sure_footed": a = 60D*n/4; break;
            case "primed_sure_footed": a = 100D*n/11; break;
            case "fortitude": a = 40D*n/4; break;
            case "aviator": a = 40D*n/4; break;
            case "regenerating_vitality": a = 25D*n/11; break;
            case "catalyzing_shields": a = 1.33D*n/4; break;
            case "enemy_sense", "vigilante_pursuit", "enemy_radar": a = 5D*n; break;
            case "swift_momentum": a = n; break;
            case "ready_steel": a = 4D*n; break;
            case "sprint_boost": a = 2.5D*n; break;
            case "physique": a = 20D*n/6; break;
            case "stand_united": a = 25D*n/6; break;
            case "worthy_comradery": a = 12.5D*n; break;
            case "rejuvenation": a = .5D*n; break;
            case "dreamers_bond": a = .25D*n; break;
            case "dead_eye": a = 8.75D*n; break;
            case "shotgun_amp": a = 3D*n; break;
            case "rifle_amp", "pistol_amp": a = 4.5D*n; break;
            case "steel_charge": a = 10D*n; break;
            case "shield_disruption", "corrosive_projection": a = 3D*n; break;
            case "augur_accord": return line(path);
            default: return List.of();
        }
        return line(path, number(a));
    }
    private static List<Component> line(String path, Object... args) {
        return List.of(Component.translatable("tooltip.xlverswarframe.card." + path, args).withStyle(ChatFormatting.GOLD));
    }
}
