package com.team24.blockmate.engine;

import java.time.LocalDate;

/** Immutable O(1) snapshot of a lease's calculated status; amounts are long cents. */
public final class RentStatus {
    public enum State { IN_ARREARS, DUE_TODAY, DUE_SOON, UP_TO_DATE, PAID_OFF }
    public final State state;
    public final long totalPeriods, dueCents, confirmedCents, pendingCents, arrearsCents, creditCents, daysOverdue;
    public final LocalDate paidUpTo, nextDue;

    RentStatus(State state, long totalPeriods, long dueCents, long confirmedCents, long pendingCents,
               long arrearsCents, long creditCents, long daysOverdue, LocalDate paidUpTo, LocalDate nextDue) {
        this.state = state;
        this.totalPeriods = totalPeriods;
        this.dueCents = dueCents;
        this.confirmedCents = confirmedCents;
        this.pendingCents = pendingCents;
        this.arrearsCents = arrearsCents;
        this.creditCents = creditCents;
        this.daysOverdue = daysOverdue;
        this.paidUpTo = paidUpTo;
        this.nextDue = nextDue;
    }
}
