package com.team24.blockmate.ui.bills;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.LedgerEntry;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.SheetBillDetailBinding;
import com.team24.blockmate.engine.bill.BillFactory;
import com.team24.blockmate.engine.bill.SplitBreakdown;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.ui.EnumLabels;
import com.team24.blockmate.ui.Session;
import com.team24.blockmate.util.Dates;
import com.team24.blockmate.util.Money;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Read-only bill detail: chronological split intervals, final shares, and append-only ledger lines. */
public class BillDetailSheet extends BottomSheetDialogFragment {
    static final String TAG = "billDetail";
    private static final String ARG_ID = "billId";
    private SheetBillDetailBinding binding;
    private BlockmateRepository repo;

    static BillDetailSheet newInstance(long id) {
        BillDetailSheet sheet = new BillDetailSheet();
        Bundle bundle = new Bundle();
        bundle.putLong(ARG_ID, id);
        sheet.setArguments(bundle);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle state) {
        binding = SheetBillDetailBinding.inflate(inflater, parent, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        repo = RepositoryProvider.get(requireContext());
        showDetails(requireArguments().getLong(ARG_ID));
    }

    private void showDetails(long billId) {
        BillRecord bill = repo.getBill(billId);
        if (bill == null) {
            binding.title.setText(R.string.bills_missing);
            return;
        }
        Locale locale = Session.uiLocale(requireContext());
        binding.title.setText(EnumLabels.get(requireContext(), "bill_category", bill.category));
        binding.subtitle.setText(getString(R.string.bills_detail_subtitle,
                dateRange(bill.periodStart, bill.periodEnd, locale), Money.format(bill.amountCents)));
        binding.status.setVisibility(bill.status == BillStatus.REVERSED ? View.VISIBLE : View.GONE);
        try {
            SplitBreakdown breakdown = SplitBreakdown.of(
                    BillFactory.from(bill, repo.getParticipants(billId)), repo.getTimeline(bill.unitId));
            for (SplitBreakdown.Interval interval : breakdown.getIntervals()) {
                TableRow row = new TableRow(requireContext());
                row.addView(cell(dateRange(interval.from, interval.to, locale)));
                row.addView(cell(Long.toString(interval.days)));
                row.addView(cell(names(interval.peopleIds)));
                row.addView(cell(amounts(interval.centsPerPerson)));
                binding.splitTable.addView(row);
            }
            // The bar's legend lists each name, amount and percentage, replacing the plain share lines.
            List<ShareBarView.Share> bar = new ArrayList<>();
            for (Map.Entry<Long, Long> share : breakdown.getShares().entrySet()) {
                bar.add(new ShareBarView.Share(share.getKey(), name(share.getKey()), share.getValue()));
            }
            binding.shareBar.setShares(bar);
        } catch (IllegalArgumentException error) {
            // The database may hold legacy data with invalid occupancy dates. Never crash the UI.
            textLine(binding.shares, getString(R.string.bills_detail_error));
        }

        Person payer = repo.getPerson(bill.payerId);
        textLine(binding.shares, getString(R.string.bills_paid_by,
                payer == null ? getString(R.string.bills_unknown) : payer.name));

        List<LedgerEntry> entries = repo.getLedgerForBill(billId);
        binding.entriesEmpty.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        for (LedgerEntry entry : entries) {
            String type = EnumLabels.get(requireContext(), "bills_entry", entry.type);
            textLine(binding.entries, getString(R.string.bills_ledger_line,
                    type, name(entry.fromId), name(entry.toId), Money.format(entry.amountCents)));
        }
    }

    private String names(List<Long> ids) {
        List<String> names = new ArrayList<>();
        for (long id : ids) names.add(name(id));
        return android.text.TextUtils.join(", ", names);
    }

    private String amounts(Map<Long, Long> money) {
        List<String> amounts = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : money.entrySet()) {
            amounts.add(getString(R.string.bills_short_amount,
                    name(entry.getKey()), Money.format(entry.getValue())));
        }
        return android.text.TextUtils.join(", ", amounts);
    }

    private String name(long id) {
        Person p = repo.getPerson(id);
        return p == null ? getString(R.string.bills_unknown) : p.name;
    }

    private String dateRange(java.time.LocalDate start, java.time.LocalDate end, Locale locale) {
        String formatted = Dates.format(start, locale);
        return start.equals(end) ? formatted : getString(R.string.bills_period_range,
                formatted, Dates.format(end, locale));
    }

    private TextView cell(String value) {
        TextView text = new TextView(requireContext());
        int pad = (int) (8 * getResources().getDisplayMetrics().density);
        text.setPadding(pad, pad, pad, pad);
        text.setText(value);
        text.setTextSize(13);
        return text;
    }

    private void textLine(android.widget.LinearLayout parent, String value) {
        TextView text = cell(value);
        parent.addView(text);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
