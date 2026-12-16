package com.team24.blockmate.data.entity;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import com.team24.blockmate.model.EntryType;

import java.time.LocalDate;

/**
 * Append-only ledger line. Entries are never updated or deleted; corrections are new entries.
 * See {@link EntryType} for how each type moves the two people's net balances.
 */
@Entity(tableName = "ledger_entries", indices = {@Index("unitId"), @Index("billId")})
public class LedgerEntry {

    @PrimaryKey(autoGenerate = true)
    public long id;
    public long unitId;
    public EntryType type;
    public long fromId;
    public long toId;
    /** Always positive. */
    public long amountCents;
    public Long billId;
    public Long paymentId;
    public LocalDate createdOn;
    public String memo;

    public static LedgerEntry of(long unitId, EntryType type, long fromId, long toId, long amountCents,
                                 Long billId, Long paymentId, LocalDate createdOn, String memo) {
        LedgerEntry e = new LedgerEntry();
        e.unitId = unitId;
        e.type = type;
        e.fromId = fromId;
        e.toId = toId;
        e.amountCents = amountCents;
        e.billId = billId;
        e.paymentId = paymentId;
        e.createdOn = createdOn;
        e.memo = memo;
        return e;
    }

    public LedgerEntry copy() {
        LedgerEntry e = of(unitId, type, fromId, toId, amountCents, billId, paymentId, createdOn, memo);
        e.id = id;
        return e;
    }
}
