package com.xlxyvergil.xlverswarframe.workbench;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Pure candidate checks only. This is not a persistence or inventory transaction API. */
public final class CandidateRules {
    public static final int NORMAL_SLOTS = 8;
    public static final int AURA_SLOT = 8;
    public static final int SPECIAL_SLOT = 9;
    public static final int ARCANE_START = 10;
    public static final int SLOT_COUNT = 12;

    public enum Kind { NORMAL, AURA, SPECIAL, ARCANE }
    public enum Result { ACCEPT, INVALID, OVER_CAPACITY }

    /** Resolved server-side definition; IDs and costs must never be accepted from a client. */
    public record Card(String id, String exclusiveGroup, Kind kind, boolean applicable,
                       long cost, long auraCapacity) { }

    public record Slot(boolean unlocked, Card card) { }

    private CandidateRules() { }

    /**
     * Validates all slots, including removal of an aura. Costs must already have been
     * calculated from trusted fusion/polarity definitions. Values are provisional and
     * do not specify game balance. No inputs are retained or modified.
     */
    public static Result validate(List<Slot> slots, long baseCapacity) {
        if (slots == null || slots.size() != SLOT_COUNT || baseCapacity < 0 || baseCapacity > 1_999_998) {
            return Result.INVALID;
        }
        Set<String> ids = new HashSet<>();
        Set<String> groups = new HashSet<>();
        long used = 0;
        long capacity = baseCapacity;
        for (int i = 0; i < SLOT_COUNT; i++) {
            Slot slot = slots.get(i);
            if (slot == null) return Result.INVALID;
            Card card = slot.card();
            if (card == null) continue;
            if (!slot.unlocked() || card.id() == null || card.id().isBlank()
                    || card.kind() == null || !card.applicable()
                    || card.cost() < 0 || card.cost() > 999_999
                    || card.auraCapacity() < 0 || card.auraCapacity() > 1_999_998
                    || !ids.add(card.id())) return Result.INVALID;
            String group = card.exclusiveGroup();
            if (group != null && (group.isBlank() || !groups.add(group))) return Result.INVALID;
            if (i == AURA_SLOT) {
                if (card.kind() != Kind.AURA || card.cost() != 0) return Result.INVALID;
                capacity += card.auraCapacity();
            } else if (i >= ARCANE_START) {
                if (card.kind() != Kind.ARCANE || card.cost() != 0 || card.auraCapacity() != 0) return Result.INVALID;
            } else {
                if (card.auraCapacity() != 0 || card.kind() == Kind.AURA || card.kind() == Kind.ARCANE
                        || (i == SPECIAL_SLOT ? card.kind() != Kind.SPECIAL : card.kind() != Kind.NORMAL)) return Result.INVALID;
                used += card.cost();
            }
        }
        return used > capacity ? Result.OVER_CAPACITY : Result.ACCEPT;
    }
}
