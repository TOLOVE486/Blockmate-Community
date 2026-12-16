package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.team24.blockmate.model.PaymentStatus;

import java.time.LocalDate;

/** Rent paid to the landlord outside the app, logged by the tenant and confirmed by the landlord. */
@Entity(tableName = "rent_payments", indices = {@Index("agreementId")})
public class RentPayment {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long agreementId;
    public long amountCents;
    public LocalDate paidOn;
    public String reference;
    public PaymentStatus status;

    public static RentPayment of(long id, long agreementId, long amountCents, LocalDate paidOn,
                                 String reference, PaymentStatus status) {
        RentPayment p = new RentPayment();
        p.id = id;
        p.agreementId = agreementId;
        p.amountCents = amountCents;
        p.paidOn = paidOn;
        p.reference = reference;
        p.status = status;
        return p;
    }

    public RentPayment copy() {
        return of(id, agreementId, amountCents, paidOn, reference, status);
    }
}
