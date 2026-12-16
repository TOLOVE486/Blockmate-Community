package com.team24.blockmate.ui.market;

import android.content.Context;

import androidx.annotation.Nullable;

import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.ui.EnumLabels;
import com.team24.blockmate.ui.Session;

/** Display text shared by the market list and the listing sheet. */
final class ListingText {

    private ListingText() {
    }

    /** "Desk · Used · Available now", in the current language. */
    static String details(Context c, Listing l) {
        return EnumLabels.get(c, "category", l.category) + " · "
                + EnumLabels.get(c, "condition", l.condition) + " · "
                + EnumLabels.get(c, "availability", l.availability);
    }

    static String distance(Context c, int floors) {
        return floors == 0
                ? c.getString(R.string.market_same_floor)
                : c.getResources().getQuantityString(R.plurals.market_floors_away, floors, floors);
    }

    /**
     * "Written in Chinese" when the free-text note is in a different language from the UI, so a reader
     * knows why it is not translated. Null when there is no note or it already matches.
     */
    @Nullable
    static String writtenIn(Context c, Listing l) {
        if (l.note == null || l.noteLanguage == null || l.noteLanguage.equals(Session.uiLanguage(c))) {
            return null;
        }
        String language = c.getString("zh".equals(l.noteLanguage) ? R.string.lang_name_zh : R.string.lang_name_en);
        return c.getString(R.string.market_written_in, language);
    }
}
