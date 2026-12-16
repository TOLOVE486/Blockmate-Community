package com.team24.blockmate.ui.settle;

import static org.junit.Assert.*;

import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.model.PaymentStatus;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SettleRowsTest {
    @Test
    public void pairwiseFlattensDebtorCreditorAndSortsById() {
        Map<Long, Map<Long, Long>> debt = new HashMap<>();
        debt.put(4L, Collections.singletonMap(2L, 2936L));
        debt.put(3L, Collections.singletonMap(1L, 10710L));
        List<SettleRows.Debt> result = SettleRows.pairwise(debt);
        assertEquals(2, result.size());
        assertEquals(3L, result.get(0).fromId);
        assertEquals(1L, result.get(0).toId);
        assertEquals(10710L, result.get(0).cents);
        assertEquals(4L, result.get(1).fromId);
        assertEquals(2L, result.get(1).toId);
    }

    @Test
    public void pairwiseSkipsZeroAndRejectsNegative() {
        assertTrue(SettleRows.pairwise(Collections.singletonMap(1L,
                Collections.singletonMap(2L, 0L))).isEmpty());
        try {
            SettleRows.pairwise(Collections.singletonMap(1L,
                    Collections.singletonMap(2L, -5L)));
            fail("Negative debts must be rejected");
        } catch (IllegalArgumentException expected) { }
    }

    @Test
    public void awaitingConfirmationIsReceiverScopedAndPendingOnly() {
        Payment correct = pay(3, 4, 2, 2936, PaymentStatus.PENDING);
        Payment otherReceiver = pay(4, 4, 1, 500, PaymentStatus.PENDING);
        Payment confirmed = pay(5, 3, 2, 150, PaymentStatus.CONFIRMED);
        List<Payment> result = SettleRows.awaitingConfirmation(
                Arrays.asList(otherReceiver, confirmed, correct), 2);
        assertEquals(1, result.size());
        assertEquals(3L, result.get(0).id);
    }

    @Test
    public void awaitingConfirmationOrdersByDateDescending() {
        Payment old = pay(2, 4, 2, 300, PaymentStatus.PENDING);
        Payment recent = pay(1, 3, 2, 400, PaymentStatus.PENDING);
        recent.paidOn = LocalDate.of(2026, 10, 20);
        old.paidOn = LocalDate.of(2026, 10, 18);
        List<Payment> results = SettleRows.awaitingConfirmation(Arrays.asList(old, recent), 2);
        assertEquals(1L, results.get(0).id);
    }

    @Test
    public void duplicatePendingIsDetectedBeforeCreatingAnotherPayment() {
        Payment pending = pay(3, 4, 2, 2936, PaymentStatus.PENDING);
        List<Payment> items = Collections.singletonList(pending);
        assertTrue(SettleRows.hasPending(items, 4, 2, 2936));
        assertFalse(SettleRows.hasPending(items, 4, 2, 2935));
        pending.status = PaymentStatus.CONFIRMED;
        assertFalse(SettleRows.hasPending(items, 4, 2, 2936));
    }

    private static Payment pay(long id, long fromId, long toId, long cents, PaymentStatus status) {
        return Payment.of(id, 508, fromId, toId, cents, LocalDate.of(2026, 10, 18), "test", status);
    }
}
