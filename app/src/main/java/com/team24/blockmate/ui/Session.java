package com.team24.blockmate.ui;

import android.content.Context;
import android.content.SharedPreferences;

import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.data.seed.DemoSeed;

import java.util.Locale;

/**
 * Who is using the app right now ("Viewing as"). There is no login: one device demonstrates
 * several people, so the chosen personId is simply kept in SharedPreferences.
 */
public final class Session {

    private static final String PREFS = "session";
    private static final String KEY_PERSON = "personId";

    private Session() {
    }

    public static long currentPersonId(Context context) {
        return prefs(context).getLong(KEY_PERSON, DemoSeed.ALEX);
    }

    public static void setCurrentPersonId(Context context, long personId) {
        prefs(context).edit().putLong(KEY_PERSON, personId).apply();
    }

    /** The current person, falling back to Alex if the saved id no longer exists. */
    public static Person currentPerson(Context context) {
        BlockmateRepository repo = RepositoryProvider.get(context);
        Person person = repo.getPerson(currentPersonId(context));
        return person != null ? person : repo.getPerson(DemoSeed.ALEX);
    }

    /** The language the UI is showing, e.g. "en" or "zh". */
    public static String uiLanguage(Context context) {
        return uiLocale(context).getLanguage();
    }

    public static Locale uiLocale(Context context) {
        return context.getResources().getConfiguration().getLocales().get(0);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
