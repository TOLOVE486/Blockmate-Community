package com.team24.blockmate.data.repo;

import static com.team24.blockmate.data.seed.DemoSeed.LANDLORD;
import static com.team24.blockmate.data.seed.DemoSeed.MIA;
import static com.team24.blockmate.data.seed.DemoSeed.SAM;
import static com.team24.blockmate.data.seed.DemoSeed.NOAH;
import static com.team24.blockmate.data.seed.DemoSeed.UNIT_508;
import static com.team24.blockmate.data.seed.DemoSeed.LUCA;
import static com.team24.blockmate.data.seed.DemoSeed.ALEX;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.model.EntryType;
import com.team24.blockmate.model.ListingStatus;
import com.team24.blockmate.model.PaymentStatus;
import com.team24.blockmate.model.Role;
import com.team24.blockmate.model.UnitTimeline;

import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Behaviour every BlockmateRepository must have. FakeRepositoryTest runs it on the JVM;
 * RoomRepositoryContractTest runs the same tests on an emulator against SQLite.
 */
public abstract class RepositoryContractTest {

    protected static final LocalDate TODAY = LocalDate.of(2026, 10, 18);

    protected BlockmateRepository repo;

    /** Returns a repository already reset to the demo seed for {@link #TODAY}. */
    protected abstract BlockmateRepository createRepository(LedgerBootstrap bootstrap);

    @Before
    public void setUp() {
        repo = createRepository(LedgerBootstrap.NONE);
    }

    private static LocalDate day(int offset) {
        return TODAY.plusDays(offset);
    }

    private static List<Long> ids(Long... values) {
        return Arrays.asList(values);
    }

    // ---- Building and people ----

    @Test
    public void seedLoadsBuildingAndUnits() {
        assertEquals("Willow Court", repo.getBuilding().name);
        assertEquals(DemoSeed.RESIDENTIAL_LEVELS * DemoSeed.UNITS_PER_LEVEL, repo.getUnits().size());
        assertEquals("101", repo.getUnits().get(0).number);
        assertEquals(5, repo.getUnit(UNIT_508).level);
    }

    @Test
    public void unit508HasFourResidentsSortedById() {
        List<Long> found = new ArrayList<>();
        for (Person p : repo.getResidentsOfUnit(UNIT_508)) {
            found.add(p.id);
        }
        assertEquals(ids(ALEX, MIA, NOAH, LUCA), found);
    }

    @Test
    public void landlordIsLoaded() {
        Person landlord = repo.getLandlord();
        assertEquals(LANDLORD, landlord.id);
        assertEquals(Role.LANDLORD, landlord.role);
        assertNull(landlord.unitId);
    }

    @Test
    public void movedOutResidentKeepsLeaseUntilContractEnd() {
        Person noah = repo.getPerson(NOAH);
        assertTrue(noah.moveOut.isBefore(TODAY));
        assertTrue(repo.getRentAgreementForTenant(NOAH).endDate.isAfter(TODAY));
    }

    @Test
    public void returnedObjectsAreCopies() {
        Person mia = repo.getPerson(MIA);
        mia.name = "Changed without saving";
        assertEquals("Mia", repo.getPerson(MIA).name);
    }

    @Test
    public void timelineReflectsMovesAndAbsences() {
        UnitTimeline timeline = repo.getTimeline(UNIT_508);
        assertEquals(ids(ALEX, MIA, NOAH), timeline.inResidencyOn(day(-60)));
        assertEquals(ids(ALEX, NOAH), timeline.presentOn(day(-70)));
        assertEquals(ids(ALEX, MIA, LUCA), timeline.inResidencyOn(day(-10)));
        assertEquals(ids(ALEX, MIA, NOAH, LUCA), timeline.inResidencyOn(day(-42)));
    }

    // ---- Absences ----

    @Test
    public void shorteningResidencyClipsAbsence() {
        Person mia = repo.getPerson(MIA);
        mia.moveOut = day(-70);
        repo.updatePerson(mia);
        List<Absence> absences = repo.getAbsencesForPerson(MIA);
        assertEquals(1, absences.size());
        assertEquals(day(-75), absences.get(0).fromDate);
        assertEquals(day(-70), absences.get(0).toDate);
    }

    @Test
    public void shorteningResidencyRemovesAbsenceOutsideIt() {
        Person mia = repo.getPerson(MIA);
        mia.moveOut = day(-80);
        repo.updatePerson(mia);
        assertTrue(repo.getAbsencesForPerson(MIA).isEmpty());
    }

