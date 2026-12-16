package com.team24.blockmate.engine;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BillValidator;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.engine.bill.Bill;
import com.team24.blockmate.engine.bill.BillFactory;
import com.team24.blockmate.engine.bill.SplitBreakdown;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.model.EntryType;
import com.team24.blockmate.model.PaymentStatus;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Coordinates repository writes with append-only ledger calculations.
 * Reading balances is O(E); a time-line change recomputes the unit's active daily bills:
 * O(B * (D(R+A) + E + R log R)).
 */
public final class SettlementService {
    private final BlockmateRepository repo;
    private final LedgerService ledger = new LedgerService();
    private final LocalDate today;

    public SettlementService(BlockmateRepository repo) {
        this(repo, LocalDate.now());
    }

    public SettlementService(BlockmateRepository repo, LocalDate today) {
        if (repo == null || today == null) throw new IllegalArgumentException("Repository and date required");
        this.repo = repo;
        this.today = today;
    }

    public long addBill(BillRecord record, List<BillParticipant> participants) {
        if (record == null) throw new IllegalArgumentException("Bill is required");
        List<BillParticipant> selected = participants == null ? Collections.emptyList() : participants;
        BillValidator.validate(record, selected);
        // Validate splitting before saving anything, so invalid bills never become orphan records.
        BillFactory.from(record, selected).computeShares(repo.getTimeline(record.unitId));
        long id = repo.addBill(record, selected);
        BillRecord saved = requireBill(id);
        repo.appendLedgerEntries(ledger.post(toBill(saved), repo.getTimeline(saved.unitId), today));
        return id;
    }

    public long recordPayment(long unitId, long fromId, long toId, long cents,
                              LocalDate paidOn, String memo) {
        if (cents <= 0 || fromId == toId || paidOn == null) {
            throw new IllegalArgumentException("Invalid transfer");
        }
        Person from = repo.getPerson(fromId);
        Person to = repo.getPerson(toId);
        if (from == null || to == null || from.unitId == null || to.unitId == null
                || from.unitId != unitId || to.unitId != unitId) {
            throw new IllegalArgumentException("Payment participants must share a unit");
        }
        return repo.addPayment(Payment.of(0, unitId, fromId, toId, cents, paidOn, memo, PaymentStatus.PENDING));
    }

    public void confirmPayment(long paymentId) {
        Payment payment = requirePayment(paymentId);
        if (payment.status == PaymentStatus.CONFIRMED) return;
        if (payment.status != PaymentStatus.PENDING) {
            throw new IllegalArgumentException("Only pending payments can be confirmed");
        }
        for (LedgerEntry e : repo.getLedgerForUnit(payment.unitId)) {
            if (e.paymentId != null && e.paymentId == paymentId && e.type == EntryType.PAYMENT) {
                throw new IllegalStateException("Payment was already posted");
            }
        }
        repo.appendLedgerEntries(Collections.singletonList(LedgerEntry.of(payment.unitId, EntryType.PAYMENT,
                payment.fromId, payment.toId, payment.amountCents, null, payment.id,
                payment.paidOn, "Confirmed payment")));
        repo.updatePaymentStatus(paymentId, PaymentStatus.CONFIRMED);
    }

    public void rejectPayment(long paymentId) {
        Payment payment = requirePayment(paymentId);
        if (payment.status != PaymentStatus.PENDING) {
            throw new IllegalArgumentException("Only pending payments can be rejected");
        }
        repo.updatePaymentStatus(paymentId, PaymentStatus.REJECTED);
    }

    public long addAbsence(Absence absence) {
        Person resident = repo.getPerson(absence.personId);
        if (resident == null || resident.unitId == null) throw new IllegalArgumentException("Unknown resident");
        long id = repo.addAbsence(absence);
        reconcileUnit(resident.unitId, "Absence added");
        return id;
    }

    public void updateAbsence(Absence absence) {
        Person resident = repo.getPerson(absence.personId);
        if (resident == null || resident.unitId == null) throw new IllegalArgumentException("Unknown resident");
        repo.updateAbsence(absence);
        reconcileUnit(resident.unitId, "Absence updated");
    }

