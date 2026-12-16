package com.team24.blockmate.model;

/** What a bill is for. Each category suggests a default split kind for the "new bill" form. */
public enum BillCategory {
    ELECTRICITY(BillKind.USAGE),
    WATER(BillKind.USAGE),
    GAS(BillKind.USAGE),
    INTERNET(BillKind.TENANCY),
    GROCERIES(BillKind.SHARED),
    DINING(BillKind.SHARED),
    OTHER(BillKind.SHARED);

    private final BillKind defaultKind;

    BillCategory(BillKind defaultKind) {
        this.defaultKind = defaultKind;
    }

    public BillKind defaultKind() {
        return defaultKind;
    }
}
