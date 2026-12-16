package com.team24.blockmate.data.entity;

import androidx.room.Entity;

/**
 * For SHARED bills: one row per participant the payer picked (the payer may or may not be one).
 * For any bill: a row with waived = true means the payer waived that person's share (design doc section 3).
 */
@Entity(tableName = "bill_participants", primaryKeys = {"billId", "personId"})
public class BillParticipant {

    public long billId;
    public long personId;
    /** Optional custom amount for a SHARED bill; null means an equal split. */
    public Long customAmountCents;
    public boolean waived;

    public static BillParticipant of(long billId, long personId) {
        BillParticipant p = new BillParticipant();
        p.billId = billId;
        p.personId = personId;
        return p;
    }

    public BillParticipant copy() {
        BillParticipant p = of(billId, personId);
        p.customAmountCents = customAmountCents;
        p.waived = waived;
        return p;
    }
}
