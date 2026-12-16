package com.team24.blockmate.data.seed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.team24.blockmate.data.entity.Absence;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.RentAgreement;
import com.team24.blockmate.data.entity.RentPayment;
import com.team24.blockmate.data.entity.Unit;
import com.team24.blockmate.data.repo.AbsenceValidator;
import com.team24.blockmate.data.repo.BillValidator;
import com.team24.blockmate.model.PaymentStatus;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The seed must be internally consistent on any day the app is opened. */
public class DemoSeedTest {

    private static final LocalDate[] DAYS = {
            LocalDate.of(2026, 10, 18), LocalDate.of(2026, 11, 5), LocalDate.of(2027, 2, 28)
    };

    @Test
    public void idsAreUniqueAndReferencesExist() {
        for (LocalDate today : DAYS) {
            SeedData s = DemoSeed.build(today);
            Map<Long, Person> people = new HashMap<>();
            for (Person p : s.people) {
                assertTrue("duplicate person " + p.id, people.put(p.id, p) == null);
            }
            Set<Long> units = new HashSet<>();
            for (Unit u : s.units) {
                assertTrue(units.add(u.id));
            }
            Set<Long> bills = new HashSet<>();
            for (BillRecord b : s.bills) {
                assertTrue(bills.add(b.id));
                assertTrue(units.contains(b.unitId));
                assertNotNull(people.get(b.payerId));
            }
            for (BillParticipant p : s.participants) {
                assertTrue(bills.contains(p.billId));
                assertNotNull(people.get(p.personId));
            }
            for (Person p : s.people) {
                if (p.unitId != null) {
                    assertTrue(units.contains(p.unitId));
                }
            }
            for (Payment p : s.payments) {
                assertNotNull(people.get(p.fromId));
                assertNotNull(people.get(p.toId));
            }
            for (Listing l : s.listings) {
                assertNotNull(people.get(l.sellerId));
            }
            Set<Long> agreements = new HashSet<>();
            for (RentAgreement a : s.rentAgreements) {
                assertTrue(agreements.add(a.id));
                assertNotNull(people.get(a.tenantId));
                assertEquals(DemoSeed.LANDLORD, a.landlordId);
            }
            for (RentPayment p : s.rentPayments) {
                assertTrue(agreements.contains(p.agreementId));
            }
        }
    }

    @Test
    public void seedPassesTheSameRulesAsUserInput() {
        for (LocalDate today : DAYS) {
            SeedData s = DemoSeed.build(today);
            Map<Long, Person> people = new HashMap<>();
            for (Person p : s.people) {
                people.put(p.id, p);
            }
            for (Absence a : s.absences) {
                AbsenceValidator.validate(people.get(a.personId), a, Collections.emptyList());
            }
            for (BillRecord b : s.bills) {
                List<BillParticipant> parts = new ArrayList<>();
                for (BillParticipant p : s.participants) {
                    if (p.billId == b.id) {
                        parts.add(p);
                    }
                }
                BillValidator.validate(b, parts);
            }
            BillValidator.validate(DemoSeed.lateGasBill(today), Collections.emptyList());
        }
    }

    @Test
    public void datesAreRelativeToToday() {
        for (LocalDate today : DAYS) {
            SeedData s = DemoSeed.build(today);
            Person noah = s.people.get(2);
            assertEquals(DemoSeed.NOAH, noah.id);
            assertTrue(noah.moveOut.isBefore(today));
            for (RentPayment p : s.rentPayments) {
                assertFalse("rent paid in the future", p.paidOn.isAfter(today));
            }
            for (Payment p : s.payments) {
                assertFalse(p.paidOn.isAfter(today));
            }
            for (RentAgreement a : s.rentAgreements) {
                assertTrue(a.endDate.isAfter(today));
            }
        }
    }

    @Test
    public void alexHasPaidEveryWeekThatHasStarted() {
        LocalDate today = DAYS[0];
        SeedData s = DemoSeed.build(today);
        RentAgreement lease = s.rentAgreements.get(0);
        assertEquals(DemoSeed.ALEX, lease.tenantId);
        int started = 0;
        while (!lease.startDate.plusWeeks(started).isAfter(today)) {
            started++;
        }
        int confirmed = 0;
        for (RentPayment p : s.rentPayments) {
            if (p.agreementId == lease.id && p.status == PaymentStatus.CONFIRMED) {
                confirmed++;
            }
        }
        assertEquals(started, confirmed);
    }
}
