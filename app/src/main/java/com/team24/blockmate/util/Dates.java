package com.team24.blockmate.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

/** Date display. The locale is passed in because the app language can differ from the device default. */
public final class Dates {

    private Dates() {
    }

    /** e.g. "17 Oct 2026" in English, "2026年10月17日" in Chinese. */
    public static String format(LocalDate date, Locale locale) {
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date);
    }
}
