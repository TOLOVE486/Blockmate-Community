package com.team24.blockmate.ui.market;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.SheetListingBinding;
import com.team24.blockmate.model.InvalidStateTransitionException;
import com.team24.blockmate.model.ListingStatus;
import com.team24.blockmate.ui.EnumLabels;
import com.team24.blockmate.ui.Session;
import com.team24.blockmate.util.Money;

import java.util.Objects;

/**
 * Listing detail with status buttons. The buttons are shown by who you are (seller / reserver / anyone
 * else), never by the current status: the {@link ListingStatus} state machine decides what is allowed,
 * so an invalid move (e.g. reserving a sold lamp) is rejected with a message instead of being hidden.
 */
public class ListingSheet extends BottomSheetDialogFragment {

    static final String TAG = "listing";
    static final String RESULT_CHANGED = "listingChanged";
    private static final String ARG_ID = "listingId";

    private SheetListingBinding binding;
    private BlockmateRepository repo;
    private long listingId;

    static ListingSheet newInstance(long listingId) {
        Bundle args = new Bundle();
        args.putLong(ARG_ID, listingId);
        ListingSheet sheet = new ListingSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetListingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = RepositoryProvider.get(requireContext());
        listingId = requireArguments().getLong(ARG_ID);
        bind();
        binding.reserve.setOnClickListener(v -> change(ListingStatus.RESERVED));
        binding.release.setOnClickListener(v -> change(ListingStatus.AVAILABLE));
        binding.markSold.setOnClickListener(v -> change(ListingStatus.SOLD));
    }

    private void bind() {
        Listing l = repo.getListing(listingId);
        long me = Session.currentPersonId(requireContext());
        Person seller = repo.getPerson(l.sellerId);

        binding.title.setText(l.title);
        int photo = ListingPhotos.forListing(l.id);
        binding.photo.setVisibility(photo == 0 ? View.GONE : View.VISIBLE);
        if (photo != 0) {
            binding.photo.setImageResource(photo);
            binding.photo.setContentDescription(getString(R.string.listing_photo, l.title));
        }
        binding.price.setText(Money.format(l.priceCents));
        binding.details.setText(ListingText.details(requireContext(), l));
        binding.seller.setText(seller.unitId != null
                ? getString(R.string.market_seller, seller.name, repo.getUnit(seller.unitId).number)
                : seller.name);

        String status = EnumLabels.get(requireContext(), "status", l.status);
        if (l.status == ListingStatus.RESERVED && l.reservedById != null) {
            status += " · " + getString(R.string.listing_reserved_by, repo.getPerson(l.reservedById).name);
        }
        binding.status.setText(status);

        binding.note.setVisibility(l.note == null ? View.GONE : View.VISIBLE);
        binding.note.setText(l.note);
        String writtenIn = ListingText.writtenIn(requireContext(), l);
        binding.noteLanguage.setVisibility(writtenIn == null ? View.GONE : View.VISIBLE);
        binding.noteLanguage.setText(writtenIn);

        boolean isSeller = me == l.sellerId;
        boolean isReserver = Objects.equals(l.reservedById, me);
        binding.reserve.setVisibility(isSeller ? View.GONE : View.VISIBLE);
        binding.release.setVisibility(isSeller || isReserver ? View.VISIBLE : View.GONE);
        binding.markSold.setVisibility(isSeller ? View.VISIBLE : View.GONE);
    }

    private void change(ListingStatus target) {
        Listing l = repo.getListing(listingId);
        try {
            l.status = l.status.transitionTo(target);
        } catch (InvalidStateTransitionException e) {
            // Show the state machine's refusal in the current language.
            Snackbar.make(binding.getRoot(), getString(R.string.listing_transition_error,
                    label(e.getFrom()), label(e.getTo())), Snackbar.LENGTH_LONG).show();
            return;
        }
        if (target == ListingStatus.RESERVED) {
            l.reservedById = Session.currentPersonId(requireContext());
        } else if (target == ListingStatus.AVAILABLE) {
            l.reservedById = null;
        }
        repo.updateListing(l);

        getParentFragmentManager().setFragmentResult(RESULT_CHANGED, new Bundle());
        Snackbar.make(requireParentFragment().requireView(), getString(R.string.listing_now, label(l.status)),
                Snackbar.LENGTH_SHORT).show();
        dismiss();
    }

    private String label(ListingStatus status) {
        return EnumLabels.get(requireContext(), "status", status);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
