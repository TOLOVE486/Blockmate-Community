package com.team24.blockmate.model;

import java.time.LocalDate;
import java.util.List;

/**
 * Who lived in one unit on a given day. The billing engine only sees residents through this interface.
 * All dates are inclusive; returned lists are sorted by person id (needed for deterministic rounding).
 */
public interface UnitTimeline {

    /** People whose residency (move-in to move-out) covers the day. Absences are ignored. */
    List<Long> inResidencyOn(LocalDate day);

    /** People in residency on the day who have not registered an absence covering it. */
    List<Long> presentOn(LocalDate day);
}
