package com.team24.blockmate.engine;

/** Immutable suggested payment, constructed in O(1); it does not change the ledger. */
public final class Transfer {
    public final long fromId;
    public final long toId;
    public final long cents;

    public Transfer(long fromId, long toId, long cents) {
        if (fromId == toId || cents <= 0) throw new IllegalArgumentException("Invalid transfer");
        this.fromId = fromId;
        this.toId = toId;
        this.cents = cents;
    }
}
