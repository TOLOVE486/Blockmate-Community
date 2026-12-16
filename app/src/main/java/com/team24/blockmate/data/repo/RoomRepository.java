package com.team24.blockmate.data.repo;

import com.team24.blockmate.data.db.AppDatabase;
import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.Building;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.NoticeRead;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;
import com.team24.blockmate.data.entity.Unit;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.data.seed.SeedData;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.model.PaymentStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** SQLite-backed repository. Must pass the same RepositoryContractTest as FakeRepository. */
public class RoomRepository implements BlockmateRepository {

    private final AppDatabase db;
    private final LedgerBootstrap ledgerBootstrap;

    public RoomRepository(AppDatabase db, LedgerBootstrap ledgerBootstrap) {
        this.db = db;
        this.ledgerBootstrap = ledgerBootstrap;
    }

    /** True on first launch, before any demo data is loaded. */
    public boolean isEmpty() {
        return db.buildingDao().getBuilding() == null;
    }

    // ---- Building ----

    @Override
    public Building getBuilding() {
        return db.buildingDao().getBuilding();
    }

    @Override
    public List<Unit> getUnits() {
        return db.buildingDao().getUnits();
    }

    @Override
    public Unit getUnit(long unitId) {
        return db.buildingDao().getUnit(unitId);
    }

    // ---- People ----

    @Override
    public List<Person> getAllPeople() {
        return db.personDao().getAll();
    }

    @Override
    public Person getPerson(long personId) {
        return db.personDao().getById(personId);
    }

    @Override
    public List<Person> getResidentsOfUnit(long unitId) {
        return db.personDao().getResidentsOfUnit(unitId);
    }

    @Override
    public Person getLandlord() {
        return db.personDao().getLandlord();
    }

    @Override
    public void updatePerson(Person person) {
        if (db.personDao().getById(person.id) == null) {
            throw new IllegalArgumentException("No person with id " + person.id);
        }
        db.runInTransaction(() -> {
            db.personDao().updatePerson(person);
            for (Absence a : db.personDao().getAbsencesForPerson(person.id)) {
                Absence clipped = AbsenceValidator.clipToResidency(person, a);
                if (clipped == null) {
                    db.personDao().deleteAbsence(a);
                } else {
                    db.personDao().updateAbsence(clipped);
                }
            }
        });
    }

    // ---- Absences ----

    @Override
    public List<Absence> getAbsencesForUnit(long unitId) {
        return db.personDao().getAbsencesForUnit(unitId);
    }

    @Override
    public List<Absence> getAbsencesForPerson(long personId) {
        return db.personDao().getAbsencesForPerson(personId);
    }

    @Override
    public long addAbsence(Absence absence) {
        AbsenceValidator.validate(getPerson(absence.personId), absence, getAbsencesForPerson(absence.personId));
        Absence row = absence.copy();
        row.id = 0;
        return db.personDao().insertAbsence(row);
    }

    @Override
    public void updateAbsence(Absence absence) {
        boolean exists = false;
        for (Absence a : getAbsencesForPerson(absence.personId)) {
            exists |= a.id == absence.id;
        }
        if (!exists) {
            throw new IllegalArgumentException("No absence with id " + absence.id);
        }
        AbsenceValidator.validate(getPerson(absence.personId), absence, getAbsencesForPerson(absence.personId));
        db.personDao().updateAbsence(absence);
    }

    @Override
    public void deleteAbsence(Absence absence) {
        db.personDao().deleteAbsence(absence);
    }

    // ---- Bills ----

    @Override
    public List<BillRecord> getBillsForUnit(long unitId) {
        return db.billDao().getBillsForUnit(unitId);
    }

    @Override
    public BillRecord getBill(long billId) {
        return db.billDao().getBill(billId);
    }

    @Override
    public long addBill(BillRecord bill, List<BillParticipant> participants) {
        BillValidator.validate(bill, participants);
        long[] newId = new long[1];
        db.runInTransaction(() -> {
            BillRecord row = bill.copy();
            row.id = 0;
            newId[0] = db.billDao().insertBill(row);
            List<BillParticipant> rows = new ArrayList<>();
            for (BillParticipant p : participants) {
                BillParticipant copy = p.copy();
                copy.billId = newId[0];
                rows.add(copy);
            }
            db.billDao().insertParticipants(rows);
        });
        return newId[0];
    }

    @Override
    public List<BillParticipant> getParticipants(long billId) {
        return db.billDao().getParticipants(billId);
    }

    @Override
    public void setWaived(long billId, long personId, boolean waived) {
        if (db.billDao().getBill(billId) == null) {
            throw new IllegalArgumentException("No bill with id " + billId);
        }
        BillParticipant row = BillParticipant.of(billId, personId);
        for (BillParticipant p : db.billDao().getParticipants(billId)) {
            if (p.personId == personId) {
                row = p;
            }
        }
        row.waived = waived;
        db.billDao().upsertParticipant(row);
    }

    @Override
    public void updateBillStatus(long billId, BillStatus status) {
        if (db.billDao().getBill(billId) == null) {
            throw new IllegalArgumentException("No bill with id " + billId);
        }
        db.billDao().updateStatus(billId, status.name());
    }

    // ---- Ledger ----

    @Override
    public List<LedgerEntry> getLedgerForUnit(long unitId) {
        return db.ledgerDao().getForUnit(unitId);
    }

