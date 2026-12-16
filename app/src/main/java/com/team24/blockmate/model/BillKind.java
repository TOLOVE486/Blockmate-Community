package com.team24.blockmate.model;

/**
 * How a bill is split between flatmates (design doc section 3).
 * Stored in the bills table; BillFactory (engine) turns each kind into its Bill subclass.
 */
public enum BillKind {
    /** Split per day among people in residency, absences ignored (e.g. internet). */
    TENANCY,
    /** Split per day among people actually present (e.g. electricity, water, gas). */
    USAGE,
    /** Split among participants picked by the payer (e.g. groceries, a shared dinner). */
    SHARED
}
