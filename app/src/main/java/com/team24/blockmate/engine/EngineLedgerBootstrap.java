package com.team24.blockmate.engine;

import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Unit;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.LedgerBootstrap;
import com.team24.blockmate.engine.bill.BillFactory;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.model.EntryType;
import com.team24.blockmate.model.PaymentStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Rebuilds seed ledger facts in O(B * (D(R+A)+R log R) + P) time; never hardcodes balances. */
public final class EngineLedgerBootstrap implements LedgerBootstrap {
    private final LedgerService ledger = new LedgerService();

    @Override
    public List<LedgerEntry> buildInitialLedger(BlockmateRepository repository, LocalDate today) {
        List<LedgerEntry> entries = new ArrayList<>();
        for (Unit unit : repository.getUnits()) {
            for (BillRecord record : repository.getBillsForUnit(unit.id)) {
                if (record.status == BillStatus.ACTIVE) {
                    entries.addAll(ledger.post(BillFactory.from(record,
                            repository.getParticipants(record.id)), repository.getTimeline(unit.id), today));
                }
            }
            for (Payment payment : repository.getPaymentsForUnit(unit.id)) {
                if (payment.status == PaymentStatus.CONFIRMED) {
                    entries.add(LedgerEntry.of(unit.id, EntryType.PAYMENT, payment.fromId,
                            payment.toId, payment.amountCents, null, payment.id,
                            payment.paidOn, "Confirmed payment"));
                }
            }
        }
        return entries;
    }
}