    @Override
    public List<LedgerEntry> getLedgerForBill(long billId) {
        return db.ledgerDao().getForBill(billId);
    }

    @Override
    public void appendLedgerEntries(List<LedgerEntry> entries) {
        List<LedgerEntry> rows = new ArrayList<>();
        for (LedgerEntry e : entries) {
            if (e.amountCents <= 0) {
                throw new IllegalArgumentException("Ledger amounts must be positive; flip from/to instead.");
            }
            LedgerEntry row = e.copy();
            row.id = 0;
            rows.add(row);
        }
        db.ledgerDao().insertAll(rows);
    }

    // ---- Payments ----

    @Override
    public List<Payment> getPaymentsForUnit(long unitId) {
        return db.paymentDao().getForUnit(unitId);
    }

    @Override
    public Payment getPayment(long paymentId) {
        return db.paymentDao().getById(paymentId);
    }

    @Override
    public long addPayment(Payment payment) {
        Payment row = payment.copy();
        row.id = 0;
        return db.paymentDao().insert(row);
    }

    @Override
    public void updatePaymentStatus(long paymentId, PaymentStatus status) {
        if (db.paymentDao().getById(paymentId) == null) {
            throw new IllegalArgumentException("No payment with id " + paymentId);
        }
        db.paymentDao().updateStatus(paymentId, status.name());
    }

    // ---- Rent ----

    @Override
    public RentAgreement getRentAgreementForTenant(long tenantId) {
        return db.rentDao().getAgreementForTenant(tenantId);
    }

    @Override
    public List<RentAgreement> getAllRentAgreements() {
        return db.rentDao().getAllAgreements();
    }

    @Override
    public void updateRentAgreement(RentAgreement agreement) {
        if (db.rentDao().getAgreementById(agreement.id) == null) {
            throw new IllegalArgumentException("No rent agreement with id " + agreement.id);
        }
        db.rentDao().updateAgreement(agreement);
    }

    @Override
    public List<RentPayment> getRentPayments(long agreementId) {
        return db.rentDao().getPayments(agreementId);
    }

    @Override
    public long addRentPayment(RentPayment payment) {
        RentPayment row = payment.copy();
        row.id = 0;
        return db.rentDao().insertPayment(row);
    }

    @Override
    public void updateRentPaymentStatus(long rentPaymentId, PaymentStatus status) {
        if (db.rentDao().getPaymentById(rentPaymentId) == null) {
            throw new IllegalArgumentException("No rent payment with id " + rentPaymentId);
        }
        db.rentDao().updatePaymentStatus(rentPaymentId, status.name());
    }

    // ---- Notices ----

    @Override
    public List<Notice> getNotices() {
        return db.noticeDao().getAll();
    }

    @Override
    public long addNotice(Notice notice) {
        Notice row = notice.copy();
        row.id = 0;
        return db.noticeDao().insert(row);
    }

    @Override
    public boolean isNoticeRead(long noticeId, long personId) {
        return db.noticeDao().countReads(noticeId, personId) > 0;
    }

    @Override
    public void markNoticeRead(long noticeId, long personId) {
        db.noticeDao().markRead(NoticeRead.of(noticeId, personId));
    }

    @Override
    public int countUnreadNotices(long personId) {
        return db.noticeDao().countUnread(personId);
    }

    // ---- Listings ----

    @Override
    public List<Listing> getListings() {
        return db.listingDao().getAll();
    }

    @Override
    public Listing getListing(long listingId) {
        return db.listingDao().getById(listingId);
    }

    @Override
    public long addListing(Listing listing) {
        Listing row = listing.copy();
        row.id = 0;
        return db.listingDao().insert(row);
    }

    @Override
    public void updateListing(Listing listing) {
        if (db.listingDao().getById(listing.id) == null) {
            throw new IllegalArgumentException("No listing with id " + listing.id);
        }
        db.listingDao().update(listing);
    }

    // ---- Demo ----

    @Override
    public void resetDemoData(LocalDate today) {
        SeedData seed = DemoSeed.build(today);
        db.runInTransaction(() -> {
            deleteEverything();
            db.buildingDao().insertBuilding(seed.building);
            db.buildingDao().insertUnits(seed.units);
            db.personDao().insertPeople(seed.people);
            db.personDao().insertAbsences(seed.absences);
            db.billDao().insertBills(seed.bills);
            db.billDao().insertParticipants(seed.participants);
            db.paymentDao().insertAll(seed.payments);
            db.rentDao().insertAgreements(seed.rentAgreements);
            db.rentDao().insertPayments(seed.rentPayments);
            db.noticeDao().insertAll(seed.notices);
            db.noticeDao().insertReads(seed.noticeReads);
            db.listingDao().insertAll(seed.listings);
            appendLedgerEntries(ledgerBootstrap.buildInitialLedger(this, today));
        });
    }

    private void deleteEverything() {
        db.ledgerDao().deleteAllForDemoReset();
        db.listingDao().deleteAll();
        db.noticeDao().deleteAllReads();
        db.noticeDao().deleteAllNotices();
        db.rentDao().deleteAllPayments();
        db.rentDao().deleteAllAgreements();
        db.paymentDao().deleteAll();
        db.billDao().deleteAllParticipants();
        db.billDao().deleteAllBills();
        db.personDao().deleteAllAbsences();
        db.personDao().deleteAllPeople();
        db.buildingDao().deleteAllUnits();
        db.buildingDao().deleteAllBuildings();
    }
}
