package com.team24.blockmate.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.team24.blockmate.MainActivity;
import com.team24.blockmate.R;
import com.team24.blockmate.data.seed.DemoSeed;
import org.junit.Test;
import org.junit.runner.RunWith;

/** The toolbar back arrow follows the same order as system Back and is hidden on the first screen. */
@RunWith(AndroidJUnit4.class)
public class BackArrowTest {
  @Test
  public void arrowWalksBackToTheBuilding() {
    Context context = ApplicationProvider.getApplicationContext();
    Session.setCurrentPersonId(context, DemoSeed.ALEX);
    try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
      final String[] back = new String[1];
      activity.onActivity(a -> back[0] = a.getString(R.string.nav_back));
      onView(withContentDescription(back[0])).check(doesNotExist());

      onView(withId(R.id.enter)).perform(click());
      onView(withId(R.id.nav_market)).perform(click());
      onView(withContentDescription(back[0])).perform(click());
      onView(withId(R.id.open_settle)).check(matches(isDisplayed()));
      onView(withContentDescription(back[0])).perform(click());
      onView(withId(R.id.building_view)).check(matches(isDisplayed()));
      onView(withContentDescription(back[0])).check(doesNotExist());
    }
  }
}
