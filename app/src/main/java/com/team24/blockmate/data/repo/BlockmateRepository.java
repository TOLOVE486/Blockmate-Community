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
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.model.PaymentStatus;
import com.team24.blockmate.model.UnitTimeline;

import java.time.LocalDate;
import java.util.List;

/**
 * The only way pages read and write data. Two implementations behave identically
 * (checked by RepositoryContractTest): FakeRepository (in memory) and RoomRepository (SQLite).
 *
 * Objects returned are copies: changing one has no effect until it is passed back to an update method.
 * This layer stores data and enforces data rules; money calculations live in the engine package.
 */
public interface BlockmateRepository {

    // ---- Building ----

    Building getBuilding();

    /** Sorted by level, then number. */
    List<Unit> getUnits();

    Unit getUnit(long unitId);

    // ---- People ----

    /** Sorted by id. */
    List<Person> getAllPeople();

    Person getPerson(long personId);

    /** Residents of the unit, including those who have moved out. Sorted by id. */
    List<Person> getResidentsOfUnit(long unitId);

    Person getLandlord();

    /**
     * Saves changed residency dates. Absences that fall outside the new residency are clipped or removed.
     * The caller must then run the engine's reconcile so ledger adjustments are appended.
     */
    void updatePerson(Person person);

    // ---- Absences ----

    /** Sorted by start date. */
    List<Absence> getAbsencesForUnit(long unitId);

    List<Absence> getAbsencesForPerson(long personId);

    /** @throws IllegalArgumentException if outside residency or overlapping another absence. */
    long addAbsence(Absence absence);

    /** @throws IllegalArgumentException if outside residency or overlapping another absence. */
    void updateAbsence(Absence absence);

    void deleteAbsence(Absence absence);

    /** Residency and absences of one unit, ready for the billing engine. */
    default UnitTimeline getTimeline(long unitId) {
        return new ResidencyTimeline(getResidentsOfUnit(unitId), getAbsencesForUnit(unitId));
    }

    // ---- Bills ----

    /** Newest period first. */
    List<BillRecord> getBillsForUnit(long unitId);

    BillRecord getBill(long billId);

    /**
     * Saves a bill and, for SHARED bills, its participants. Returns the new bill id.
     * @throws IllegalArgumentException if the bill breaks a rule in {@link BillValidator}.
     */
    long addBill(BillRecord bill, List<BillParticipant> participants);

    /** Sorted by person id. */
    List<BillParticipant> getParticipants(long billId);

    /** Records that the payer waived (or un-waived) one person's share of a bill. */
    void setWaived(long billId, long personId, boolean waived);

    void updateBillStatus(long billId, BillStatus status);

    // ---- Ledger (append-only) ----

    /** In the order entries were appended. */
    List<LedgerEntry> getLedgerForUnit(long unitId);

    List<LedgerEntry> getLedgerForBill(long billId);

    /** Assigns ids in order. There is deliberately no update or delete. */
    void appendLedgerEntries(List<LedgerEntry> entries);

    // ---- Payments between flatmates ----

    /** Newest first. */
    List<Payment> getPaymentsForUnit(long unitId);

    Payment getPayment(long paymentId);

    long addPayment(Payment payment);

    void updatePaymentStatus(long paymentId, PaymentStatus status);

    // ---- Rent ----

    /** The tenant's most recent lease, or null. */
    RentAgreement getRentAgreementForTenant(long tenantId);

    List<RentAgreement> getAllRentAgreements();

    void updateRentAgreement(RentAgreement agreement);

    /** Oldest first. */
    List<RentPayment> getRentPayments(long agreementId);

    long addRentPayment(RentPayment payment);

    void updateRentPaymentStatus(long rentPaymentId, PaymentStatus status);

    // ---- Notices ----

    /** Sorted by date. */
    List<Notice> getNotices();

    long addNotice(Notice notice);

    boolean isNoticeRead(long noticeId, long personId);

    void markNoticeRead(long noticeId, long personId);

    int countUnreadNotices(long personId);

    // ---- Second-hand listings ----

    /** Newest first. */
    List<Listing> getListings();

    Listing getListing(long listingId);

    long addListing(Listing listing);

    void updateListing(Listing listing);

    // ---- Demo ----

    /** Deletes everything and loads the demo seed with dates relative to {@code today}. */
    void resetDemoData(LocalDate today);
}
