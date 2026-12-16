package com.team24.blockmate.ui;

import static androidx.test.espresso.Espresso.*;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.*;

import android.os.SystemClock;
import android.view.View;
import android.widget.TableLayout;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.team24.blockmate.MainActivity;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.*;
import com.team24.blockmate.data.repo.*;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.engine.SettlementService;
import com.team24.blockmate.model.*;
import java.time.LocalDate;
import java.util.*;
import org.hamcrest.Matcher;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Exercise the eight-step offline demo across multiple screens. */
@RunWith(AndroidJUnit4.class)
public class DeliveryWalkthroughTest {
  @Test
  public void eightStepDemoAndChineseMarket() {
    android.content.Context context = ApplicationProvider.getApplicationContext();
    BlockmateRepository repo = RepositoryProvider.get(context);
    repo.resetDemoData(LocalDate.now());
    Session.setCurrentPersonId(context, DemoSeed.ALEX);
    try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
      onView(withId(R.id.building_view)).check(matches(isDisplayed()));
      onView(withId(R.id.enter)).perform(click());
      onView(withId(R.id.open_settle)).check(matches(isDisplayed()));

      onView(withId(R.id.nav_bills)).perform(click());
      List<BillRecord> bills = repo.getBillsForUnit(DemoSeed.UNIT_508);
      int electricity = 0;
      while (bills.get(electricity).category != BillCategory.ELECTRICITY) electricity++;
      onView(withId(R.id.list)).perform(openRow(electricity));
      // Bottom sheets are separate dialog windows; wait for that root rather than racing its focus.
      onView(withText(R.string.bills_breakdown_title))
          .inRoot(isDialog())
          .perform(scrollTo())
          .check(matches(isDisplayed()));
      onView(withId(R.id.split_table))
          .inRoot(isDialog())
          .check(
              (view, error) -> {
                if (error != null) throw error;
                assertTrue(((TableLayout) view).getChildCount() >= 3);
              });
      androidx.test.espresso.Espresso.pressBack();

      onView(withId(R.id.nav_home)).perform(click());
      demoMenu(context, R.string.demo_add_late_gas);
      assertTrue(
          repo.getBillsForUnit(DemoSeed.UNIT_508).stream()
              .anyMatch(b -> "Gas, arrived late".equals(b.note)));
      onView(withId(R.id.open_settle)).perform(scrollTo(), click());

      switchPerson(activity, repo, DemoSeed.MIA);
      onView(withId(R.id.enter)).perform(click());
      onView(withId(R.id.open_settle)).perform(scrollTo(), click());
      onView(withText(R.string.settle_confirm)).perform(scrollTo(), click());
      assertEquals(PaymentStatus.CONFIRMED, repo.getPayment(3).status);
      onView(withId(R.id.view_simplified)).perform(scrollTo(), click());
      activity.onActivity(
          a -> {
            android.widget.TextView count = a.findViewById(R.id.transfer_count);
            assertEquals(
                a.getString(R.string.settle_simplified_count, 2), count.getText().toString());
          });
      assertEquals(2, new SettlementService(repo).simplified(DemoSeed.UNIT_508).size());

      switchPerson(activity, repo, DemoSeed.LANDLORD);
      onView(withId(R.id.enter)).perform(click());
      onView(withText("Noah")).check(matches(isDisplayed()));
      RentAgreement lease = repo.getRentAgreementForTenant(DemoSeed.LUCA);
      RentPayment pending =
          repo.getRentPayments(lease.id).stream()
              .filter(p -> p.status == PaymentStatus.PENDING)
              .findFirst()
              .get();
      final String[] confirmLabel = new String[1];
      activity.onActivity(
          a -> confirmLabel[0] = a.getString(R.string.rent_confirm_payment, pending.id));
      onView(withContentDescription(confirmLabel[0])).perform(scrollTo(), click());
      assertTrue(
          repo.getRentPayments(lease.id).stream()
              .anyMatch(p -> p.id == pending.id && p.status == PaymentStatus.CONFIRMED));

      switchPerson(activity, repo, DemoSeed.ALEX);
      onView(withId(R.id.enter)).perform(click());
      activity.onActivity(a -> assertEquals("zh", Session.uiLanguage(a)));
      onView(withId(R.id.nav_market)).perform(click());
      Listing sold =
          repo.getListings().stream()
              .filter(l -> l.status == ListingStatus.SOLD && l.sellerId == DemoSeed.CHEN)
              .findFirst()
              .get();
      // Scroll via RecyclerView itself; no extra Espresso-contrib dependency is needed.
      onView(withId(R.id.list)).perform(openListing(sold.id, repo));
      onView(withId(R.id.reserve)).inRoot(isDialog()).perform(click());
      assertEquals(ListingStatus.SOLD, repo.getListing(sold.id).status);
      androidx.test.espresso.Espresso.pressBack();
      onView(withId(R.id.nav_home)).perform(click());
      demoMenu(context, R.string.demo_reset);
      assertFalse(
          repo.getBillsForUnit(DemoSeed.UNIT_508).stream()
              .anyMatch(b -> "Gas, arrived late".equals(b.note)));
      assertEquals(PaymentStatus.PENDING, repo.getPayment(3).status);
    }
  }

  private static void switchPerson(
      ActivityScenario<MainActivity> activity, BlockmateRepository repo, long id) {
    onView(withId(R.id.identity_spinner)).perform(click());
    onData(is(repo.getPerson(id).name)).perform(click());
    // A language change recreates the activity, and a snackbar from the previous screen
    // (e.g. "Late gas bill added") can still cover "Open my home" for about two seconds.
    // Espresso does not wait for either, so its next tap could miss the button.
    String expected = repo.getPerson(id).language;
    long deadline = SystemClock.uptimeMillis() + 10_000;
    while (true) {
      onIdle();
      final String[] language = new String[1];
      final boolean[] snackbar = new boolean[1];
      try {
        activity.onActivity(
            a -> {
              language[0] = Session.uiLanguage(a);
              View bar = a.findViewById(com.google.android.material.R.id.snackbar_text);
              snackbar[0] = bar != null && bar.isShown();
            });
      } catch (RuntimeException recreating) {
        // No resumed activity between destroy and recreate; poll again.
      }
      if (expected.equals(language[0]) && !snackbar[0]) break;
      if (SystemClock.uptimeMillis() > deadline) fail("Identity switch to " + id + " never settled");
      SystemClock.sleep(100);
    }
    onView(withId(R.id.building_view)).check(matches(isDisplayed()));
  }

  private static void demoMenu(android.content.Context context, int action) {
    openActionBarOverflowOrOptionsMenu(context);
    onView(withText(R.string.menu_demo_tools)).perform(click());
    onView(withText(action)).perform(click());
  }

  private static ViewAction openRow(int position) {
    return new ViewAction() {
      @Override
      public Matcher<View> getConstraints() {
        return isAssignableFrom(RecyclerView.class);
      }

      @Override
      public String getDescription() {
        return "open the selected demo row";
      }

      @Override
      public void perform(UiController ui, View view) {
        RecyclerView list = (RecyclerView) view;
        list.scrollToPosition(position);
        ui.loopMainThreadUntilIdle();
        RecyclerView.ViewHolder row = list.findViewHolderForAdapterPosition(position);
        if (row == null) throw new AssertionError("Demo row was not laid out");
        row.itemView.performClick();
        ui.loopMainThreadUntilIdle();
      }
    };
  }

  private static ViewAction openListing(long id, BlockmateRepository repo) {
    Map<Long, Integer> floors = new HashMap<>();
    for (Person p : repo.getAllPeople())
      if (p.unitId != null) floors.put(p.id, repo.getUnit(p.unitId).level);
    List<Listing> sorted = repo.getListings();
    sorted.sort(new com.team24.blockmate.ui.market.ListingOrder(5, floors));
    for (int i = 0; i < sorted.size(); i++) if (sorted.get(i).id == id) return openRow(i);
    throw new AssertionError("Sold demo listing missing");
  }
}
