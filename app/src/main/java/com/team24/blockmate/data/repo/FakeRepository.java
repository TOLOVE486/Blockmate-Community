package com.team24.blockmate.data.repo;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.Building;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;
import com.team24.blockmate.data.entity.Unit;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.data.seed.SeedData;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.model.PaymentStatus;
import com.team24.blockmate.model.Role;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * In-memory repository: pages can be built and tested before Room is wired in, and unit tests run
 * without an emulator. Mirrors the ordering of every DAO query and returns copies like Room does.
 */
public final class FakeRepository implements BlockmateRepository {

    private final LedgerBootstrap ledgerBootstrap;

    private Building building;
    private final Map<Long, Unit> units = new TreeMap<>();
    private final Map<Long, Person> people = new TreeMap<>();
    private final Map<Long, Absence> absences = new TreeMap<>();
    private final Map<Long, BillRecord> bills = new TreeMap<>();
    private final List<BillParticipant> participants = new ArrayList<>();
    private final Map<Long, LedgerEntry> ledger = new TreeMap<>();
    private final Map<Long, Payment> payments = new TreeMap<>();
    private final Map<Long, RentAgreement> rentAgreements = new TreeMap<>();
    private final Map<Long, RentPayment> rentPayments = new TreeMap<>();
    private final Map<Long, Notice> notices = new TreeMap<>();
    private final Set<String> noticeReads = new HashSet<>();
    private final Map<Long, Listing> listings = new TreeMap<>();

    public FakeRepository(LocalDate today, LedgerBootstrap ledgerBootstrap) {
        this.ledgerBootstrap = ledgerBootstrap;
        resetDemoData(today);
    }

    // ---- Building ----

    @Override
    public Building getBuilding() {
        return building == null ? null : building.copy();
    }

    @Override
    public List<Unit> getUnits() {
        List<Unit> out = new ArrayList<>();
        for (Unit u : units.values()) {
            out.add(u.copy());
        }
        out.sort(Comparator.comparingInt((Unit u) -> u.level).thenComparing(u -> u.number));
        return out;
    }

    @Override
    public Unit getUnit(long unitId) {
        Unit u = units.get(unitId);
        return u == null ? null : u.copy();
    }

    // ---- People ----

    @Override
    public List<Person> getAllPeople() {
        List<Person> out = new ArrayList<>();
        for (Person p : people.values()) {
            out.add(p.copy());
        }
        return out;
    }

    @Override
    public Person getPerson(long personId) {
        Person p = people.get(personId);
        return p == null ? null : p.copy();
    }

    @Override
    public List<Person> getResidentsOfUnit(long unitId) {
        List<Person> out = new ArrayList<>();
        for (Person p : people.values()) {
            if (p.role == Role.RESIDENT && p.unitId != null && p.unitId == unitId) {
                out.add(p.copy());
            }
        }
        return out;
    }

    @Override
    public Person getLandlord() {
        for (Person p : people.values()) {
            if (p.role == Role.LANDLORD) {
                return p.copy();
            }
        }
        return null;
    }

    @Override
    public void updatePerson(Person person) {
        requireExists(people, person.id, "person");
        people.put(person.id, person.copy());
        for (Absence a : getAbsencesForPerson(person.id)) {
            Absence clipped = AbsenceValidator.clipToResidency(person, a);
            if (clipped == null) {
                absences.remove(a.id);
            } else {
                absences.put(a.id, clipped);
            }
        }
    }

    // ---- Absences ----

    @Override
    public List<Absence> getAbsencesForUnit(long unitId) {
        List<Absence> out = new ArrayList<>();
        for (Absence a : absences.values()) {
            Person p = people.get(a.personId);
            if (p != null && p.unitId != null && p.unitId == unitId) {
                out.add(a.copy());
            }
        }
        out.sort(Comparator.comparing((Absence a) -> a.fromDate).thenComparingLong(a -> a.id));
        return out;
    }

    @Override
    public List<Absence> getAbsencesForPerson(long personId) {
        List<Absence> out = new ArrayList<>();
        for (Absence a : absences.values()) {
            if (a.personId == personId) {
                out.add(a.copy());
            }
        }
        out.sort(Comparator.comparing((Absence a) -> a.fromDate).thenComparingLong(a -> a.id));
        return out;
    }

    @Override
    public long addAbsence(Absence absence) {
        AbsenceValidator.validate(people.get(absence.personId), absence, getAbsencesForPerson(absence.personId));
        Absence stored = absence.copy();
        stored.id = nextId(absences);
        absences.put(stored.id, stored);
        return stored.id;
    }

    @Override
    public void updateAbsence(Absence absence) {
        requireExists(absences, absence.id, "absence");
        AbsenceValidator.validate(people.get(absence.personId), absence, getAbsencesForPerson(absence.personId));
        absences.put(absence.id, absence.copy());
    }

    @Override
    public void deleteAbsence(Absence absence) {
        absences.remove(absence.id);
    }

    // ---- Bills ----

