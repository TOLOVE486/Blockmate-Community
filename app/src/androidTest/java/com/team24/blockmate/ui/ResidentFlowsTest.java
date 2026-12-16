package com.team24.blockmate.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.team24.blockmate.MainActivity;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.*;
import com.team24.blockmate.data.repo.*;
import com.team24.blockmate.data.seed.DemoSeed;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ResidentFlowsTest {
  @Test
  public void simplifiedTabShowsTwoTransfersForTheLockedDemo() {
    android.content.Context context = ApplicationProvider.getApplicationContext();
    BlockmateRepository repo = RepositoryProvider.get(context);
    repo.resetDemoData(LocalDate.now());
    com.team24.blockmate.engine.SettlementService service =
        new com.team24.blockmate.engine.SettlementService(repo);
    service.addBill(DemoSeed.lateGasBill(LocalDate.now()), java.util.Collections.emptyList());
    service.confirmPayment(3);
    Session.setCurrentPersonId(context, DemoSeed.NOAH);
    try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
      activity.onActivity(a -> a.show(Screen.SETTLE));
      onView(withId(R.id.view_simplified)).perform(scrollTo(), click());
      onView(withId(R.id.transfer_count))
          .check(matches(withText(context.getString(R.string.settle_simplified_count, 2))));
    }
  }

  @Test
  public void openingNoticeMarksOnlyCurrentPersonReadAndRefreshesHome() {
    android.content.Context context = ApplicationProvider.getApplicationContext();
    BlockmateRepository repo = RepositoryProvider.get(context);
    repo.resetDemoData(LocalDate.now());
    Session.setCurrentPersonId(context, DemoSeed.ALEX);
    Notice notice =
        repo.getNotices().stream()
            .filter(n -> !repo.isNoticeRead(n.id, DemoSeed.ALEX))
            .findFirst()
            .get();
    int before = repo.countUnreadNotices(DemoSeed.ALEX);
    boolean miaRead = repo.isNoticeRead(notice.id, DemoSeed.MIA);
    try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
      activity.onActivity(a -> a.show(Screen.NOTICES));
      onView(withText(context.getString(R.string.notices_unread, notice.title)))
          .perform(scrollTo(), click());
      onView(withText(R.string.notices_close)).perform(click());
      assertEquals(before - 1, repo.countUnreadNotices(DemoSeed.ALEX));
      assertEquals(miaRead, repo.isNoticeRead(notice.id, DemoSeed.MIA));
      activity.onActivity(a -> a.show(Screen.HOME));
      onView(withId(R.id.notices_value))
          .check(matches(withText(context.getString(R.string.home_notices_value, before - 1))));
    }
  }

  @Test
  public void tenantCanLogPendingRentAndLandlordSeesConfirmation() {
    android.content.Context context = ApplicationProvider.getApplicationContext();
    BlockmateRepository repo = RepositoryProvider.get(context);
    repo.resetDemoData(LocalDate.now());
    Session.setCurrentPersonId(context, DemoSeed.LUCA);
    RentAgreement lease = repo.getRentAgreementForTenant(DemoSeed.LUCA);
    int before = repo.getRentPayments(lease.id).size();
    try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
      activity.onActivity(a -> a.show(Screen.RENT));
      onView(withText(R.string.rent_log)).perform(scrollTo(), click());
      onView(withHint(R.string.rent_amount)).perform(typeText("12.30"), closeSoftKeyboard());
      onView(withText(R.string.rent_save)).perform(click());
      assertEquals(before + 1, repo.getRentPayments(lease.id).size());
      RentPayment logged =
          repo.getRentPayments(lease.id).stream()
              .filter(
                  p ->
                      p.amountCents == 1230
                          && p.status == com.team24.blockmate.model.PaymentStatus.PENDING)
              .findFirst()
              .get();
      activity.onActivity(
          a -> {
            Session.setCurrentPersonId(a, DemoSeed.LANDLORD);
            a.show(Screen.RENT);
          });
      onView(withText("Noah")).check(matches(isDisplayed()));
      onView(withContentDescription(context.getString(R.string.rent_confirm_payment, logged.id)))
          .perform(scrollTo(), click());
      assertTrue(
          repo.getRentPayments(lease.id).stream()
              .anyMatch(
                  p ->
                      p.id == logged.id
                          && p.status == com.team24.blockmate.model.PaymentStatus.CONFIRMED));
    }
  }
}
