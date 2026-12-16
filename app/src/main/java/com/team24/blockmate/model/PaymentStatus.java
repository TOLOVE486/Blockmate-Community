package com.team24.blockmate.model;

/** Shared by flatmate payments and rent payments: only CONFIRMED ones count. */
public enum PaymentStatus {
    PENDING,
    CONFIRMED,
    REJECTED
}
