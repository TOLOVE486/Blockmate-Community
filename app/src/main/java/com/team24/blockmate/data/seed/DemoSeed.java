package com.team24.blockmate.data.seed;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.Building;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.NoticeRead;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;
import com.team24.blockmate.data.entity.Unit;
import com.team24.blockmate.model.Availability;
import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.model.ItemCondition;
import com.team24.blockmate.model.ListingCategory;
import com.team24.blockmate.model.ListingStatus;
import com.team24.blockmate.model.NoticeKind;
import com.team24.blockmate.model.PaymentStatus;
import com.team24.blockmate.model.RentFrequency;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * Demo data written in Java instead of JSON: no parsing library, and it is unit-tested like any other code.
 * Every date is an offset from {@code today}, so rent and bill states look right on any demo day.
 *
 * Story for unit 508 (design doc sections 3 and 5):
 *   Alex pays the utilities; Noah moved out early (his lease continues); Luca moved in mid-way;
 *   Mia was away for two weeks. In the demo, the late gas bill ({@link #lateGasBill}) is added live and
 *   Mia confirms Luca's pending $29.36 transfer; settle-up then needs exactly 2 transfers.
 *   If you change any amount or date below, re-run the engine tests that check this.
 */
public final class DemoSeed {

    public static final long BUILDING_ID = 1;
    public static final long UNIT_508 = 508;
    public static final long UNIT_803 = 803;
    public static final long UNIT_310 = 310;
    public static final long UNIT_507 = 507;

    public static final long ALEX = 1;
    public static final long MIA = 2;
    public static final long NOAH = 3;
    public static final long LUCA = 4;
    public static final long CHEN = 5;
    public static final long PRIYA = 6;
    public static final long SAM = 7;
    public static final long LANDLORD = 10;

    public static final int RESIDENTIAL_LEVELS = 11;
    public static final int UNITS_PER_LEVEL = 10;

    private DemoSeed() {
    }

    public static SeedData build(LocalDate today) {
        SeedData s = new SeedData();
        addBuilding(s);
        addPeople(s, today);
        addBills(s, today);
        addPayments(s, today);
        addRent(s, today);
        addNotices(s, today);
        addListings(s, today);
        return s;
    }

    /** The bill that "arrives late" during the demo: it covers days when Noah still lived there. */
    public static BillRecord lateGasBill(LocalDate today) {
        return BillRecord.of(0, UNIT_508, BillKind.USAGE, BillCategory.GAS,
                day(today, -110), day(today, -20), 5840, ALEX, today, "Gas, arrived late");
    }

    private static LocalDate day(LocalDate today, int offset) {
        return today.plusDays(offset);
    }

    private static void addBuilding(SeedData s) {
        s.building = Building.of(BUILDING_ID, "Willow Court", RESIDENTIAL_LEVELS + 1, UNITS_PER_LEVEL);
        for (int level = 1; level <= RESIDENTIAL_LEVELS; level++) {
            for (int n = 1; n <= UNITS_PER_LEVEL; n++) {
                long id = level * 100L + n;
                s.units.add(Unit.of(id, BUILDING_ID, String.valueOf(id), level));
            }
        }
    }

    private static void addPeople(SeedData s, LocalDate t) {
        s.people.add(Person.resident(ALEX, "Alex", UNIT_508, day(t, -110), null, true, "zh"));
        s.people.add(Person.resident(MIA, "Mia", UNIT_508, day(t, -110), null, false, "en"));
        s.people.add(Person.resident(NOAH, "Noah", UNIT_508, day(t, -110), day(t, -40), false, "zh"));
        s.people.add(Person.resident(LUCA, "Luca", UNIT_508, day(t, -45), null, false, "zh"));
        s.people.add(Person.resident(CHEN, "Chen", UNIT_803, day(t, -200), null, true, "zh"));
        s.people.add(Person.resident(PRIYA, "Priya", UNIT_310, day(t, -200), null, true, "en"));
        s.people.add(Person.resident(SAM, "Sam", UNIT_507, day(t, -200), null, true, "en"));
        s.people.add(Person.landlord(LANDLORD, "Grace (building manager)", "en"));

        s.absences.add(Absence.of(1, MIA, day(t, -75), day(t, -62)));
    }

    private static void addBills(SeedData s, LocalDate t) {
        s.bills.add(BillRecord.of(1, UNIT_508, BillKind.USAGE, BillCategory.ELECTRICITY,
                day(t, -110), day(t, -50), 24680, ALEX, day(t, -45), "Electricity"));
        s.bills.add(BillRecord.of(2, UNIT_508, BillKind.USAGE, BillCategory.WATER,
                day(t, -110), day(t, -20), 13240, ALEX, day(t, -12), "Water"));
        s.bills.add(BillRecord.of(3, UNIT_508, BillKind.TENANCY, BillCategory.INTERNET,
                day(t, -80), day(t, -51), 8900, MIA, day(t, -50), "Internet"));
        s.bills.add(BillRecord.of(4, UNIT_508, BillKind.TENANCY, BillCategory.INTERNET,
                day(t, -50), day(t, -21), 8900, MIA, day(t, -20), "Internet"));
        s.bills.add(BillRecord.of(5, UNIT_508, BillKind.SHARED, BillCategory.GROCERIES,
                day(t, -30), day(t, -30), 6450, LUCA, day(t, -30), "Weekly groceries"));
        s.bills.add(BillRecord.of(6, UNIT_508, BillKind.SHARED, BillCategory.DINING,
                day(t, -8), day(t, -8), 9600, MIA, day(t, -8), "Hotpot night"));

        for (long person : new long[] {ALEX, MIA, LUCA}) {
            s.participants.add(BillParticipant.of(5, person));
            s.participants.add(BillParticipant.of(6, person));
        }
    }

    private static void addPayments(SeedData s, LocalDate t) {
        s.payments.add(Payment.of(1, UNIT_508, NOAH, ALEX, 4000, day(t, -38), "Bank transfer", PaymentStatus.CONFIRMED));
        s.payments.add(Payment.of(2, UNIT_508, MIA, ALEX, 2000, day(t, -44), "PayID", PaymentStatus.CONFIRMED));
        s.payments.add(Payment.of(3, UNIT_508, LUCA, MIA, 2936, day(t, -2), "PayID, my share", PaymentStatus.PENDING));
    }

    private static void addRent(SeedData s, LocalDate t) {
        // Weekly periods already started by today: start -110 -> 16, start -45 -> 7, start -200 -> 29.
        addLease(s, 1, ALEX, 36000, day(t, -110), day(t, 60), 16);   // up to date
        addLease(s, 2, MIA, 36000, day(t, -110), day(t, 60), 14);      // 2 weeks behind
        addLease(s, 3, NOAH, 34000, day(t, -110), day(t, 60), 11);  // stopped paying when he moved out
        addLease(s, 4, LUCA, 38000, day(t, -45), day(t, 140), 7);     // up to date
        addLease(s, 5, CHEN, 33000, day(t, -200), day(t, 100), 29);
        addLease(s, 6, PRIYA, 35000, day(t, -200), day(t, 100), 29);
        addLease(s, 7, SAM, 34000, day(t, -200), day(t, 100), 29);
        // Luca paid next week early; the landlord has not confirmed it yet.
        s.rentPayments.add(RentPayment.of(0, 4, 38000, day(t, -1), "Week 8", PaymentStatus.PENDING));
    }

    /** Adds a weekly lease and one confirmed payment per week paid, made on each due date. */
    private static void addLease(SeedData s, long id, long tenant, long weeklyCents, LocalDate start,
                                 LocalDate end, int weeksPaid) {
        s.rentAgreements.add(RentAgreement.of(id, tenant, LANDLORD, weeklyCents, RentFrequency.WEEKLY, start, end));
        for (int week = 0; week < weeksPaid; week++) {
            s.rentPayments.add(RentPayment.of(0, id, weeklyCents, start.plusWeeks(week),
                    "Week " + (week + 1), PaymentStatus.CONFIRMED));
        }
    }

    private static void addNotices(SeedData s, LocalDate t) {
        s.notices.add(Notice.of(1, LANDLORD, "Lift B out of service",
                "A technician is booked. Please use Lift A until it is fixed.", "Lobby", day(t, -1), NoticeKind.NOTICE));
        s.notices.add(Notice.of(2, LANDLORD, "Fire alarm test",
                "Alarms will sound for about two minutes from 10:00. No need to leave the building.",
                "Levels 5-8", day(t, 3), NoticeKind.NOTICE));
        // Always the coming Friday, so the Home scene's building board has an upcoming event in any demo.
        s.notices.add(Notice.of(3, LANDLORD, "Pizza night in the common room",
                "Free pizza from 6pm. Bring your flatmates.", "Ground floor common room",
                t.with(TemporalAdjusters.next(DayOfWeek.FRIDAY)), NoticeKind.EVENT));
        s.noticeReads.add(NoticeRead.of(1, ALEX));
    }

    private static void addListings(SeedData s, LocalDate t) {
        s.listings.add(Listing.of(1, CHEN, "Study desk", ListingCategory.DESK, ItemCondition.USED, Availability.NOW,
                4000, "桌腿有一点划痕，其他都很好，可以帮忙搬到电梯口。", "zh", day(t, -6)));
        Listing fridge = Listing.of(2, NOAH, "Bar fridge, 90 L", ListingCategory.FRIDGE, ItemCondition.LIKE_NEW,
                Availability.END_OF_TERM, 9000, "Works perfectly. Collect from level 5.", "en", day(t, -42));
        fridge.status = ListingStatus.RESERVED;
        fridge.reservedById = SAM;
        s.listings.add(fridge);
        s.listings.add(Listing.of(3, PRIYA, "Intro to Java textbook", ListingCategory.TEXTBOOK, ItemCondition.NEW,
                Availability.NOW, 2500, null, null, day(t, -3)));
        s.listings.add(Listing.of(4, ALEX, "Commuter bike", ListingCategory.BIKE, ItemCondition.WORN, Availability.NOW,
                6000, "Needs a new chain. Lock included.", "en", day(t, -10)));
        Listing lamp = Listing.of(5, CHEN, "Desk lamp", ListingCategory.LAMP, ItemCondition.LIKE_NEW, Availability.NOW,
                1200, null, null, day(t, -20));
        lamp.status = ListingStatus.SOLD;
        s.listings.add(lamp);
        s.listings.add(Listing.of(6, SAM, "Office chair", ListingCategory.CHAIR, ItemCondition.USED, Availability.NOW,
                3000, "Adjustable height.", "en", day(t, -1)));
    }
}
