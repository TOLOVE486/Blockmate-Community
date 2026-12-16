package com.team24.blockmate.engine;

import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;
import com.team24.blockmate.model.PaymentStatus;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Anchor-based calendar periods avoid month-end drift. Counts periods arithmetically,
 * then scans p payments: O(p) time and O(1) extra space. No Android dependencies.
 */
public final class RentCalculator {
    private RentCalculator() { }

    public static LocalDate periodStart(RentAgreement a, long index) {
        switch (a.frequency) {
            case WEEKLY: return a.startDate.plusWeeks(index);
            case FORTNIGHTLY: return a.startDate.plusWeeks(Math.multiplyExact(2, index));
            case MONTHLY: return a.startDate.plusMonths(index);
            default: throw new IllegalArgumentException("Unknown rent frequency");
        }
    }

    private static long countPeriods(RentAgreement a, LocalDate through) {
        if (through.isBefore(a.startDate)) return 0;
        long index;
        switch (a.frequency) {
            case WEEKLY: index = ChronoUnit.DAYS.between(a.startDate, through) / 7; break;
            case FORTNIGHTLY: index = ChronoUnit.DAYS.between(a.startDate, through) / 14; break;
            default:
                index = ChronoUnit.MONTHS.between(a.startDate.withDayOfMonth(1), through.withDayOfMonth(1));
                if (periodStart(a, index).isAfter(through)) index--;
        }
        return index + 1;
    }

    public static RentStatus statusOn(RentAgreement a, List<RentPayment> payments, LocalDate today) {
        if (a == null || a.startDate == null || a.endDate == null || a.frequency == null
                || a.amountCents <= 0 || a.endDate.isBefore(a.startDate) || payments == null || today == null)
            throw new IllegalArgumentException("Valid lease, payments and date required");
        long total = countPeriods(a, a.endDate);
        long started = countPeriods(a, today.isAfter(a.endDate) ? a.endDate : today);
        long confirmed = 0, pending = 0;
        for (RentPayment p : payments) {
            if (p.agreementId != a.id) continue;
            if (p.amountCents <= 0) throw new IllegalArgumentException("Rent payment must be positive");
            if (p.status == PaymentStatus.CONFIRMED) confirmed = Math.addExact(confirmed, p.amountCents);
            if (p.status == PaymentStatus.PENDING) pending = Math.addExact(pending, p.amountCents);
        }
        long paidPeriods = confirmed / a.amountCents;
        long due = Math.multiplyExact(started, a.amountCents);
        long arrears = Math.max(0, due - confirmed);
        long credit = Math.max(0, confirmed - Math.multiplyExact(total, a.amountCents));
        LocalDate next = paidPeriods >= total ? null : periodStart(a, paidPeriods);
        LocalDate paidUpTo = next == null ? a.endDate : next.minusDays(1);
        long overdue = arrears > 0 ? Math.max(0, ChronoUnit.DAYS.between(next, today)) : 0;
        RentStatus.State state;
        if (next == null) state = RentStatus.State.PAID_OFF;
        else if (next.equals(today)) state = RentStatus.State.DUE_TODAY;
        else if (arrears > 0) state = RentStatus.State.IN_ARREARS;
        else if (ChronoUnit.DAYS.between(today, next) <= 3) state = RentStatus.State.DUE_SOON;
        else state = RentStatus.State.UP_TO_DATE;
        return new RentStatus(state, total, due, confirmed, pending, arrears, credit, overdue, paidUpTo, next);
    }
}
