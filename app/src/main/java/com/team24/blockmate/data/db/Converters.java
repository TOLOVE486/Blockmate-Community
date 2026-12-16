package com.team24.blockmate.data.db;

import androidx.room.TypeConverter;

import java.time.LocalDate;

/** Dates are stored as epoch days (a long). Enums are stored by name by Room itself. */
public final class Converters {

    private Converters() {
    }

    @TypeConverter
    public static Long fromDate(LocalDate date) {
        return date == null ? null : date.toEpochDay();
    }

    @TypeConverter
    public static LocalDate toDate(Long epochDay) {
        return epochDay == null ? null : LocalDate.ofEpochDay(epochDay);
    }
}
