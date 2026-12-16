package com.team24.blockmate.engine;

import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.engine.bill.Bill;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.model.EntryType;
import com.team24.blockmate.model.UnitTimeline;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Append-only bill posting and reconciliation. Each operation scans the relevant entries and
 * residents in O(E + R log R), except computing daily bill shares, O(D(R+A) + R log R).
 * Positive amounts represent a directed debt; offsets have the opposite balance effect.
 */
public final class LedgerService {

    public List<LedgerEntry> post(Bill bill, UnitTimeline timeline, LocalDate today) {
        BillRecord record = bill.getRecord();
        if (record.status != BillStatus.ACTIVE) {
            throw new IllegalArgumentException("Cannot post a reversed bill");
        }
        List<LedgerEntry> lines = new ArrayList<>();
        for (Map.Entry<Long, Long> share : bill.computeShares(timeline).entrySet()) {
            if (share.getKey() != record.payerId && share.getValue() > 0) {
                lines.add(line(record, EntryType.CHARGE, share.getKey(), record.payerId,
                        share.getValue(), today, "Bill charge"));
            }
        }
        return lines;
    }

    /** Net charge for this person's share of this bill, excluding payments between roommates. */
    public long posted(long billId, long personId, long payerId, List<LedgerEntry> entries) {
        long balance = 0;
        for (LedgerEntry e : entries) {
            if (e.billId == null || e.billId != billId || e.type == EntryType.PAYMENT) {
                continue;
            }
            if (e.fromId == personId && e.toId == payerId) {
                balance = Math.addExact(balance, signedDebt(e));
            } else if (e.fromId == payerId && e.toId == personId) {
                balance = Math.subtractExact(balance, signedDebt(e));
            }
        }
        return balance;
    }

    public List<LedgerEntry> reconcile(Bill bill, UnitTimeline timeline,
                                       List<LedgerEntry> postedEntries, Set<Long> waivedIds,
                                       LocalDate today, String reason) {
        BillRecord r = bill.getRecord();
        if (r.status != BillStatus.ACTIVE || (r.kind != BillKind.TENANCY && r.kind != BillKind.USAGE)) {
            return Collections.emptyList();
        }
        Map<Long, Long> target = bill.computeShares(timeline);
        Set<Long> all = new TreeSet<>(target.keySet());
        for (LedgerEntry e : postedEntries) {
            if (e.billId != null && e.billId == r.id && e.type != EntryType.PAYMENT) {
                if (e.fromId == r.payerId) all.add(e.toId);
                if (e.toId == r.payerId) all.add(e.fromId);
            }
        }
        List<LedgerEntry> additions = new ArrayList<>();
        for (long personId : all) {
            if (personId == r.payerId) continue;
            long required = waivedIds != null && waivedIds.contains(personId)
                    ? 0 : target.getOrDefault(personId, 0L);
            long current = posted(r.id, personId, r.payerId, postedEntries);
            long difference = Math.subtractExact(required, current);
            if (difference > 0) {
                additions.add(line(r, EntryType.ADJUSTMENT, personId, r.payerId,
                        difference, today, reason));
            } else if (difference < 0) {
                additions.add(line(r, EntryType.ADJUSTMENT, r.payerId, personId,
                        Math.negateExact(difference), today, reason));
            }
        }
        return additions;
    }

    public List<LedgerEntry> waive(Bill bill, long personId, List<LedgerEntry> entries, LocalDate today) {
        BillRecord r = bill.getRecord();
        if (r.status != BillStatus.ACTIVE || personId == r.payerId) {
            throw new IllegalArgumentException("Cannot waive this person's share");
        }
        long current = posted(r.id, personId, r.payerId, entries);
        if (current <= 0) return Collections.emptyList();
        return Collections.singletonList(line(r, EntryType.WAIVER, personId, r.payerId,
                current, today, "Share waived"));
    }

