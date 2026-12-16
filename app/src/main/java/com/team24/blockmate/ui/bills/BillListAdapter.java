package com.team24.blockmate.ui.bills;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.databinding.ItemBillBinding;
import com.team24.blockmate.model.BillStatus;
import com.team24.blockmate.ui.EnumLabels;
import com.team24.blockmate.ui.Session;
import com.team24.blockmate.util.Dates;
import com.team24.blockmate.util.Money;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** RecyclerView adapter for the current unit's bills. */
final class BillListAdapter extends RecyclerView.Adapter<BillListAdapter.Holder> {

    interface Open { void onOpen(long billId); }

    private final Open open;
    private final List<BillRecord> items = new ArrayList<>();
    private BlockmateRepository repo;

    BillListAdapter(Open open) {
        this.open = open;
    }

    void submit(List<BillRecord> bills, BlockmateRepository repo) {
        items.clear();
        items.addAll(bills);
        this.repo = repo;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemBillBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BillRecord bill = items.get(position);
        Locale locale = Session.uiLocale(holder.itemView.getContext());
        holder.binding.category.setText(EnumLabels.get(holder.itemView.getContext(), "bill_category", bill.category));
        holder.binding.amount.setText(Money.format(bill.amountCents));
        String start = Dates.format(bill.periodStart, locale);
        String end = Dates.format(bill.periodEnd, locale);
        holder.binding.period.setText(bill.periodStart.equals(bill.periodEnd) ? start
                : holder.itemView.getContext().getString(R.string.bills_period_range, start, end));
        Person payer = repo.getPerson(bill.payerId);
        holder.binding.payer.setText(holder.itemView.getContext().getString(
                R.string.bills_paid_by, payer == null ? holder.itemView.getContext().getString(R.string.bills_unknown) : payer.name));
        holder.binding.reversed.setVisibility(bill.status == BillStatus.REVERSED ? View.VISIBLE : View.GONE);
        holder.itemView.setOnClickListener(v -> open.onOpen(bill.id));
    }

    @Override public int getItemCount() { return items.size(); }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemBillBinding binding;
        Holder(ItemBillBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
