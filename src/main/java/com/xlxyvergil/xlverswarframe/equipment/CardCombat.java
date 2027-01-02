package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlvlib.combat.CombatRegistry;
import com.xlxyvergil.xlvlib.combat.CombatRule;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import javax.annotation.Nullable;

/** One rule for conditional damage reduction, registered once before player combat. */
public final class CardCombat {
    private static final ResourceLocation AVIATOR = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "aviator");
    private static boolean installed;
    private CardCombat() { }
    static void install() {
        if (installed) return;
        CombatRegistry.register("xlverswarframe:cards", new CombatRule() {
            @Override public float amplify(LivingEntity target, @Nullable DamageSource source, float amount) {
                if (source == null || !(source.getEntity() instanceof ServerPlayer attacker)) return amount;
                return (float) (amount * (1D + .10D * InstalledMods.snapshot(attacker).augurCount()));
            }
            @Override public float mitigate(LivingEntity target, @Nullable DamageSource source, float amount) {
                if (!(target instanceof ServerPlayer player) || source == null) return amount;
                amount = Adaptation.mitigate(player, source, amount);
                if (player.onGround() || source.is(DamageTypes.FALL)) return amount;
                var rank = InstalledMods.level(player, AVIATOR);
                return rank.isEmpty() ? amount : (float) (amount * (1D - .1D * (rank.getAsInt() + 1)));
            }
            @Override public void afterDamage(LivingEntity target, DamageSource source) {
                if (target instanceof ServerPlayer player) Adaptation.healthDamage(player, source);
            }
        });
        installed = true;
    }
}
