package com.xlxyvergil.xlverswarframe.contract;

import net.minecraft.world.item.ItemStack;

/** Server main thread; independent of Lib's weapon-only workbench session. */
public interface WorkbenchService {
    enum Verdict { ACCEPT, INVALID_HOST, INVALID_CONFIGURATION, STALE_OR_CORRUPT, OVER_CAPACITY }

    /**
     * Validate the complete proposed host stack, not only the changed card. Inputs are
     * detached snapshots and must not be modified or retained. Includes slot kinds,
     * unlock, compatibility, duplicates, polarity and total capacity including aura.
     * This is validation only: the owning real-stack session must snapshot all affected
     * inventory/cursor/host state, commit and read back or restore the whole transaction.
     */
    Verdict validateCandidate(ItemStack currentHost, ItemStack candidateHost);
}
