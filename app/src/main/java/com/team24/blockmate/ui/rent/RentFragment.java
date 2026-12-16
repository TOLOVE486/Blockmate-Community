package com.team24.blockmate.ui.rent;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.*;
import com.team24.blockmate.data.repo.*;
import com.team24.blockmate.engine.*;
import com.team24.blockmate.model.PaymentStatus;
import com.team24.blockmate.ui.EnumLabels;
import com.team24.blockmate.ui.Session;
import com.team24.blockmate.ui.bills.BillAmountParser;
import com.team24.blockmate.util.Dates;
import java.time.LocalDate;
import java.util.*;

/** Leases are visible only to their tenant and landlord; rent never enters the unit ledger. */
public class RentFragment extends Fragment {
  private LinearLayout content;
  private BlockmateRepository repo;
  private RentService service;
  private long viewer;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
    ScrollView scroll = new ScrollView(requireContext());
    scroll.setFillViewport(true);
    content = column();
    content.setPadding(dp(20), dp(12), dp(20), dp(20));
    scroll.addView(content);
    return scroll;
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
    repo = RepositoryProvider.get(requireContext());
    service = new RentService(repo);
  }

  @Override
  public void onResume() {
    super.onResume();
    if (content != null) refresh();
  }

  private void refresh() {
    viewer = Session.currentPersonId(requireContext());
    content.removeAllViews();
    List<RentAgreement> leases = new ArrayList<>();
    Map<Long, RentStatus> statuses = new HashMap<>();
    for (RentAgreement a : repo.getAllRentAgreements()) {
      if (a.tenantId == viewer || a.landlordId == viewer) {
        leases.add(a);
        statuses.put(a.id, RentCalculator.statusOn(a, repo.getRentPayments(a.id), LocalDate.now()));
      }
    }
    leases.sort(
        Comparator.comparing((RentAgreement a) -> statuses.get(a.id).arrearsCents == 0)
            .thenComparing(
                a -> statuses.get(a.id).nextDue, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparingLong(a -> a.tenantId));
    if (leases.isEmpty()) content.addView(text(getString(R.string.rent_no_lease), 18));
    for (RentAgreement a : leases) showLease(a, statuses.get(a.id));
  }

  private void showLease(RentAgreement a, RentStatus status) {
    LinearLayout card = column();
    card.setPadding(dp(12), dp(12), dp(12), dp(20));
    Person tenant = repo.getPerson(a.tenantId);
    card.addView(text(tenant.name, 22));
    card.addView(text(EnumLabels.get(requireContext(), "rent_state", status.state), 18));
    card.addView(text(getString(R.string.rent_paid_to, date(status.paidUpTo)), 16));
    if (status.nextDue != null)
      card.addView(text(getString(R.string.rent_next_due, date(status.nextDue)), 16));
    if (status.arrearsCents > 0) {
      TextView arrears =
          text(
              getString(R.string.rent_arrears, money(status.arrearsCents), status.daysOverdue), 16);
      arrears.setTextColor(ContextCompat.getColor(requireContext(), R.color.rust));
      card.addView(arrears);
    }
    card.addView(text(getString(R.string.rent_pending, money(status.pendingCents)), 16));
    if (status.creditCents > 0)
      card.addView(text(getString(R.string.rent_credit, money(status.creditCents)), 16));
    if (viewer == a.tenantId) {
      MaterialButton log = button(R.string.rent_log);
      log.setOnClickListener(v -> paymentForm(a));
      card.addView(log);
    }
    card.addView(text(getString(R.string.rent_history), 18));
    List<RentPayment> payments = repo.getRentPayments(a.id);
    if (payments.isEmpty()) card.addView(text(getString(R.string.rent_no_payments), 14));
    for (RentPayment p : payments) {
      card.addView(
          text(
              getString(
                  R.string.rent_payment_row,
                  date(p.paidOn),
                  money(p.amountCents),
                  EnumLabels.get(requireContext(), "rent_payment", p.status)),
              15));
      if (p.reference != null && !p.reference.isEmpty()) card.addView(text(p.reference, 14));
      if (viewer == a.landlordId && p.status == PaymentStatus.PENDING) {
        LinearLayout actions = new LinearLayout(requireContext());
        MaterialButton confirm = button(R.string.rent_confirm),
            reject = button(R.string.rent_reject);
        confirm.setContentDescription(getString(R.string.rent_confirm_payment, p.id));
        reject.setContentDescription(getString(R.string.rent_reject_payment, p.id));
        confirm.setOnClickListener(v -> respond(a, p, true));
        reject.setOnClickListener(v -> respond(a, p, false));
        actions.addView(confirm);
        actions.addView(reject);
        card.addView(actions);
      }
    }
    content.addView(card);
  }

  private void respond(RentAgreement a, RentPayment p, boolean confirm) {
    try {
      service.respond(Session.currentPersonId(requireContext()), a.id, p.id, confirm);
      refresh();
    } catch (IllegalArgumentException e) {
      Toast.makeText(requireContext(), R.string.rent_action_error, Toast.LENGTH_LONG).show();
    }
  }

  private void paymentForm(RentAgreement a) {
    LinearLayout form = column();
    form.setPadding(dp(20), dp(8), dp(20), 0);
    EditText amount =
        input(
            R.string.rent_amount,
            android.text.InputType.TYPE_CLASS_NUMBER
                | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
    EditText date =
        input(
            R.string.rent_date,
            android.text.InputType.TYPE_CLASS_DATETIME
                | android.text.InputType.TYPE_DATETIME_VARIATION_DATE);
    date.setText(LocalDate.now().toString());
    EditText reference = input(R.string.rent_reference, android.text.InputType.TYPE_CLASS_TEXT);
    form.addView(amount);
    form.addView(date);
    form.addView(reference);
    androidx.appcompat.app.AlertDialog dialog =
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.rent_log)
            .setView(form)
            .setNegativeButton(R.string.rent_cancel, null)
            .setPositiveButton(R.string.rent_save, null)
            .create();
    dialog.setOnShowListener(
        ignore ->
            dialog
                .getButton(-1)
                .setOnClickListener(
                    v -> {
                      try {
                        service.record(
                            Session.currentPersonId(requireContext()),
                            a.id,
                            BillAmountParser.parseCents(amount.getText().toString()),
                            LocalDate.parse(date.getText().toString().trim()),
                            reference.getText().toString());
                        dialog.dismiss();
                        refresh();
                      } catch (IllegalArgumentException | java.time.DateTimeException e) {
                        amount.setError(getString(R.string.rent_error));
                      }
                    }));
    dialog.show();
  }

  private EditText input(int hint, int type) {
    EditText v = new EditText(requireContext());
    v.setHint(hint);
    v.setInputType(type);
    return v;
  }

  private MaterialButton button(int label) {
    MaterialButton b = new MaterialButton(requireContext());
    b.setText(label);
    return b;
  }

  private LinearLayout column() {
    LinearLayout l = new LinearLayout(requireContext());
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  private TextView text(String s, int size) {
    TextView t = new TextView(requireContext());
    t.setText(s);
    t.setTextSize(size);
    t.setPadding(0, dp(5), 0, dp(5));
    t.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink));
    return t;
  }

  private int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  private String date(LocalDate d) {
    return Dates.format(d, Session.uiLocale(requireContext()));
  }

  private String money(long cents) {
    return com.team24.blockmate.util.Money.format(cents);
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    content = null;
  }
}
