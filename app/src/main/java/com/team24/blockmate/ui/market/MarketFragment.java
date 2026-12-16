package com.team24.blockmate.ui.market;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.FragmentMarketBinding;
import com.team24.blockmate.ui.Session;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Building-only second-hand board, nearest floors first. */
public class MarketFragment extends Fragment {

    private FragmentMarketBinding binding;
    private ListingAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMarketBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adapter = new ListingAdapter(listing ->
                ListingSheet.newInstance(listing.id).show(getChildFragmentManager(), ListingSheet.TAG));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        binding.list.setAdapter(adapter);
        getChildFragmentManager().setFragmentResultListener(ListingSheet.RESULT_CHANGED, getViewLifecycleOwner(),
                (key, result) -> load());
        load();
    }

    private void load() {
        BlockmateRepository repo = RepositoryProvider.get(requireContext());
        Person me = Session.currentPerson(requireContext());

        Map<Long, Integer> levels = new HashMap<>();
        Map<Long, Person> people = new HashMap<>();
        for (Person p : repo.getAllPeople()) {
            people.put(p.id, p);
            if (p.unitId != null) {
                levels.put(p.id, repo.getUnit(p.unitId).level);
            }
        }
        // The landlord has no unit; level 0 (the lobby) sorts lower floors first.
        int myLevel = me.unitId != null ? levels.get(me.id) : 0;
        ListingOrder order = new ListingOrder(myLevel, levels);

        List<Listing> listings = repo.getListings();
        listings.sort(order);
        List<ListingAdapter.Row> rows = new ArrayList<>();
        for (Listing l : listings) {
            rows.add(new ListingAdapter.Row(l, sellerLine(repo, people.get(l.sellerId), order.distance(l))));
        }
        adapter.submit(rows);
        binding.empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String sellerLine(BlockmateRepository repo, @Nullable Person seller, int distance) {
        if (seller == null || seller.unitId == null) {
            return seller == null ? "" : seller.name;
        }
        return getString(R.string.market_seller, seller.name, repo.getUnit(seller.unitId).number)
                + " · " + ListingText.distance(requireContext(), distance);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
