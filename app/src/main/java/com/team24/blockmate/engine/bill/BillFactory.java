package com.team24.blockmate.engine.bill;

import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.model.BillKind;

import java.util.Collections;
import java.util.List;

/**
 * Converts one Room bill record and its participants into a polymorphic pure-Java bill.
 * O(R) to copy shared participants; otherwise O(1).
 */
public final class BillFactory {

    private BillFactory() { }

    public static Bill from(BillRecord record, List<BillParticipant> participants) {
        if (record == null || record.kind == null) {
            throw new IllegalArgumentException("Bill kind is required");
        }
        List<BillParticipant> people = participants == null ? Collections.emptyList() : participants;
        switch (record.kind) {
            case TENANCY:
                return new TenancyBill(record);
            case USAGE:
                return new UsageBill(record);
            case SHARED:
                return new SharedExpense(record, people);
            default:
                throw new IllegalArgumentException("Unsupported bill kind: " + record.kind);
        }
    }
}
