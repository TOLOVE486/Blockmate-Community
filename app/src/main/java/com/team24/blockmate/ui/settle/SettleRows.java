package com.team24.blockmate.ui.settle;

import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.model.PaymentStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java settlement presentation mapping that flattens directed debts in O(P log P)
 * where P is the number of nonzero debtor/creditor pairs.
 */
public final class SettleRows {
    private SettleRows() { }

    public static final class Debt {
        public final long fromId;
        public final long toId;
        public final long cents;

        public Debt(long fromId, long toId, long cents) {
            if (fromId == toId || cents <= 0) throw new IllegalArgumentException("Invalid debt");
            this.fromId = fromId;
            this.toId = toId;
            this.cents = cents;
        }
    }

    /** pairwise: outer key = debtor, inner key = creditor, cents = positive debt. */
    public static List<Debt> pairwise(Map<Long, Map<Long, Long>> pairwise) {
        if (pairwise == null) throw new IllegalArgumentException("Pairwise debts required");
        List<Debt> out = new ArrayList<>();
        for (Map.Entry<Long, Map<Long, Long>> debtor : pairwise.entrySet()) {
            if (debtor.getValue() == null) throw new IllegalArgumentException("Null debt group");
            for (Map.Entry<Long, Long> creditor : debtor.getValue().entrySet()) {
                if (debtor.getKey() == null || creditor.getKey() == null || creditor.getValue() == null) {
                    throw new IllegalArgumentException("Null debt detail");
                }
                if (creditor.getValue() > 0) out.add(new Debt(debtor.getKey(), creditor.getKey(), creditor.getValue()));
                else if (creditor.getValue() < 0) throw new IllegalArgumentException("Negative pairwise debt");
            }
        }
        out.sort(Comparator.comparingLong((Debt r) -> r.fromId).thenComparingLong(r -> r.toId));
        return out;
    }

    /** Only the receiver can accept or reject a pending payment. Newest first, tie by id. */
    public static List<Payment> awaitingConfirmation(List<Payment> payments, long receiverId) {
        if (payments == null) return Collections.emptyList();
        List<Payment> out = new ArrayList<>();
        for (Payment p : payments) {
            if (p != null && p.toId == receiverId && p.status == PaymentStatus.PENDING) out.add(p);
        }
        out.sort(Comparator.comparing((Payment p) -> p.paidOn, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparingLong(p -> p.id));
        return out;
    }

    /** Prevent a second identical pending payment from a repeated button tap. */
    public static boolean hasPending(List<Payment> payments, long from, long to, long cents) {
        if (payments == null) return false;
        for (Payment p : payments) {
            if (p != null && p.status == PaymentStatus.PENDING && p.fromId == from
                    && p.toId == to && p.amountCents == cents) return true;
        }
        return false;
    }
}
