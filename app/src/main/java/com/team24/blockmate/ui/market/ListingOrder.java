package com.team24.blockmate.ui.market;

import com.team24.blockmate.data.entity.Listing;

import java.util.Comparator;
import java.util.Map;

/**
 * Market order: items closest to my floor first (the seller is a lift ride away), then newest, then id
 * so the order is fully deterministic. Sorting n listings with this is O(n log n).
 */
public class ListingOrder implements Comparator<Listing> {

    private final int myLevel;
    private final Map<Long, Integer> sellerLevels;

    /**
     * @param myLevel      the viewer's floor (0 for the landlord, who has no unit)
     * @param sellerLevels personId -> floor of that person's unit
     */
    public ListingOrder(int myLevel, Map<Long, Integer> sellerLevels) {
        this.myLevel = myLevel;
        this.sellerLevels = sellerLevels;
    }

    public int distance(Listing listing) {
        Integer level = sellerLevels.get(listing.sellerId);
        return Math.abs((level == null ? 0 : level) - myLevel);
    }

    @Override
    public int compare(Listing a, Listing b) {
        int byDistance = Integer.compare(distance(a), distance(b));
        if (byDistance != 0) {
            return byDistance;
        }
        int byNewest = b.createdOn.compareTo(a.createdOn);
        if (byNewest != 0) {
            return byNewest;
        }
        return Long.compare(a.id, b.id);
    }
}
