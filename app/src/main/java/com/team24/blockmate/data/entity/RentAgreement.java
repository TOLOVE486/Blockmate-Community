package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.team24.blockmate.model.RentFrequency;

import java.time.LocalDate;

/** A tenant's lease with the landlord. Rent continues until endDate even if the tenant moves out early. */
@Entity(tableName = "rent_agreements", indices = {@Index("tenantId")})
public class RentAgreement {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long tenantId;
    public long landlordId;
    public long amountCents;
    public RentFrequency frequency;
    public LocalDate startDate;
    /** Required. */
    public LocalDate endDate;

    public static RentAgreement of(long id, long tenantId, long landlordId, long amountCents,
                                   RentFrequency frequency, LocalDate startDate, LocalDate endDate) {
        RentAgreement a = new RentAgreement();
        a.id = id;
        a.tenantId = tenantId;
        a.landlordId = landlordId;
        a.amountCents = amountCents;
        a.frequency = frequency;
        a.startDate = startDate;
        a.endDate = endDate;
        return a;
    }

    public RentAgreement copy() {
        return of(id, tenantId, landlordId, amountCents, frequency, startDate, endDate);
    }
}
