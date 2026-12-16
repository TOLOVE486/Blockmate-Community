package com.team24.blockmate.model;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Second-hand listing state machine (design doc section 6):
 * AVAILABLE -> RESERVED; RESERVED -> AVAILABLE or SOLD; SOLD is final.
 * Who may make a transition (seller or reserver) is checked by the caller, not here.
 */
public enum ListingStatus {
    AVAILABLE,
    RESERVED,
    SOLD;

    private static final Map<ListingStatus, Set<ListingStatus>> ALLOWED = new EnumMap<>(ListingStatus.class);

    static {
        ALLOWED.put(AVAILABLE, EnumSet.of(RESERVED));
        ALLOWED.put(RESERVED, EnumSet.of(AVAILABLE, SOLD));
        ALLOWED.put(SOLD, EnumSet.noneOf(ListingStatus.class));
    }

    public boolean canTransitionTo(ListingStatus next) {
        return ALLOWED.get(this).contains(next);
    }

    /** Returns the new status, or throws if this move is not allowed. */
    public ListingStatus transitionTo(ListingStatus next) throws InvalidStateTransitionException {
        if (!canTransitionTo(next)) {
            throw new InvalidStateTransitionException(this, next);
        }
        return next;
    }
}
