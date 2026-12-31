package com.xlxyvergil.xlverswarframe.contract;

import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Server main thread only; refresh is change-driven, never a per-tick scan. */
public interface EffectsService {
    /** Immutable snapshot of distinct valid member IDs from currently equipped warframe only. */
    Set<ResourceLocation> equippedMembers(ServerPlayer player);

    /**
     * Rebuild in order: equipped source, aggregate distinct set members, temporary
     * attributes; remove prior modifiers first. Must not notify equipment recursively.
     * Trigger on supported equipment writes, login/clone, reload, other source changes.
     */
    void refresh(ServerPlayer player);
}