    public List<LedgerEntry> reverse(Bill bill, List<LedgerEntry> entries, LocalDate today) {
        BillRecord r = bill.getRecord();
        if (r.status != BillStatus.ACTIVE) {
            throw new IllegalArgumentException("Bill is already reversed");
        }
        Set<Long> people = new TreeSet<>();
        for (LedgerEntry e : entries) {
            if (e.billId == null || e.billId != r.id || e.type == EntryType.PAYMENT) continue;
            if (e.fromId != r.payerId && e.toId == r.payerId) people.add(e.fromId);
            if (e.toId != r.payerId && e.fromId == r.payerId) people.add(e.toId);
        }
        List<LedgerEntry> result = new ArrayList<>();
        for (long personId : people) {
            long amount = posted(r.id, personId, r.payerId, entries);
            if (amount > 0) {
                result.add(line(r, EntryType.REVERSAL, personId, r.payerId,
                        amount, today, "Bill corrected"));
            } else if (amount < 0) {
                result.add(line(r, EntryType.ADJUSTMENT, personId, r.payerId,
                        Math.negateExact(amount), today, "Bill corrected"));
            }
        }
        return result;
    }

    /** Positive = money owed to the person; negative = money the person owes. */
    public Map<Long, Long> netBalances(List<LedgerEntry> entries) {
        Map<Long, Long> net = new TreeMap<>();
        for (LedgerEntry e : entries) {
            validate(e);
            long charge = signedDebt(e);
            net.put(e.fromId, Math.subtractExact(net.getOrDefault(e.fromId, 0L), charge));
            net.put(e.toId, Math.addExact(net.getOrDefault(e.toId, 0L), charge));
        }
        long sum = 0;
        for (long amount : net.values()) sum = Math.addExact(sum, amount);
        if (sum != 0) throw new IllegalStateException("Ledger is not balanced");
        return net;
    }

    /** Outer key = debtor, inner key = creditor; amounts are positive net cents. */
    public Map<Long, Map<Long, Long>> pairwise(List<LedgerEntry> entries) {
        Map<Long, Map<Long, Long>> directed = new TreeMap<>();
        for (LedgerEntry e : entries) {
            validate(e);
            long signed = signedDebt(e);
            Map<Long, Long> creditors = directed.computeIfAbsent(e.fromId, id -> new TreeMap<>());
            creditors.put(e.toId, Math.addExact(creditors.getOrDefault(e.toId, 0L), signed));
        }
        Map<Long, Map<Long, Long>> pairs = new TreeMap<>();
        Set<Long> people = new TreeSet<>();
        for (LedgerEntry e : entries) { people.add(e.fromId); people.add(e.toId); }
        for (long a : people) {
            for (long b : people) {
                if (a >= b) continue;
                long ab = directed.getOrDefault(a, Collections.emptyMap()).getOrDefault(b, 0L);
                long ba = directed.getOrDefault(b, Collections.emptyMap()).getOrDefault(a, 0L);
                long debt = Math.subtractExact(ab, ba);
                if (debt > 0) pairs.computeIfAbsent(a, id -> new TreeMap<>()).put(b, debt);
                if (debt < 0) pairs.computeIfAbsent(b, id -> new TreeMap<>()).put(a, Math.negateExact(debt));
            }
        }
        return pairs;
    }

    private static long signedDebt(LedgerEntry e) {
        return e.type.offsetsDebt() ? Math.negateExact(e.amountCents) : e.amountCents;
    }

    private static void validate(LedgerEntry e) {
        if (e == null || e.type == null || e.amountCents <= 0 || e.fromId == e.toId) {
            throw new IllegalArgumentException("Invalid ledger entry");
        }
    }

    private static LedgerEntry line(BillRecord r, EntryType type, long from, long to,
                                    long amount, LocalDate today, String note) {
        if (amount <= 0 || from == to) throw new IllegalArgumentException("Invalid bill debt");
        return LedgerEntry.of(r.unitId, type, from, to, amount, r.id, null, today, note);
    }
}
