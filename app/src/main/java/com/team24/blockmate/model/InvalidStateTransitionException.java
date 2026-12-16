package com.team24.blockmate.model;

/** Thrown when a listing is asked to move to a status its current status does not allow. */
public class InvalidStateTransitionException extends Exception {

    private static final long serialVersionUID = 1L;

    private final ListingStatus from;
    private final ListingStatus to;

    public InvalidStateTransitionException(ListingStatus from, ListingStatus to) {
        super("Cannot change a listing from " + from + " to " + to);
        this.from = from;
        this.to = to;
    }

    public ListingStatus getFrom() {
        return from;
    }

    public ListingStatus getTo() {
        return to;
    }
}
