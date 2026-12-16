package com.team24.blockmate.ui;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.assertEquals;

import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.team24.blockmate.MainActivity;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.engine.SettlementService;
import com.team24.blockmate.model.PaymentStatus;
import com.team24.blockmate.ui.settle.SettleRows;
import com.team24.blockmate.util.Money;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Test;
import org.junit.runner.RunWith;

/** "I've paid" records one pending payment, the receiver can reject it, and Settle up leads back Home. */
@RunWith(AndroidJUnit4.class)
public class SettleNavigationTest {
  @Test
  public void paidOnceThenBackToHome() {
    Context context = ApplicationProvider.getApplicationContext();
    BlockmateRepository repo = RepositoryProvider.get(context);
    repo.resetDemoData(LocalDate.now());
    Session.setCurrentPersonId(context, DemoSeed.ALEX);
    int before = pending(repo).size();
    SettleRows.Debt mine =
        SettleRows.pairwise(new SettlementService(repo).pairwise(DemoSeed.UNIT_508)).stream()
            .filter(d -> d.fromId == DemoSeed.ALEX)
            .findFirst()
            .get();
    try (ActivityScenario<MainActivity> activity = ActivityScenario.launch(MainActivity.class)) {
      onView(withId(R.id.enter)).perform(click());
      onView(withId(R.id.open_settle)).perform(scrollTo(), click());

      // Alex pays more than one flatmate in the seed, so pick the button beside one debt row.
      final String[] line = new String[1];
      activity.onActivity(
          a ->
              line[0] =
                  a.getString(
                      R.string.settle_debt_line,
                      repo.getPerson(mine.fromId).name,
                      repo.getPerson(mine.toId).name,
                      Money.format(mine.cents)));
      onView(allOf(withText(R.string.settle_paid), hasSibling(withText(line[0]))))
          .perform(scrollTo(), click());
      assertEquals(before + 1, pending(repo).size());
      onView(allOf(withText(R.string.settle_already_pending), hasSibling(withText(line[0]))))
          .check(matches(isNotEnabled()));

      onView(withId(R.id.back_home)).perform(scrollTo(), click());
      onView(withId(R.id.open_settle)).check(matches(isDisplayed()));
    }
    // The receiver can still reject it; rejecting never touches the ledger.
    Payment recorded =
        pending(repo).stream()
            .filter(p -> p.fromId == mine.fromId && p.toId == mine.toId && p.amountCents == mine.cents)
            .findFirst()
            .get();
    int ledgerSize = repo.getLedgerForUnit(DemoSeed.UNIT_508).size();
    new SettlementService(repo).rejectPayment(recorded.id);
    assertEquals(PaymentStatus.REJECTED, repo.getPayment(recorded.id).status);
    assertEquals(ledgerSize, repo.getLedgerForUnit(DemoSeed.UNIT_508).size());
    repo.resetDemoData(LocalDate.now());
  }

  private static List<Payment> pending(BlockmateRepository repo) {
    return repo.getPaymentsForUnit(DemoSeed.UNIT_508).stream()
        .filter(p -> p.status == PaymentStatus.PENDING)
        .collect(Collectors.toList());
  }
}