    @Test
    public void validAbsenceIsAdded() {
        long id = repo.addAbsence(Absence.of(0, ALEX, day(-20), day(-15)));
        assertTrue(id > 0);
        assertEquals(1, repo.getAbsencesForPerson(ALEX).size());
        assertEquals(2, repo.getAbsencesForUnit(UNIT_508).size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void overlappingAbsenceIsRejected() {
        repo.addAbsence(Absence.of(0, MIA, day(-70), day(-60)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void absenceBeforeMoveInIsRejected() {
        repo.addAbsence(Absence.of(0, LUCA, day(-50), day(-44)));
    }

    @Test
    public void absenceCanBeEditedWithoutClashingWithItself() {
        Absence mia = repo.getAbsencesForPerson(MIA).get(0);
        mia.toDate = mia.toDate.plusDays(2);
        repo.updateAbsence(mia);
        assertEquals(day(-60), repo.getAbsencesForPerson(MIA).get(0).toDate);
    }

    // ---- Bills ----

    @Test
    public void sharedBillIsSavedWithParticipants() {
        BillRecord dinner = BillRecord.of(0, UNIT_508, BillKind.SHARED, BillCategory.DINING,
                day(-1), day(-1), 4500, ALEX, TODAY, "Pizza");
        long id = repo.addBill(dinner, Arrays.asList(BillParticipant.of(0, ALEX), BillParticipant.of(0, LUCA)));
        assertEquals(id, repo.getBillsForUnit(UNIT_508).get(0).id);
        assertEquals(BillStatus.ACTIVE, repo.getBill(id).status);
        List<BillParticipant> parts = repo.getParticipants(id);
        assertEquals(2, parts.size());
        assertEquals(id, parts.get(0).billId);
        assertEquals(ALEX, parts.get(0).personId);
    }

    @Test(expected = IllegalArgumentException.class)
    public void billLongerThan92DaysIsRejected() {
        repo.addBill(BillRecord.of(0, UNIT_508, BillKind.USAGE, BillCategory.WATER,
                day(-100), day(-8), 1000, ALEX, TODAY, null), Collections.emptyList());
    }

    @Test(expected = IllegalArgumentException.class)
    public void sharedBillWithoutParticipantsIsRejected() {
        repo.addBill(BillRecord.of(0, UNIT_508, BillKind.SHARED, BillCategory.GROCERIES,
                day(-1), day(-1), 1000, ALEX, TODAY, null), Collections.emptyList());
    }

    @Test
    public void waiverIsRecordedAndCanBeUndone() {
        repo.setWaived(1, NOAH, true);
        assertTrue(repo.getParticipants(1).get(0).waived);
        repo.setWaived(1, NOAH, false);
        assertEquals(1, repo.getParticipants(1).size());
        assertFalse(repo.getParticipants(1).get(0).waived);
    }

    @Test
    public void waiverOnSharedBillKeepsOtherParticipants() {
        repo.setWaived(5, MIA, true);
        List<BillParticipant> parts = repo.getParticipants(5);
        assertEquals(3, parts.size());
        assertTrue(parts.get(1).waived);
        assertFalse(parts.get(0).waived);
    }

    @Test
    public void billCanBeMarkedReversed() {
        repo.updateBillStatus(2, BillStatus.REVERSED);
        assertEquals(BillStatus.REVERSED, repo.getBill(2).status);
    }

    @Test(expected = IllegalArgumentException.class)
    public void updatingUnknownBillFails() {
        repo.updateBillStatus(999, BillStatus.REVERSED);
    }

    // ---- Ledger ----

    @Test
    public void ledgerAppendsInOrder() {
        repo.appendLedgerEntries(Arrays.asList(
                LedgerEntry.of(UNIT_508, EntryType.CHARGE, MIA, ALEX, 6338, 1L, null, TODAY, "Electricity"),
                LedgerEntry.of(UNIT_508, EntryType.PAYMENT, MIA, ALEX, 2000, null, 2L, TODAY, "PayID")));
        List<LedgerEntry> all = repo.getLedgerForUnit(UNIT_508);
        assertEquals(2, all.size());
        assertTrue(all.get(0).id < all.get(1).id);
        assertEquals(EntryType.CHARGE, all.get(0).type);
        assertEquals(1, repo.getLedgerForBill(1).size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void ledgerRejectsNonPositiveAmounts() {
        repo.appendLedgerEntries(Collections.singletonList(
                LedgerEntry.of(UNIT_508, EntryType.ADJUSTMENT, MIA, ALEX, -50, 1L, null, TODAY, null)));
    }

    @Test
    public void ledgerBootstrapRunsAfterSeedIsLoaded() {
        LedgerBootstrap bootstrap = (repository, today) -> {
            assertEquals(6, repository.getBillsForUnit(UNIT_508).size());
            return Collections.singletonList(
                    LedgerEntry.of(UNIT_508, EntryType.CHARGE, MIA, ALEX, 100, 1L, null, today, "test"));
        };
        BlockmateRepository withLedger = createRepository(bootstrap);
        assertEquals(1, withLedger.getLedgerForUnit(UNIT_508).size());
    }

    // ---- Payments ----

    @Test
    public void paymentsNewestFirstAndCanBeConfirmed() {
        List<Payment> payments = repo.getPaymentsForUnit(UNIT_508);
        assertEquals(3, payments.size());
        assertEquals(PaymentStatus.PENDING, payments.get(0).status);
        repo.updatePaymentStatus(payments.get(0).id, PaymentStatus.CONFIRMED);
        assertEquals(PaymentStatus.CONFIRMED, repo.getPayment(payments.get(0).id).status);
        long id = repo.addPayment(Payment.of(0, UNIT_508, NOAH, ALEX, 500, TODAY, "cash", PaymentStatus.PENDING));
        assertEquals(4, repo.getPaymentsForUnit(UNIT_508).size());
        assertNotNull(repo.getPayment(id));
    }

    // ---- Rent ----

    @Test
    public void rentPaymentsMatchTheSeedStory() {
        RentAgreement alex = repo.getRentAgreementForTenant(ALEX);
        List<RentPayment> paid = repo.getRentPayments(alex.id);
        assertEquals(16, paid.size());
        assertTrue(paid.get(0).paidOn.isBefore(paid.get(1).paidOn));

        List<RentPayment> luca = repo.getRentPayments(repo.getRentAgreementForTenant(LUCA).id);
        assertEquals(8, luca.size());
        assertEquals(PaymentStatus.PENDING, luca.get(7).status);
        assertEquals(7, repo.getAllRentAgreements().size());
    }

    @Test
    public void landlordConfirmsRentPayment() {
        long agreement = repo.getRentAgreementForTenant(MIA).id;
        long id = repo.addRentPayment(RentPayment.of(0, agreement, 36000, TODAY, "Week 15", PaymentStatus.PENDING));
        repo.updateRentPaymentStatus(id, PaymentStatus.CONFIRMED);
        List<RentPayment> all = repo.getRentPayments(agreement);
        assertEquals(PaymentStatus.CONFIRMED, all.get(all.size() - 1).status);
    }

    @Test
    public void subletShortensLease() {
        RentAgreement noah = repo.getRentAgreementForTenant(NOAH);
        noah.endDate = TODAY;
        repo.updateRentAgreement(noah);
        assertEquals(TODAY, repo.getRentAgreementForTenant(NOAH).endDate);
    }

    // ---- Notices ----

    @Test
    public void unreadNoticesAreCounted() {
        assertEquals("Lift B out of service", repo.getNotices().get(0).title);
        assertEquals(2, repo.countUnreadNotices(ALEX));
        repo.markNoticeRead(2, ALEX);
        repo.markNoticeRead(2, ALEX);
        assertTrue(repo.isNoticeRead(2, ALEX));
        assertEquals(1, repo.countUnreadNotices(ALEX));
        assertEquals(3, repo.countUnreadNotices(MIA));
    }

    // ---- Listings ----

    @Test
    public void listingsNewestFirstAndStatusPersists() {
        List<Listing> listings = repo.getListings();
        assertEquals(6, listings.size());
        assertEquals(SAM, listings.get(0).sellerId);

        Listing bike = repo.getListing(4);
        bike.status = ListingStatus.RESERVED;
        bike.reservedById = MIA;
        repo.updateListing(bike);
        assertEquals(ListingStatus.RESERVED, repo.getListing(4).status);
        assertEquals(Long.valueOf(MIA), repo.getListing(4).reservedById);
    }

    // ---- Reset ----

    @Test
    public void resetRestoresTheSeed() {
        repo.addAbsence(Absence.of(0, ALEX, day(-20), day(-15)));
        repo.updateBillStatus(1, BillStatus.REVERSED);
        repo.markNoticeRead(3, ALEX);
        repo.resetDemoData(TODAY);
        assertTrue(repo.getAbsencesForPerson(ALEX).isEmpty());
        assertEquals(BillStatus.ACTIVE, repo.getBill(1).status);
        assertEquals(2, repo.countUnreadNotices(ALEX));
        assertTrue(repo.getLedgerForUnit(UNIT_508).isEmpty());
    }

    @Test
    public void lateGasBillCanBeAddedDuringDemo() {
        long id = repo.addBill(DemoSeed.lateGasBill(TODAY), Collections.emptyList());
        assertEquals(BillCategory.GAS, repo.getBill(id).category);
        assertEquals(7, repo.getBillsForUnit(UNIT_508).size());
    }

    @Test
    public void unknownIdsReturnNull() {
        assertNull(repo.getPerson(999));
        assertNull(repo.getBill(999));
        assertNull(repo.getListing(999));
        assertNull(repo.getRentAgreementForTenant(999));
        try {
            repo.updateListing(Listing.of(999, ALEX, "x", null, null, null, 1, null, null, TODAY));
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }
}
