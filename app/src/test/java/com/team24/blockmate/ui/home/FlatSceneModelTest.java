package com.team24.blockmate.ui.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.FakeRepository;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.engine.EngineLedgerBootstrap;
import com.team24.blockmate.engine.SettlementService;
import com.team24.blockmate.engine.Transfer;
import com.team24.blockmate.ui.home.FlatSceneModel.Kind;
import com.team24.blockmate.ui.home.FlatSceneModel.PersonBubble;
import com.team24.blockmate.ui.home.FlatSceneModel.Slot;
import com.team24.blockmate.ui.home.FlatSceneModel.Tone;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class FlatSceneModelTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 18);

    private static Person living(long id, String name) {
        return Person.resident(id, name, 508, TODAY.minusDays(100), null, false, "en");
    }

    private static Person movedOut(long id, String name) {
        return Person.resident(id, name, 508, TODAY.minusDays(100), TODAY.minusDays(30), false, "en");
    }

    private static PersonBubble of(List<PersonBubble> bubbles, long id) {
        for (PersonBubble b : bubbles) if (b.personId == id) return b;
        return null;
    }

    @Test
    public void viewerWhoPaysSeesTheirDebtInRed() {
        List<PersonBubble> b = FlatSceneModel.build(Arrays.asList(living(1, "A"), living(2, "B")), 1,
                Collections.singletonList(new Transfer(1, 2, 6934)), TODAY);
        PersonBubble me = of(b, 1);
        assertEquals(Kind.VIEWER_OWES, me.kind);
        assertEquals(Tone.RED, me.tone());
        assertEquals(2, me.counterpartId);
        assertEquals(6934, me.cents);
        assertEquals(Kind.OTHER_GETS, of(b, 2).kind);
    }

    @Test
    public void viewerWhoIsOwedSeesTheLargestPayerAndHowManyMore() {
        List<PersonBubble> b = FlatSceneModel.build(
                Arrays.asList(living(1, "A"), living(2, "B"), living(3, "C")), 1,
                Arrays.asList(new Transfer(2, 1, 500), new Transfer(3, 1, 900)), TODAY);
        PersonBubble me = of(b, 1);
        assertEquals(Kind.VIEWER_IS_OWED, me.kind);
        assertEquals(Tone.GREEN, me.tone());
        assertEquals(3, me.counterpartId);
        assertEquals(900, me.cents);
        assertEquals(1, me.extraCount);
    }

    @Test
    public void otherWhoReceivesGetsTheSumOfIncoming() {
        List<PersonBubble> b = FlatSceneModel.build(
                Arrays.asList(living(1, "A"), living(2, "B"), living(3, "C")), 3,
                Arrays.asList(new Transfer(2, 1, 500), new Transfer(3, 1, 900)), TODAY);
        assertEquals(Kind.OTHER_GETS, of(b, 1).kind);
        assertEquals(1400, of(b, 1).cents);
    }

    @Test
    public void personWithNoTransfersIsSettled() {
        List<PersonBubble> b = FlatSceneModel.build(Collections.singletonList(living(1, "A")), 1,
                Collections.emptyList(), TODAY);
        assertEquals(Kind.SETTLED, b.get(0).kind);
        assertEquals(Tone.GREY, b.get(0).tone());
    }

    @Test
    public void movedOutGoesToTheDoorOnlyWhileTheyHaveABalance() {
        List<Person> people = Arrays.asList(living(1, "A"), movedOut(2, "B"));
        List<PersonBubble> owing = FlatSceneModel.build(people, 1,
                Collections.singletonList(new Transfer(2, 1, 100)), TODAY);
        assertEquals(Slot.DOOR, of(owing, 2).slot);
        assertTrue(of(owing, 2).movedOut);
        List<PersonBubble> settled = FlatSceneModel.build(people, 1, Collections.emptyList(), TODAY);
        assertEquals(1, settled.size());
    }

    @Test
    public void viewerTakesTheFirstSeatThenOthersByIdThenStanding() {
        List<PersonBubble> b = FlatSceneModel.build(
                Arrays.asList(living(1, "A"), living(2, "B"), living(3, "C"), living(4, "D"), living(5, "E")),
                3, Collections.emptyList(), TODAY);
        assertEquals(Slot.SEAT_1, of(b, 3).slot);
        assertEquals(Slot.SEAT_2, of(b, 1).slot);
        assertEquals(Slot.STAND_1, of(b, 2).slot);
        assertEquals(Slot.STAND_2, of(b, 4).slot);
        assertEquals(4, b.size());
    }

    @Test
    public void demoStateShowsNoahAtTheDoorOwingAlexAndLucaSettled() {
        FakeRepository repo = new FakeRepository(TODAY, new EngineLedgerBootstrap());
        SettlementService service = new SettlementService(repo, TODAY);
        service.addBill(DemoSeed.lateGasBill(TODAY), Collections.emptyList());
        service.confirmPayment(3);
        List<PersonBubble> b = FlatSceneModel.build(repo.getResidentsOfUnit(DemoSeed.UNIT_508), DemoSeed.ALEX,
                service.simplified(DemoSeed.UNIT_508), TODAY);
        PersonBubble noah = of(b, DemoSeed.NOAH);
        assertEquals(Slot.DOOR, noah.slot);
        assertEquals(Kind.OTHER_OWES, noah.kind);
        assertEquals(DemoSeed.ALEX, noah.counterpartId);
        assertEquals(10710, noah.cents);
        assertEquals(1, noah.extraCount);
        assertEquals(Kind.SETTLED, of(b, DemoSeed.LUCA).kind);
        assertEquals(Kind.VIEWER_IS_OWED, of(b, DemoSeed.ALEX).kind);
        assertEquals(Kind.OTHER_GETS, of(b, DemoSeed.MIA).kind);
        assertEquals(3714, of(b, DemoSeed.MIA).cents);
    }

    @Test
    public void nextEventIsTheSeededPizzaNightOnTheComingFriday() {
        FakeRepository repo = new FakeRepository(TODAY, new EngineLedgerBootstrap());
        Notice next = FlatSceneModel.nextEvent(repo.getNotices(), TODAY);
        assertTrue(FlatSceneModel.isPizza(next));
        assertEquals(DayOfWeek.FRIDAY, next.date.getDayOfWeek());
        assertTrue(next.date.isAfter(TODAY));
        assertFalse(FlatSceneModel.isPizza(Notice.of(9, 1, "Fire alarm test", "", "", TODAY, null)));
    }
}