    @Override
    public List<BillRecord> getBillsForUnit(long unitId) {
        List<BillRecord> out = new ArrayList<>();
        for (BillRecord b : bills.values()) {
            if (b.unitId == unitId) {
                out.add(b.copy());
            }
        }
        out.sort(Comparator.comparing((BillRecord b) -> b.periodStart).thenComparingLong(b -> b.id).reversed());
        return out;
    }

    @Override
    public BillRecord getBill(long billId) {
        BillRecord b = bills.get(billId);
        return b == null ? null : b.copy();
    }

    @Override
    public long addBill(BillRecord bill, List<BillParticipant> billParticipants) {
        BillValidator.validate(bill, billParticipants);
        BillRecord stored = bill.copy();
        stored.id = nextId(bills);
        bills.put(stored.id, stored);
        for (BillParticipant p : billParticipants) {
            BillParticipant row = p.copy();
            row.billId = stored.id;
            participants.add(row);
        }
        return stored.id;
    }

    @Override
    public List<BillParticipant> getParticipants(long billId) {
        List<BillParticipant> out = new ArrayList<>();
        for (BillParticipant p : participants) {
            if (p.billId == billId) {
                out.add(p.copy());
            }
        }
        out.sort(Comparator.comparingLong(p -> p.personId));
        return out;
    }

    @Override
    public void setWaived(long billId, long personId, boolean waived) {
        requireExists(bills, billId, "bill");
        for (BillParticipant p : participants) {
            if (p.billId == billId && p.personId == personId) {
                p.waived = waived;
                return;
            }
        }
        BillParticipant row = BillParticipant.of(billId, personId);
        row.waived = waived;
        participants.add(row);
    }

    @Override
    public void updateBillStatus(long billId, BillStatus status) {
        requireExists(bills, billId, "bill");
        bills.get(billId).status = status;
    }

    // ---- Ledger ----

    @Override
    public List<LedgerEntry> getLedgerForUnit(long unitId) {
        List<LedgerEntry> out = new ArrayList<>();
        for (LedgerEntry e : ledger.values()) {
            if (e.unitId == unitId) {
                out.add(e.copy());
            }
        }
        return out;
    }

    @Override
    public List<LedgerEntry> getLedgerForBill(long billId) {
        List<LedgerEntry> out = new ArrayList<>();
        for (LedgerEntry e : ledger.values()) {
            if (e.billId != null && e.billId == billId) {
                out.add(e.copy());
            }
        }
        return out;
    }

    @Override
    public void appendLedgerEntries(List<LedgerEntry> entries) {
        for (LedgerEntry e : entries) {
            if (e.amountCents <= 0) {
                throw new IllegalArgumentException("Ledger amounts must be positive; flip from/to instead.");
            }
            LedgerEntry stored = e.copy();
            stored.id = nextId(ledger);
            ledger.put(stored.id, stored);
        }
    }

    // ---- Payments ----

    @Override
    public List<Payment> getPaymentsForUnit(long unitId) {
        List<Payment> out = new ArrayList<>();
        for (Payment p : payments.values()) {
            if (p.unitId == unitId) {
                out.add(p.copy());
            }
        }
        out.sort(Comparator.comparing((Payment p) -> p.paidOn).thenComparingLong(p -> p.id).reversed());
        return out;
    }

    @Override
    public Payment getPayment(long paymentId) {
        Payment p = payments.get(paymentId);
        return p == null ? null : p.copy();
    }

    @Override
    public long addPayment(Payment payment) {
        Payment stored = payment.copy();
        stored.id = nextId(payments);
        payments.put(stored.id, stored);
        return stored.id;
    }

    @Override
    public void updatePaymentStatus(long paymentId, PaymentStatus status) {
        requireExists(payments, paymentId, "payment");
        payments.get(paymentId).status = status;
    }

    // ---- Rent ----

    @Override
    public RentAgreement getRentAgreementForTenant(long tenantId) {
        RentAgreement latest = null;
        for (RentAgreement a : rentAgreements.values()) {
            if (a.tenantId == tenantId && (latest == null || !a.startDate.isBefore(latest.startDate))) {
                latest = a;
            }
        }
        return latest == null ? null : latest.copy();
    }

    @Override
    public List<RentAgreement> getAllRentAgreements() {
        List<RentAgreement> out = new ArrayList<>();
        for (RentAgreement a : rentAgreements.values()) {
            out.add(a.copy());
        }
        out.sort(Comparator.comparingLong((RentAgreement a) -> a.tenantId).thenComparing(a -> a.startDate));
        return out;
    }

    @Override
    public void updateRentAgreement(RentAgreement agreement) {
        requireExists(rentAgreements, agreement.id, "rent agreement");
        rentAgreements.put(agreement.id, agreement.copy());
    }

    @Override
    public List<RentPayment> getRentPayments(long agreementId) {
        List<RentPayment> out = new ArrayList<>();
        for (RentPayment p : rentPayments.values()) {
            if (p.agreementId == agreementId) {
                out.add(p.copy());
            }
        }
        out.sort(Comparator.comparing((RentPayment p) -> p.paidOn).thenComparingLong(p -> p.id));
        return out;
    }

