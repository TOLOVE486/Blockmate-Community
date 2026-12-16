package com.team24.blockmate.engine;

import static org.junit.Assert.*;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.repo.FakeRepository;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.model.EntryType;
import com.team24.blockmate.model.PaymentStatus;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

public class SettlementServiceTest {
    private final LocalDate today = LocalDate.of(2026, 10, 18);

    private FakeRepository seeded() {
        return new FakeRepository(today, new EngineLedgerBootstrap());
    }

    @Test public void pendingConfirmationPostsOnceAndReducesDebt() {
        FakeRepository repo = seeded();
        SettlementService settlements = new SettlementService(repo, today);
        long id = settlements.recordPayment(DemoSeed.UNIT_508, DemoSeed.NOAH,
                DemoSeed.ALEX, 1000, today, "Test transfer");
        assertEquals(PaymentStatus.PENDING, repo.getPayment(id).status);
        long oldDebt = settlements.balances(DemoSeed.UNIT_508).get(DemoSeed.NOAH);
        settlements.confirmPayment(id);
        assertEquals(PaymentStatus.CONFIRMED, repo.getPayment(id).status);
        assertEquals(oldDebt + 1000,
                (long) settlements.balances(DemoSeed.UNIT_508).get(DemoSeed.NOAH));
        int count = repo.getLedgerForUnit(DemoSeed.UNIT_508).size();
        settlements.confirmPayment(id);
        assertEquals(count, repo.getLedgerForUnit(DemoSeed.UNIT_508).size());
    }

    @Test public void aNewAbsenceReconcilesOnceAndWaiverIsSticky() {
        FakeRepository repo = seeded();
        SettlementService settlements = new SettlementService(repo, today);
        long oldCount = repo.getLedgerForBill(2).size();
        // Additional non-overlapping absence within Mia's residency and the water bill.
        settlements.addAbsence(Absence.of(0, DemoSeed.MIA, today.minusDays(35), today.minusDays(33)));
        long newCount = repo.getLedgerForBill(2).size();
        assertTrue(newCount > oldCount);
        settlements.reconcileUnit(DemoSeed.UNIT_508, "Again");
        assertEquals(newCount, repo.getLedgerForBill(2).size());
        settlements.waive(2, DemoSeed.LUCA);
        int afterWaiver = repo.getLedgerForBill(2).size();
        settlements.reconcileUnit(DemoSeed.UNIT_508, "Again");
        assertEquals(afterWaiver, repo.getLedgerForBill(2).size());
        assertEquals(BillStatus.ACTIVE, repo.getBill(2).status);
    }

    @Test public void correctingWaivedBillReversesOldDebtButKeepsOtherPayments() {
        FakeRepository repo = seeded();
        SettlementService settlements = new SettlementService(repo, today);
        long oldBill = 2;
        settlements.waive(oldBill, DemoSeed.NOAH);
        BillRecord replacement = repo.getBill(oldBill);
        replacement.id = 0;
        replacement.amountCents = 11000;
        long newBill = settlements.correct(oldBill, replacement, Collections.emptyList());
        assertEquals(BillStatus.REVERSED, repo.getBill(oldBill).status);
        assertEquals(BillStatus.ACTIVE, repo.getBill(newBill).status);
        LedgerService ledger = new LedgerService();
        for (long id : new long[]{DemoSeed.MIA, DemoSeed.NOAH, DemoSeed.LUCA}) {
            assertEquals(0L, ledger.posted(oldBill, id, DemoSeed.ALEX,
                    repo.getLedgerForBill(oldBill)));
        }
    }

    @Test public void rejectingPaymentDoesNotCreateLedgerEntry() {
        FakeRepository repo = seeded();
        SettlementService settlements = new SettlementService(repo, today);
        long id = settlements.recordPayment(DemoSeed.UNIT_508, DemoSeed.MIA,
                DemoSeed.ALEX, 200, today, "Reject me");
        int entries = repo.getLedgerForUnit(DemoSeed.UNIT_508).size();
        settlements.rejectPayment(id);
        assertEquals(PaymentStatus.REJECTED, repo.getPayment(id).status);
        assertEquals(entries, repo.getLedgerForUnit(DemoSeed.UNIT_508).size());
    }

    @Test public void demoLockBalancesAfterLateGasAndConfirmLucaPayment() {
        FakeRepository repo = seeded();
        SettlementService settlements = new SettlementService(repo, today);
        settlements.addBill(DemoSeed.lateGasBill(today), Collections.emptyList());
        settlements.confirmPayment(3L);
        Map<Long, Long> net = settlements.balances(DemoSeed.UNIT_508);
        assertEquals(10710L, (long) net.get(DemoSeed.ALEX));
        assertEquals(3714L, (long) net.get(DemoSeed.MIA));
        assertEquals(-14424L, (long) net.get(DemoSeed.NOAH));
        assertEquals(0L, (long) net.get(DemoSeed.LUCA));
        // DemoSettlementTest checks the resulting two transfers.
    }
    @Test public void addBillPostsChargesAndPreservesTheFullAmount() {
        FakeRepository repo = seeded();
        SettlementService settlements = new SettlementService(repo, today);
        BillRecord bill = BillRecord.of(0, DemoSeed.UNIT_508, BillKind.USAGE,
                BillCategory.ELECTRICITY, today.minusDays(10), today.minusDays(10),
                1230, DemoSeed.ALEX, today, "Test electricity");
        int before = repo.getBillsForUnit(DemoSeed.UNIT_508).size();
        long id = settlements.addBill(bill, Collections.emptyList());
        assertEquals(before + 1, repo.getBillsForUnit(DemoSeed.UNIT_508).size());
        assertEquals(1230L, repo.getBill(id).amountCents);
        assertEquals(2, repo.getLedgerForBill(id).size());
        assertEquals(820L, repo.getLedgerForBill(id).stream()
                .mapToLong(e -> e.amountCents).sum());
        assertEquals(1230L, settlements.breakdown(id).getShares().values().stream()
                .mapToLong(Long::longValue).sum());
    }

    @Test public void invalidBillDoesNotSaveAnyRecords() {
        FakeRepository repo = seeded();
        SettlementService settlements = new SettlementService(repo, today);
        BillRecord bad = BillRecord.of(0, DemoSeed.UNIT_508, BillKind.USAGE,
                BillCategory.GAS, today, today, 0, DemoSeed.ALEX, today, "Invalid");
        int beforeBills = repo.getBillsForUnit(DemoSeed.UNIT_508).size();
        int beforeEntries = repo.getLedgerForUnit(DemoSeed.UNIT_508).size();
        try {
            settlements.addBill(bad, Collections.emptyList());
            throw new AssertionError("Zero dollar bill must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals(beforeBills, repo.getBillsForUnit(DemoSeed.UNIT_508).size());
            assertEquals(beforeEntries, repo.getLedgerForUnit(DemoSeed.UNIT_508).size());
        }
    }

    @Test public void rejectsPaymentAcrossDifferentUnits() {
        FakeRepository repo = seeded();
        SettlementService settlements = new SettlementService(repo, today);
        try {
            settlements.recordPayment(DemoSeed.UNIT_508, DemoSeed.ALEX,
                    DemoSeed.CHEN, 100, today, "Invalid cross-unit transfer");
            throw new AssertionError("Cross-unit payments must be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals(3, repo.getPaymentsForUnit(DemoSeed.UNIT_508).size());
        }
    }

}
