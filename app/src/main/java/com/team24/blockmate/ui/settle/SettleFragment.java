package com.team24.blockmate.ui.settle;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Payment;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.FragmentSettleBinding;
import com.team24.blockmate.engine.SettlementService;
import com.team24.blockmate.engine.Transfer;
import com.team24.blockmate.ui.Navigator;
import com.team24.blockmate.ui.Screen;
import com.team24.blockmate.ui.Session;
import com.team24.blockmate.util.Money;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Shows each unit's debts and only allows the receiver to confirm an external payment. */
public final class SettleFragment extends Fragment {
    private FragmentSettleBinding binding;
    private BlockmateRepository repo;
    private SettlementService settlement;
    private long unitId;
    private long myId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        binding = FragmentSettleBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        repo = RepositoryProvider.get(requireContext());
        settlement = new SettlementService(repo);
        binding.viewToggle.check(R.id.view_pairwise);
        // Suggestions reuse the existing payment registration and confirmation flow.
        binding.viewSimplified.setEnabled(true);
        binding.simplifiedNote.setVisibility(View.GONE);
        binding.viewToggle.addOnButtonCheckedListener((group, id, checked) -> {
            if (checked) refresh();
        });
        // Settle up is not a bottom-nav tab, so give an explicit way out besides Back.
        binding.backHome.setOnClickListener(v -> goHome());
        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && settlement != null) refresh();
    }

    private void refresh() {
        Person me = Session.currentPerson(requireContext());
        if (me == null || me.unitId == null) {
            binding.noUnit.setVisibility(View.VISIBLE);
            binding.balancesTitle.setVisibility(View.GONE);
            binding.viewToggle.setVisibility(View.GONE);
            binding.transferCount.setVisibility(View.GONE);
            binding.backHome.setVisibility(View.GONE);
            binding.balancesList.removeAllViews();
            binding.debtsList.removeAllViews();
            binding.pendingList.removeAllViews();
            return;
        }
        binding.noUnit.setVisibility(View.GONE);
        binding.balancesTitle.setVisibility(View.VISIBLE);
        binding.viewToggle.setVisibility(View.VISIBLE);
        binding.transferCount.setVisibility(View.VISIBLE);
        binding.backHome.setVisibility(View.VISIBLE);
        unitId = me.unitId;
        myId = me.id;
        showBalances();
        if (binding.viewToggle.getCheckedButtonId() == R.id.view_simplified) showSimplified();
        else showPairwise();
        showPending();
    }

    private void showBalances() {
        binding.balancesList.removeAllViews();
        Map<Long, Long> balances = settlement.balances(unitId);
        for (Person resident : repo.getResidentsOfUnit(unitId)) {
            long cents = balances.getOrDefault(resident.id, 0L);
            String name = personName(resident.id);
            if (resident.moveOut != null && resident.moveOut.isBefore(LocalDate.now())) {
                name += getString(R.string.settle_moved_out);
            }
            String money = cents > 0 ? getString(R.string.settle_positive, Money.format(cents))
                    : Money.format(cents);
            LinearLayout row = rowContainer();
            TextView label = text(name, 15, R.color.ink);
            label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView amount = text(money, 17, cents > 0 ? R.color.teal : cents < 0 ? R.color.rust : R.color.slate);
            row.addView(label);
            row.addView(amount);
            binding.balancesList.addView(row);
        }
    }

    private void showPairwise() {
        binding.debtsList.removeAllViews();
        List<SettleRows.Debt> pairs = SettleRows.pairwise(settlement.pairwise(unitId));
        binding.transferCount.setText(getString(R.string.settle_pair_count, pairs.size()));
        if (pairs.isEmpty()) {
            binding.debtsList.addView(text(getString(R.string.settle_no_debts), 14, R.color.slate));
            return;
        }
        for (SettleRows.Debt pair : pairs) {
            addDebtRow(pair.fromId, pair.toId, pair.cents);
        }
    }

    private void showSimplified() {
        binding.debtsList.removeAllViews();
        List<Transfer> transfers = settlement.simplified(unitId);
        binding.transferCount.setText(getString(R.string.settle_simplified_count, transfers.size()));
        if (transfers.isEmpty()) {
            binding.debtsList.addView(text(getString(R.string.settle_no_debts), 14, R.color.slate));
        }
        for (Transfer transfer : transfers) addDebtRow(transfer.fromId, transfer.toId, transfer.cents);
    }

    private void addDebtRow(long from, long to, long cents) {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(4), dp(10), dp(4), dp(10));
        TextView debt = text(getString(R.string.settle_debt_line,
                personName(from), personName(to), Money.format(cents)), 15, R.color.ink);
        container.addView(debt);
        if (from == myId) {
            List<Payment> payments = repo.getPaymentsForUnit(unitId);
            boolean pending = SettleRows.hasPending(payments, from, to, cents);
            MaterialButton paid = new MaterialButton(requireContext());
            paid.setText(pending ? R.string.settle_already_pending : R.string.settle_paid);
            paid.setEnabled(!pending);
            paid.setOnClickListener(v -> {
                try {
                    settlement.recordPayment(unitId, myId, to, cents, LocalDate.now(), "");
                    refresh();
                    // Paying is usually the last step here, so offer the way home right away.
                    Snackbar.make(binding.getRoot(), R.string.settle_payment_pending, Snackbar.LENGTH_LONG)
                            .setAction(R.string.settle_back_home, action -> goHome())
                            .show();
                } catch (IllegalArgumentException | IllegalStateException error) {
                    toast(R.string.settle_error);
                }
            });
            container.addView(paid);
        }
        binding.debtsList.addView(container);
        divider(binding.debtsList);
    }

    private void showPending() {
        binding.pendingList.removeAllViews();
        List<Payment> pending = SettleRows.awaitingConfirmation(repo.getPaymentsForUnit(unitId), myId);
        if (pending.isEmpty()) {
            binding.pendingList.addView(text(getString(R.string.settle_no_pending), 14, R.color.slate));
            return;
        }
        for (Payment payment : pending) {
            LinearLayout item = new LinearLayout(requireContext());
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(4), dp(10), dp(4), dp(10));
            item.addView(text(getString(R.string.settle_received_line,
                    personName(payment.fromId), Money.format(payment.amountCents)), 15, R.color.ink));
            LinearLayout actions = rowContainer();
            MaterialButton confirm = new MaterialButton(requireContext());
            confirm.setText(R.string.settle_confirm);
            confirm.setOnClickListener(v -> respond(payment.id, true));
            MaterialButton reject = new MaterialButton(requireContext());
            reject.setText(R.string.settle_reject);
            reject.setOnClickListener(v -> respond(payment.id, false));
            actions.addView(confirm);
            actions.addView(reject);
            item.addView(actions);
            binding.pendingList.addView(item);
            divider(binding.pendingList);
        }
    }

    private void respond(long paymentId, boolean confirm) {
        Payment payment = repo.getPayment(paymentId);
        // The identity switch is a demo facility, but even here the receiver must confirm.
        if (payment == null || payment.toId != myId || payment.unitId != unitId) {
            toast(R.string.settle_error);
            return;
        }
        try {
            if (confirm) settlement.confirmPayment(paymentId);
            else settlement.rejectPayment(paymentId);
            toast(confirm ? R.string.settle_confirmed : R.string.settle_rejected);
            refresh();
        } catch (IllegalArgumentException | IllegalStateException error) {
            toast(R.string.settle_error);
        }
    }

    private void goHome() {
        ((Navigator) requireActivity()).show(Screen.HOME);
    }

    private String personName(long personId) {
        Person person = repo.getPerson(personId);
        return person == null ? getString(R.string.settle_unknown_person) : person.name;
    }

    private LinearLayout rowContainer() {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(8), dp(4), dp(8));
        return row;
    }

    private TextView text(String value, int sp, int colorId) {
        TextView view = new TextView(requireContext());
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(ContextCompat.getColor(requireContext(), colorId));
        return view;
    }

    private void divider(LinearLayout parent) {
        View line = new View(requireContext());
        line.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.mist));
        parent.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(int messageId) {
        if (binding != null) Snackbar.make(binding.getRoot(), messageId, Snackbar.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
