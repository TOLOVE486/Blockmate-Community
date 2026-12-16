package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.team24.blockmate.model.PaymentStatus;

import java.time.LocalDate;

/** A transfer between flatmates made outside the app. Only CONFIRMED payments become PAYMENT ledger entries. */
@Entity(tableName = "payments", indices = {@Index("unitId")})
public class Payment {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long unitId;
    /** The person who paid. */
    public long fromId;
    /** The person who received the money and confirms it. */
    public long toId;
    public long amountCents;
    public LocalDate paidOn;
    public String memo;
    public PaymentStatus status;

    public static Payment of(long id, long unitId, long fromId, long toId, long amountCents,
                             LocalDate paidOn, String memo, PaymentStatus status) {
        Payment p = new Payment();
        p.id = id;
        p.unitId = unitId;
        p.fromId = fromId;
        p.toId = toId;
        p.amountCents = amountCents;
        p.paidOn = paidOn;
        p.memo = memo;
        p.status = status;
        return p;
    }

    public Payment copy() {
        return of(id, unitId, fromId, toId, amountCents, paidOn, memo, status);
    }
}
