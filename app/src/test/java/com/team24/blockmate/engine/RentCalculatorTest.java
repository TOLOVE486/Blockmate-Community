package com.team24.blockmate.engine;

import com.team24.blockmate.data.entity.*;
import com.team24.blockmate.model.*;
import org.junit.Test;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;

public class RentCalculatorTest {
    private RentAgreement lease(RentFrequency frequency, String start, String end) {
        return RentAgreement.of(1, 1, 8, 35000, frequency, LocalDate.parse(start), LocalDate.parse(end));
    }
    private List<RentPayment> paid(long cents, PaymentStatus state) {
        return Collections.singletonList(RentPayment.of(1, 1, cents, LocalDate.of(2026,10,5), "", state));
    }
    @Test public void weeklyExamples() {
        RentAgreement a = lease(RentFrequency.WEEKLY, "2026-10-05", "2026-12-27");
        RentStatus s = RentCalculator.statusOn(a, paid(35000, PaymentStatus.CONFIRMED), LocalDate.of(2026,10,17));
        assertEquals(LocalDate.of(2026,10,11), s.paidUpTo);
        assertEquals(35000, s.arrearsCents);
        assertEquals(5, s.daysOverdue);
        assertEquals(RentStatus.State.IN_ARREARS, s.state);
        s = RentCalculator.statusOn(a, paid(70000, PaymentStatus.CONFIRMED), LocalDate.of(2026,10,17));
        assertEquals(LocalDate.of(2026,10,18), s.paidUpTo);
        assertEquals(LocalDate.of(2026,10,19), s.nextDue);
        assertEquals(RentStatus.State.DUE_SOON, s.state);
        s = RentCalculator.statusOn(a, paid(105000, PaymentStatus.CONFIRMED), LocalDate.of(2026,10,17));
        assertEquals(LocalDate.of(2026,10,25), s.paidUpTo);
        assertEquals(LocalDate.of(2026,10,26), s.nextDue);
    }
    @Test public void monthlyPeriodsNeverDrift() {
        RentAgreement a = lease(RentFrequency.MONTHLY, "2027-01-31", "2027-05-30");
        assertEquals(LocalDate.of(2027,2,28), RentCalculator.periodStart(a,1));
        assertEquals(LocalDate.of(2027,3,31), RentCalculator.periodStart(a,2));
        RentStatus s = RentCalculator.statusOn(a, paid(70000, PaymentStatus.CONFIRMED), LocalDate.of(2027,3,30));
        assertEquals(LocalDate.of(2027,3,30), s.paidUpTo);
        assertEquals(4, s.totalPeriods);
    }
    @Test public void fortnightlyPendingRejectedAndUnrelatedPayments() {
        RentAgreement a = lease(RentFrequency.FORTNIGHTLY, "2026-10-05", "2026-11-01");
        List<RentPayment> payments = new ArrayList<>(paid(35000, PaymentStatus.CONFIRMED));
        payments.add(RentPayment.of(2,1,20000,LocalDate.of(2026,10,17),"",PaymentStatus.PENDING));
        payments.add(RentPayment.of(3,1,90000,LocalDate.of(2026,10,17),"",PaymentStatus.REJECTED));
        payments.add(RentPayment.of(4,2,90000,LocalDate.of(2026,10,17),"",PaymentStatus.CONFIRMED));
        RentStatus s = RentCalculator.statusOn(a, payments, LocalDate.of(2026,10,19));
        assertEquals(LocalDate.of(2026,10,18), s.paidUpTo);
        assertEquals(20000, s.pendingCents);
        assertEquals(35000, s.arrearsCents);
        assertEquals(RentStatus.State.DUE_TODAY, s.state);
    }
    @Test public void paidOffCreditAndBeforeStart() {
        RentAgreement a = lease(RentFrequency.WEEKLY, "2026-10-05", "2026-10-18");
        RentStatus s = RentCalculator.statusOn(a, paid(80000, PaymentStatus.CONFIRMED), LocalDate.of(2026,10,17));
        assertEquals(RentStatus.State.PAID_OFF, s.state);
        assertNull(s.nextDue);
        assertEquals(a.endDate,s.paidUpTo);
        assertEquals(10000,s.creditCents);
        s = RentCalculator.statusOn(a, Collections.emptyList(), LocalDate.of(2026,9,1));
        assertEquals(0,s.dueCents);
        assertEquals(RentStatus.State.UP_TO_DATE,s.state);
    }
}
