package com.team24.blockmate.ui.market;

import androidx.annotation.DrawableRes;

import com.team24.blockmate.R;

/**
 * Local photos for the seeded demo listings, bundled so the app stays offline. Kept in the UI layer
 * rather than as a Listing column so the shared Room schema and data contract do not change.
 */
final class ListingPhotos {

    private static final long STUDY_DESK = 1;
    private static final long OFFICE_CHAIR = 6;

    private ListingPhotos() {
    }

    /** @return the photo for this listing, or 0 if it has none */
    @DrawableRes
    static int forListing(long listingId) {
        if (listingId == STUDY_DESK) return R.drawable.listing_study_desk;
        if (listingId == OFFICE_CHAIR) return R.drawable.listing_office_chair;
        return 0;
    }
}
