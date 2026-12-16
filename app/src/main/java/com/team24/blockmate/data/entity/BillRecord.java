package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.model.BillStatus;

import java.time.LocalDate;

/**
 * One row per bill of any kind. Room cannot map an abstract class hierarchy, so the engine's
 * BillFactory turns each record into TenancyBill / UsageBill / SharedExpense by {@link #kind}.
 * A SHARED bill has periodStart == periodEnd (the day it happened).
 */
@Entity(tableName = "bills", indices = {@Index("unitId")})
public class BillRecord {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long unitId;
    public BillKind kind;
    public BillCategory category;
    public LocalDate periodStart;
    public LocalDate periodEnd;
    public long amountCents;
    public long payerId;
    public LocalDate enteredOn;
    public BillStatus status;
    public String note;

    public static BillRecord of(long id, long unitId, BillKind kind, BillCategory category,
                                LocalDate periodStart, LocalDate periodEnd, long amountCents,
                                long payerId, LocalDate enteredOn, String note) {
        BillRecord b = new BillRecord();
        b.id = id;
        b.unitId = unitId;
        b.kind = kind;
        b.category = category;
        b.periodStart = periodStart;
        b.periodEnd = periodEnd;
        b.amountCents = amountCents;
        b.payerId = payerId;
        b.enteredOn = enteredOn;
        b.status = BillStatus.ACTIVE;
        b.note = note;
        return b;
    }

    public BillRecord copy() {
        BillRecord b = of(id, unitId, kind, category, periodStart, periodEnd, amountCents, payerId, enteredOn, note);
        b.status = status;
        return b;
    }
}
