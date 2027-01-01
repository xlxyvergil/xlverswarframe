package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlverswarframe.config.WarframeConfig;
import com.xlxyvergil.xlverswarframe.content.WarframeVariants;
import com.xlxyvergil.xlverswarframe.workbench.CandidateAdapter;
import com.xlxyvergil.xlverswarframe.workbench.CandidateRules;
import com.xlxyvergil.xlvlib.fusion.FusionUpgradeUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Corrosive Projection aura: on entity join, non-player living entities get a transient armor
 * modifier based on the number of Corrosive Projection wearers within 64 blocks.
 * The snapshot is intentionally evaluated only on join/load; later movement or equipment
 * changes do not refresh existing entities.
 */
@Mod.EventBusSubscriber(modid = Xlverswarframe.MODID)
public final class CorrosiveProjectionAura {
    public static final ResourceLocation CARD_ID = new ResourceLocation(Xlverswarframe.MODID, "corrosive_projection");
    public static final double RANGE = 64.0D;
    public static final double BASE_REDUCTION = 0.03D;
    public static final int MAX_LEVEL = 5;
    public static final double MAX_REDUCTION = 0.72D;
    private static final UUID MODIFIER_ID = UUID.nameUUIDFromBytes(
            "xlverswarframe:corrosive_projection".getBytes(StandardCharsets.UTF_8));

    private CorrosiveProjectionAura() {
    }

    /** Linear card value: 3% at rank 0, +3% per level, capped at rank 5 (18%). */
    public static double reductionForLevel(int level) {
        return BASE_REDUCTION * (Math.max(0, Math.min(MAX_LEVEL, level)) + 1);
    }

    /** Reads the equipped Warframe's aura card from an already validated snapshot. */
    static double cardReduction(CandidateAdapter.Snapshot snapshot) {
        if (snapshot.status() != CandidateAdapter.Status.OK) return 0.0D;
        var cards = snapshot.cards();
        if (cards.size() <= CandidateRules.AURA_SLOT) return 0.0D;
        ItemStack card = cards.get(CandidateRules.AURA_SLOT);
        if (card.isEmpty()) return 0.0D;
        var definition = WarframeVariants.mod(card);
        if (definition == null || !definition.id().equals(CARD_ID)) return 0.0D;
        return reductionForLevel(FusionUpgradeUtil.getLevel(card));
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof LivingEntity living)) return;
        if (living instanceof Player) return;
        if (WarframeConfig.isCorrosiveProjectionWhitelisted(living)) return;
        apply(living, reductionNear(living));
    }

    /** Sum of nearby players' Corrosive Projection values, capped at 72%; counts only wearers. */
    static double reductionNear(LivingEntity target) {
        double total = 0.0D;
        double rangeSq = RANGE * RANGE;
        for (Player player : target.level().players()) {
            if (!(player instanceof ServerPlayer server)) continue;
            if (!server.isAlive() || server.isSpectator() || server.level() != target.level()) continue;
            if (server.distanceToSqr(target) > rangeSq) continue;
            total += equippedReduction(server);
        }
        return Math.min(MAX_REDUCTION, total);
    }

    /** Reads the player's equipped Warframe aura slot at event time; nothing is stored on the player. */
    static double equippedReduction(ServerPlayer player) {
        ItemStack frame = EquipmentRuntime.data(player).getItem(0);
        if (frame.isEmpty()) return 0.0D;
        return cardReduction(CandidateAdapter.read(frame));
    }

    /** Applies (or clears) the armor modifier: MULTIPLY_TOTAL -0.72 yields the 0.28 minimum. */
    static void apply(LivingEntity target, double reduction) {
        AttributeInstance armor = target.getAttribute(Attributes.ARMOR);
        if (armor == null) return;
        armor.removeModifier(MODIFIER_ID);
        if (reduction > 0.0D) {
            armor.addTransientModifier(new AttributeModifier(MODIFIER_ID, "xlverswarframe corrosive projection",
                    -reduction, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    static UUID modifierId() {
        return MODIFIER_ID;
    }
}
