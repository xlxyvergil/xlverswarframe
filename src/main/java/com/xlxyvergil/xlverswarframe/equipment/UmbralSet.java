package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import com.xlxyvergil.xlvlib.attribute.StaticAttributeModifiers;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Warframe Umbral set using the two Umbral cards currently available (Umbral Vitality and Umbral Fiber).
 * Two equipped pieces scale each member card's primary effects by x1.3 (set rank 2 values).
 */
public final class UmbralSet {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "umbral");
    public static final ResourceLocation VITALITY = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "umbral_vitality");
    public static final ResourceLocation FIBER = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "umbral_fiber");
    public static final int TWO_PIECE_COUNT = 2;
    public static final double TWO_PIECE_MULTIPLIER = 1.3D;

    private UmbralSet() { }

    public static boolean isMember(ResourceLocation id) {
        return VITALITY.equals(id) || FIBER.equals(id);
    }

    public static boolean twoPieceActive(Collection<ResourceLocation> installed) {
        return installed.contains(VITALITY) && installed.contains(FIBER);
    }

    public static double multiplier(Collection<ResourceLocation> installed) {
        return twoPieceActive(installed) ? TWO_PIECE_MULTIPLIER : 1.0D;
    }

    public static StaticAttributeModifiers.Result scale(StaticAttributeModifiers.Result result, double multiplier) {
        if (result == null || !result.isValid() || multiplier == 1.0D) return result;
        List<StaticAttributeModifiers.Resolved> scaled = new ArrayList<>(result.modifiers().size());
        for (StaticAttributeModifiers.Resolved entry : result.modifiers()) {
            scaled.add(new StaticAttributeModifiers.Resolved(entry.declaration(), entry.amount() * multiplier));
        }
        return new StaticAttributeModifiers.Result(StaticAttributeModifiers.Status.VALID, scaled, null);
    }
}
