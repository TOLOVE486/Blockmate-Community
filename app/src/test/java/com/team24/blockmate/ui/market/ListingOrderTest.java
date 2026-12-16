package com.team24.blockmate.ui.market;

import static org.junit.Assert.assertEquals;

import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.data.seed.SeedData;
import com.team24.blockmate.model.Availability;
import com.team24.blockmate.model.ItemCondition;
import com.team24.blockmate.model.ListingCategory;

import org.junit.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ListingOrderTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 18);

    private static Listing listing(long id, long seller, int daysAgo) {
        return Listing.of(id, seller, "item " + id, ListingCategory.OTHER, ItemCondition.USED, Availability.NOW,
                100, null, null, TODAY.minusDays(daysAgo));
    }

    private static List<Long> ids(List<Listing> listings) {
        List<Long> out = new ArrayList<>();
        for (Listing l : listings) {
            out.add(l.id);
        }
        return out;
    }

    @Test
    public void closerFloorsComeFirstThenNewest() {
        Map<Long, Integer> levels = new HashMap<>();
        levels.put(1L, 5);   // same floor
        levels.put(2L, 3);   // 2 away
        levels.put(3L, 8);   // 3 away
        levels.put(4L, 6);   // 1 away
        List<Listing> list = new ArrayList<>(Arrays.asList(
                listing(10, 3, 1), listing(11, 2, 1), listing(12, 1, 9), listing(13, 1, 2), listing(14, 4, 5)));

        list.sort(new ListingOrder(5, levels));

        assertEquals(Arrays.asList(13L, 12L, 14L, 11L, 10L), ids(list));
    }

    @Test
    public void floorsAboveAndBelowAtTheSameDistanceTieOnDateThenId() {
        Map<Long, Integer> levels = new HashMap<>();
        levels.put(1L, 4);
        levels.put(2L, 6);
        List<Listing> list = new ArrayList<>(Arrays.asList(listing(21, 2, 3), listing(20, 1, 3)));

        list.sort(new ListingOrder(5, levels));

        assertEquals(Arrays.asList(20L, 21L), ids(list));
    }

    @Test
    public void demoSeedFromUnit508PutsLevel5First() {
        SeedData seed = DemoSeed.build(TODAY);
        Map<Long, Integer> levels = new HashMap<>();
        seed.people.forEach(p -> {
            if (p.unitId != null) {
                levels.put(p.id, (int) (p.unitId / 100));
            }
        });
        List<Listing> list = new ArrayList<>(seed.listings);

        list.sort(new ListingOrder(5, levels));

        // Level 5 (Sam's chair, Alex's bike, Noah's fridge, newest first), then 310 (2 away), then 803 (3 away).
        assertEquals(Arrays.asList(6L, 4L, 2L, 3L, 1L, 5L), ids(list));
    }
}
