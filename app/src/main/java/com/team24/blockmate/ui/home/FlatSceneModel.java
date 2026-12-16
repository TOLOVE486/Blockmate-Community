package com.team24.blockmate.ui.home;

import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.engine.Transfer;
import com.team24.blockmate.model.NoticeKind;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Turns the unit's suggested transfers into one speech bubble per person for the Home living room,
 * and picks where each person stands. Pure Java (no Android), so the rules are unit-tested.
 * O(n·t) for n residents and t transfers; both are tiny.
 */
public final class FlatSceneModel {

    /** Where a figure is drawn: two sofa cushions, two spots behind the sofa, or by the door. */
    public enum Slot { SEAT_1, SEAT_2, STAND_1, STAND_2, DOOR }

    public enum Tone { RED, GREEN, GREY }

    public enum Kind { VIEWER_OWES, VIEWER_IS_OWED, OTHER_OWES, OTHER_GETS, SETTLED }

    /** One figure and its bubble. {@code counterpartId} is 0 when the bubble names nobody. */
    public static final class PersonBubble {
        public final long personId;
        public final String name;
        public final Slot slot;
        public final boolean isViewer;
        public final boolean movedOut;
        public final Kind kind;
        public final long counterpartId;
        public final long cents;
        public final int extraCount;

        PersonBubble(Person p, Slot slot, boolean isViewer, boolean movedOut,
                     Kind kind, long counterpartId, long cents, int extraCount) {
            this.personId = p.id;
            this.name = p.name;
            this.slot = slot;
            this.isViewer = isViewer;
            this.movedOut = movedOut;
            this.kind = kind;
            this.counterpartId = counterpartId;
            this.cents = cents;
            this.extraCount = extraCount;
        }

        public Tone tone() {
            switch (kind) {
                case VIEWER_OWES:
                case OTHER_OWES:
                    return Tone.RED;
                case VIEWER_IS_OWED:
                case OTHER_GETS:
                    return Tone.GREEN;
                default:
                    return Tone.GREY;
            }
        }
    }

    private static final Slot[] HOME_SLOTS = {Slot.SEAT_1, Slot.SEAT_2, Slot.STAND_1, Slot.STAND_2};

    private FlatSceneModel() {
    }

    /**
     * Current residents fill the sofa then the spots behind it, viewer first. A moved-out resident is
     * shown by the door only while they still owe or are owed money; once settled they leave the scene.
     */
    public static List<PersonBubble> build(List<Person> residents, long viewerId,
                                           List<Transfer> transfers, LocalDate today) {
        List<Person> sorted = new ArrayList<>(residents);
        sorted.sort((a, b) -> {
            if ((a.id == viewerId) != (b.id == viewerId)) return a.id == viewerId ? -1 : 1;
            return Long.compare(a.id, b.id);
        });
        List<PersonBubble> result = new ArrayList<>();
        int home = 0;
        boolean doorTaken = false;
        for (Person p : sorted) {
            boolean living = (p.moveIn == null || !p.moveIn.isAfter(today))
                    && (p.moveOut == null || !p.moveOut.isBefore(today));
            Slot slot;
            if (living) {
                if (home >= HOME_SLOTS.length) continue;
                slot = HOME_SLOTS[home++];
            } else {
                if (doorTaken || !involved(p.id, transfers)) continue;
                slot = Slot.DOOR;
                doorTaken = true;
            }
            result.add(bubble(p, slot, p.id == viewerId, !living, transfers));
        }
        return result;
    }

    private static boolean involved(long id, List<Transfer> transfers) {
        for (Transfer t : transfers) if (t.fromId == id || t.toId == id) return true;
        return false;
    }

    private static PersonBubble bubble(Person p, Slot slot, boolean viewer, boolean movedOut,
                                       List<Transfer> transfers) {
        Transfer largestOut = null, largestIn = null;
        int outCount = 0, inCount = 0;
        long incoming = 0;
        for (Transfer t : transfers) {
            if (t.fromId == p.id) {
                outCount++;
                if (largestOut == null || t.cents > largestOut.cents) largestOut = t;
            } else if (t.toId == p.id) {
                inCount++;
                incoming += t.cents;
                if (largestIn == null || t.cents > largestIn.cents) largestIn = t;
            }
        }
        if (largestOut != null) {
            return new PersonBubble(p, slot, viewer, movedOut, viewer ? Kind.VIEWER_OWES : Kind.OTHER_OWES,
                    largestOut.toId, largestOut.cents, outCount - 1);
        }
        if (largestIn != null) {
            return viewer
                    ? new PersonBubble(p, slot, true, movedOut, Kind.VIEWER_IS_OWED,
                    largestIn.fromId, largestIn.cents, inCount - 1)
                    : new PersonBubble(p, slot, false, movedOut, Kind.OTHER_GETS, 0, incoming, 0);
        }
        return new PersonBubble(p, slot, viewer, movedOut, Kind.SETTLED, 0, 0, 0);
    }

    /** The earliest notice from today on, preferring events; null if nothing is upcoming. */
    public static Notice nextEvent(List<Notice> notices, LocalDate today) {
        Notice bestEvent = null, bestAny = null;
        for (Notice n : notices) {
            if (n.date == null || n.date.isBefore(today)) continue;
            if (bestAny == null || n.date.isBefore(bestAny.date)) bestAny = n;
            if (n.kind == NoticeKind.EVENT && (bestEvent == null || n.date.isBefore(bestEvent.date))) bestEvent = n;
        }
        return bestEvent != null ? bestEvent : bestAny;
    }

    public static boolean isPizza(Notice n) {
        return n != null && n.title != null
                && (n.title.toLowerCase(Locale.ROOT).contains("pizza") || n.title.contains("披萨"));
    }

    /** Upcoming notices other than {@code main}, soonest first, at most {@code max}. */
    public static List<Notice> otherUpcoming(List<Notice> notices, Notice main, LocalDate today, int max) {
        List<Notice> rest = new ArrayList<>();
        for (Notice n : notices) {
            if (n != main && n.date != null && !n.date.isBefore(today)) rest.add(n);
        }
        Collections.sort(rest, (a, b) -> a.date.compareTo(b.date));
        return rest.size() > max ? rest.subList(0, max) : rest;
    }
}
