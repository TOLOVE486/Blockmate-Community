package com.team24.blockmate.model;

/**
 * Ledger entry types (design doc section 5). Amounts are always positive.
 * CHARGE / ADJUSTMENT: "from" owes "to"  -> from's net balance goes down, to's goes up.
 * REVERSAL / WAIVER / PAYMENT: offsets a debt from "from" to "to" -> from's net goes up, to's goes down.
 */
public enum EntryType {
    CHARGE(false),
    ADJUSTMENT(false),
    REVERSAL(true),
    WAIVER(true),
    PAYMENT(true);

    private final boolean offsetsDebt;

    EntryType(boolean offsetsDebt) {
        this.offsetsDebt = offsetsDebt;
    }

    /** True when this entry reduces what "from" owes "to" instead of adding to it. */
    public boolean offsetsDebt() {
        return offsetsDebt;
    }
}
