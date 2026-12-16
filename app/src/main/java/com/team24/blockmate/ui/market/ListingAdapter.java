package com.team24.blockmate.ui.market;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.databinding.ItemListingBinding;
import com.team24.blockmate.model.ListingStatus;
import com.team24.blockmate.ui.EnumLabels;
import com.team24.blockmate.util.Money;

import java.util.ArrayList;
import java.util.List;

/** Rows of the market list. */
class ListingAdapter extends RecyclerView.Adapter<ListingAdapter.Holder> {

    /** A listing plus its precomputed seller line ("Chen · Unit 803 · 3 floors away"). */
    static final class Row {
        final Listing listing;
        final String sellerLine;

        Row(Listing listing, String sellerLine) {
            this.listing = listing;
            this.sellerLine = sellerLine;
        }
    }

    interface OnRowClick {
        void onClick(Listing listing);
    }

    private final List<Row> rows = new ArrayList<>();
    private final OnRowClick onRowClick;

    ListingAdapter(OnRowClick onRowClick) {
        this.onRowClick = onRowClick;
    }

    void submit(List<Row> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemListingBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Row row = rows.get(position);
        Listing l = row.listing;
        Context c = holder.itemView.getContext();
        ItemListingBinding b = holder.binding;
        b.title.setText(l.title);
        int photo = ListingPhotos.forListing(l.id);
        b.photo.setVisibility(photo == 0 ? View.GONE : View.VISIBLE);
        if (photo != 0) {
            b.photo.setImageResource(photo);
            b.photo.setContentDescription(c.getString(R.string.listing_photo, l.title));
        }
        b.price.setText(Money.format(l.priceCents));
        b.details.setText(ListingText.details(c, l));
        b.seller.setText(row.sellerLine);
        b.status.setText(EnumLabels.get(c, "status", l.status));
        b.note.setVisibility(l.note == null ? View.GONE : View.VISIBLE);
        b.note.setText(l.note);
        String writtenIn = ListingText.writtenIn(c, l);
        b.noteLanguage.setVisibility(writtenIn == null ? View.GONE : View.VISIBLE);
        b.noteLanguage.setText(writtenIn);
        holder.itemView.setAlpha(l.status == ListingStatus.SOLD ? 0.55f : 1f);
        holder.itemView.setOnClickListener(v -> onRowClick.onClick(l));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemListingBinding binding;

        Holder(ItemListingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
