package com.team24.blockmate.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ListingStatusTest {

    @Test
    public void allowedTransitions() throws InvalidStateTransitionException {
        assertEquals(ListingStatus.RESERVED, ListingStatus.AVAILABLE.transitionTo(ListingStatus.RESERVED));
        assertEquals(ListingStatus.AVAILABLE, ListingStatus.RESERVED.transitionTo(ListingStatus.AVAILABLE));
        assertEquals(ListingStatus.SOLD, ListingStatus.RESERVED.transitionTo(ListingStatus.SOLD));
    }

    @Test(expected = InvalidStateTransitionException.class)
    public void soldIsFinal() throws InvalidStateTransitionException {
        ListingStatus.SOLD.transitionTo(ListingStatus.AVAILABLE);
    }

    @Test
    public void cannotSellWithoutReservingFirst() {
        assertFalse(ListingStatus.AVAILABLE.canTransitionTo(ListingStatus.SOLD));
        assertTrue(ListingStatus.RESERVED.canTransitionTo(ListingStatus.SOLD));
    }

    @Test
    public void exceptionNamesBothStatuses() {
        try {
            ListingStatus.SOLD.transitionTo(ListingStatus.RESERVED);
        } catch (InvalidStateTransitionException e) {
            assertEquals(ListingStatus.SOLD, e.getFrom());
            assertEquals(ListingStatus.RESERVED, e.getTo());
            assertTrue(e.getMessage().contains("SOLD"));
        }
    }
}
