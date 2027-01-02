package com.xlxyvergil.xlverswarframe.equipment;

import com.xlxyvergil.xlvlib.shield.ShieldApi;
import com.xlxyvergil.xlvlib.shield.ShieldListener;
import com.xlxyvergil.xlverswarframe.Xlverswarframe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Installed once after the library shield backend has initialized. */
public final class CatalyzingShields {
    public static final ResourceLocation CARD_ID = ResourceLocation.fromNamespaceAndPath(Xlverswarframe.MODID, "catalyzing_shields");
    private static boolean installed;
    private CatalyzingShields() { }

    static void install() {
        if (installed) return;
        ShieldApi.addListener((entity, reason, before, after) -> {
            if (!(entity instanceof ServerPlayer player)) return;
            Adaptation.shieldChanged(player, reason, before, after);
            if (reason != ShieldListener.Reason.BREAK) return;
            var rank = InstalledMods.level(player, CARD_ID);
            if (rank.isPresent()) ShieldApi.setGateSeconds(player, 1.33D / 4D * (rank.getAsInt() + 1));
        });
        installed = true;
    }
}
