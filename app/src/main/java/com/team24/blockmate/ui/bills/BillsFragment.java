package com.team24.blockmate.ui.bills;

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
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.FragmentBillsBinding;
import com.team24.blockmate.ui.Session;

/** Lists unit bills and opens the details / creation bottom sheets. */
public class BillsFragment extends Fragment {

    private FragmentBillsBinding binding;
    private BlockmateRepository repo;
    private BillListAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle state) {
        binding = FragmentBillsBinding.inflate(inflater, parent, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        repo = RepositoryProvider.get(requireContext());
        adapter = new BillListAdapter(billId ->
                BillDetailSheet.newInstance(billId).show(getChildFragmentManager(), BillDetailSheet.TAG));
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.addItemDecoration(new DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL));
        binding.list.setAdapter(adapter);
        binding.addBill.setOnClickListener(v ->
                AddBillSheet.newInstance().show(getChildFragmentManager(), AddBillSheet.TAG));
        getChildFragmentManager().setFragmentResultListener(AddBillSheet.RESULT_CREATED,
                getViewLifecycleOwner(), (key, result) -> load());
        load();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && repo != null && adapter != null) load();
    }

    private void load() {
        Person me = Session.currentPerson(requireContext());
        if (me == null || me.unitId == null) {
            binding.addBill.setVisibility(View.GONE);
            adapter.submit(java.util.Collections.emptyList(), repo);
            binding.empty.setText(R.string.bills_no_unit);
            binding.empty.setVisibility(View.VISIBLE);
            return;
        }
        adapter.submit(repo.getBillsForUnit(me.unitId), repo);
        binding.empty.setText(R.string.bills_empty);
        binding.empty.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        binding.addBill.setVisibility(View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