    public void updatePerson(Person person) {
        Person previous = repo.getPerson(person.id);
        if (previous == null || previous.unitId == null || person.unitId == null
                || !previous.unitId.equals(person.unitId)) {
            throw new IllegalArgumentException("Resident's unit cannot change");
        }
        repo.updatePerson(person);
        reconcileUnit(person.unitId, "Residency updated");
    }

    public void reconcileUnit(long unitId, String reason) {
        for (BillRecord record : repo.getBillsForUnit(unitId)) {
            if (record.status != BillStatus.ACTIVE || record.kind == BillKind.SHARED) continue;
            List<LedgerEntry> entries = repo.getLedgerForBill(record.id);
            Set<Long> waived = new HashSet<>();
            for (BillParticipant participant : repo.getParticipants(record.id)) {
                if (participant.waived) waived.add(participant.personId);
            }
            repo.appendLedgerEntries(ledger.reconcile(toBill(record), repo.getTimeline(unitId),
                    entries, waived, today, reason));
        }
    }

    public void waive(long billId, long personId) {
        BillRecord record = requireActiveBill(billId);
        if (personId == record.payerId) throw new IllegalArgumentException("Payer cannot waive own share");
        if (repo.getPerson(personId) == null) throw new IllegalArgumentException("Unknown resident");
        for (BillParticipant participant : repo.getParticipants(billId)) {
            if (participant.personId == personId && participant.waived) return;
        }
        repo.appendLedgerEntries(ledger.waive(toBill(record), personId,
                repo.getLedgerForBill(billId), today));
        repo.setWaived(billId, personId, true);
    }

    public long correct(long billId, BillRecord replacement, List<BillParticipant> participants) {
        BillRecord old = requireActiveBill(billId);
        if (replacement == null || replacement.unitId != old.unitId) {
            throw new IllegalArgumentException("Replacement must belong to the same unit");
        }
        List<BillParticipant> people = participants == null ? Collections.emptyList() : participants;
        BillValidator.validate(replacement, people);
        BillFactory.from(replacement, people).computeShares(repo.getTimeline(old.unitId));
        repo.appendLedgerEntries(ledger.reverse(toBill(old), repo.getLedgerForBill(billId), today));
        repo.updateBillStatus(billId, BillStatus.REVERSED);
        return addBill(replacement, people);
    }

    public Map<Long, Long> balances(long unitId) {
        Map<Long, Long> net = ledger.netBalances(repo.getLedgerForUnit(unitId));
        for (Person resident : repo.getResidentsOfUnit(unitId)) net.putIfAbsent(resident.id, 0L);
        return net;
    }

    public Map<Long, Map<Long, Long>> pairwise(long unitId) {
        return ledger.pairwise(repo.getLedgerForUnit(unitId));
    }

    /** Only a confirmed payment changes the ledger. */
    public List<Transfer> simplified(long unitId) {
        return DebtSimplifier.simplify(balances(unitId));
    }

    public SplitBreakdown breakdown(long billId) {
        BillRecord bill = requireBill(billId);
        return SplitBreakdown.of(toBill(bill), repo.getTimeline(bill.unitId));
    }

    private Bill toBill(BillRecord record) {
        return BillFactory.from(record, repo.getParticipants(record.id));
    }

    private BillRecord requireBill(long billId) {
        BillRecord record = repo.getBill(billId);
        if (record == null) throw new IllegalArgumentException("Unknown bill: " + billId);
        return record;
    }

    private BillRecord requireActiveBill(long billId) {
        BillRecord bill = requireBill(billId);
        if (bill.status != BillStatus.ACTIVE) throw new IllegalArgumentException("Bill is reversed");
        return bill;
    }

    private Payment requirePayment(long paymentId) {
        Payment payment = repo.getPayment(paymentId);
        if (payment == null) throw new IllegalArgumentException("Unknown payment: " + paymentId);
        return payment;
    }
}