    @Override
    public long addRentPayment(RentPayment payment) {
        RentPayment stored = payment.copy();
        stored.id = nextId(rentPayments);
        rentPayments.put(stored.id, stored);
        return stored.id;
    }

    @Override
    public void updateRentPaymentStatus(long rentPaymentId, PaymentStatus status) {
        requireExists(rentPayments, rentPaymentId, "rent payment");
        rentPayments.get(rentPaymentId).status = status;
    }

    // ---- Notices ----

    @Override
    public List<Notice> getNotices() {
        List<Notice> out = new ArrayList<>();
        for (Notice n : notices.values()) {
            out.add(n.copy());
        }
        out.sort(Comparator.comparing((Notice n) -> n.date).thenComparingLong(n -> n.id));
        return out;
    }

    @Override
    public long addNotice(Notice notice) {
        Notice stored = notice.copy();
        stored.id = nextId(notices);
        notices.put(stored.id, stored);
        return stored.id;
    }

    @Override
    public boolean isNoticeRead(long noticeId, long personId) {
        return noticeReads.contains(readKey(noticeId, personId));
    }

    @Override
    public void markNoticeRead(long noticeId, long personId) {
        noticeReads.add(readKey(noticeId, personId));
    }

    @Override
    public int countUnreadNotices(long personId) {
        int unread = 0;
        for (Notice n : notices.values()) {
            if (!isNoticeRead(n.id, personId)) {
                unread++;
            }
        }
        return unread;
    }

    // ---- Listings ----

    @Override
    public List<Listing> getListings() {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values()) {
            out.add(l.copy());
        }
        out.sort(Comparator.comparing((Listing l) -> l.createdOn).thenComparingLong(l -> l.id).reversed());
        return out;
    }

    @Override
    public Listing getListing(long listingId) {
        Listing l = listings.get(listingId);
        return l == null ? null : l.copy();
    }

    @Override
    public long addListing(Listing listing) {
        Listing stored = listing.copy();
        stored.id = nextId(listings);
        listings.put(stored.id, stored);
        return stored.id;
    }

    @Override
    public void updateListing(Listing listing) {
        requireExists(listings, listing.id, "listing");
        listings.put(listing.id, listing.copy());
    }

    // ---- Demo ----

    @Override
    public void resetDemoData(LocalDate today) {
        clearAll();
        SeedData seed = DemoSeed.build(today);
        building = seed.building.copy();
        putAll(units, seed.units, u -> u.id, Unit::copy, (u, id) -> u.id = id);
        putAll(people, seed.people, p -> p.id, Person::copy, (p, id) -> p.id = id);
        putAll(absences, seed.absences, a -> a.id, Absence::copy, (a, id) -> a.id = id);
        putAll(bills, seed.bills, b -> b.id, BillRecord::copy, (b, id) -> b.id = id);
        for (BillParticipant p : seed.participants) {
            participants.add(p.copy());
        }
        putAll(payments, seed.payments, p -> p.id, Payment::copy, (p, id) -> p.id = id);
        putAll(rentAgreements, seed.rentAgreements, a -> a.id, RentAgreement::copy, (a, id) -> a.id = id);
        putAll(rentPayments, seed.rentPayments, p -> p.id, RentPayment::copy, (p, id) -> p.id = id);
        putAll(notices, seed.notices, n -> n.id, Notice::copy, (n, id) -> n.id = id);
        seed.noticeReads.forEach(r -> markNoticeRead(r.noticeId, r.personId));
        putAll(listings, seed.listings, l -> l.id, Listing::copy, (l, id) -> l.id = id);
        appendLedgerEntries(ledgerBootstrap.buildInitialLedger(this, today));
    }

    // ---- Helpers ----

    private void clearAll() {
        building = null;
        units.clear();
        people.clear();
        absences.clear();
        bills.clear();
        participants.clear();
        ledger.clear();
        payments.clear();
        rentAgreements.clear();
        rentPayments.clear();
        notices.clear();
        noticeReads.clear();
        listings.clear();
    }

    /** Stores copies; rows with id 0 get the next free id, as Room's autoGenerate does. */
    private static <T> void putAll(Map<Long, T> table, List<T> rows, IdGetter<T> getId, Copier<T> copier,
                                   IdSetter<T> setId) {
        for (T row : rows) {
            T stored = copier.copy(row);
            long id = getId.get(stored);
            if (id == 0) {
                id = nextId(table);
                setId.set(stored, id);
            }
            table.put(id, stored);
        }
    }

    private static long nextId(Map<Long, ?> table) {
        return table.isEmpty() ? 1 : ((TreeMap<Long, ?>) table).lastKey() + 1;
    }

    private static void requireExists(Map<Long, ?> table, long id, String what) {
        if (!table.containsKey(id)) {
            throw new IllegalArgumentException("No " + what + " with id " + id);
        }
    }

    private static String readKey(long noticeId, long personId) {
        return noticeId + ":" + personId;
    }

    private interface IdGetter<T> {
        long get(T row);
    }

    private interface IdSetter<T> {
        void set(T row, long id);
    }

    private interface Copier<T> {
        T copy(T row);
    }
}
