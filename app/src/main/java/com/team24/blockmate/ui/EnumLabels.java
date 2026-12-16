package com.team24.blockmate.ui;

import android.annotation.SuppressLint;
import android.content.Context;

/**
 * Shows an enum value in the current language. Strings are named {@code <prefix>_<ENUM_NAME>}
 * (e.g. category_DESK) in values/strings.xml and values-zh/strings.xml, so no translation service is needed.
 */
public final class EnumLabels {

    private EnumLabels() {
    }

    // getIdentifier is discouraged for speed, but these lists are a few dozen rows and the naming rule
    // keeps every enum and both languages in one obvious place.
    @SuppressLint("DiscouragedApi")
    public static String get(Context context, String prefix, Enum<?> value) {
        int id = context.getResources().getIdentifier(prefix + "_" + value.name(), "string",
                context.getPackageName());
        return id == 0 ? value.name() : context.getString(id);
    }
}
