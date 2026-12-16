package com.team24.blockmate.ui.bills;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.BillParticipant;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.SheetBillAddBinding;
import com.team24.blockmate.engine.SettlementService;
import com.team24.blockmate.model.BillCategory;
import com.team24.blockmate.model.BillKind;
import com.team24.blockmate.ui.EnumLabels;
import com.team24.blockmate.ui.Session;
import com.team24.blockmate.util.Dates;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** New-bill form: category-driven kind, inclusive dates, payer, and optional SHARED participants. */
public class AddBillSheet extends BottomSheetDialogFragment {
    static final String TAG = "addBill";
    static final String RESULT_CREATED = "billCreated";

    private SheetBillAddBinding binding;
    private BlockmateRepository repo;
    private List<Person> residents;
    private final List<CheckBox> participantBoxes = new ArrayList<>();
    private LocalDate start = LocalDate.now();
    private LocalDate end = LocalDate.now();
    private BillCategory[] categories = BillCategory.values();

    static AddBillSheet newInstance() { return new AddBillSheet(); }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle state) {
        binding = SheetBillAddBinding.inflate(inflater, parent, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        repo = RepositoryProvider.get(requireContext());
        Person me = Session.currentPerson(requireContext());
        if (me.unitId == null) {
            dismiss();
            return;
        }
        residents = repo.getResidentsOfUnit(me.unitId);

        List<String> categoryLabels = new ArrayList<>();
        for (BillCategory category : categories) {
            categoryLabels.add(EnumLabels.get(requireContext(), "bill_category", category));
        }
        ArrayAdapter<String> categoriesAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, categoryLabels);
        categoriesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.category.setAdapter(categoriesAdapter);

        List<String> payerLabels = new ArrayList<>();
        int payerIndex = 0;
        for (int i = 0; i < residents.size(); i++) {
            payerLabels.add(residents.get(i).name);
            if (residents.get(i).id == me.id) payerIndex = i;
        }
        ArrayAdapter<String> payerAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_item, payerLabels);
        payerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.payer.setAdapter(payerAdapter);
        binding.payer.setSelection(payerIndex);

        for (Person resident : residents) {
            CheckBox check = new CheckBox(requireContext());
            check.setText(resident.name);
            check.setTag(resident.id);
            binding.participants.addView(check);
            participantBoxes.add(check);
        }

        binding.category.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View item, int position, long id) {
                updateKind();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
        binding.startDate.setOnClickListener(v -> showDatePicker(true));
        binding.endDate.setOnClickListener(v -> showDatePicker(false));
        binding.save.setOnClickListener(v -> save());
        updateDates();
        updateKind();
    }

    private void showDatePicker(boolean choosingStart) {
        LocalDate current = choosingStart ? start : end;
        DatePickerDialog picker = new DatePickerDialog(requireContext(), (dateView, year, month, day) -> {
            LocalDate selected = LocalDate.of(year, month + 1, day);
            if (choosingStart) {
                start = selected;
                if (selectedCategory().defaultKind() == BillKind.SHARED) end = selected;
            } else {
                end = selected;
            }
            updateDates();
        }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth());
        picker.show();
    }

    private BillCategory selectedCategory() {
        int index = binding.category.getSelectedItemPosition();
        return categories[Math.max(0, index)];
    }

    private void updateKind() {
        boolean shared = selectedCategory().defaultKind() == BillKind.SHARED;
        binding.endGroup.setVisibility(shared ? View.GONE : View.VISIBLE);
        binding.participantsTitle.setVisibility(shared ? View.VISIBLE : View.GONE);
        binding.participants.setVisibility(shared ? View.VISIBLE : View.GONE);
        if (shared) end = start;
        updateDates();
    }

    private void updateDates() {
        binding.startDate.setText(Dates.format(start, Session.uiLocale(requireContext())));
        binding.endDate.setText(Dates.format(end, Session.uiLocale(requireContext())));
    }

    private void save() {
        binding.error.setVisibility(View.GONE);
        try {
            if (residents.isEmpty()) throw new IllegalArgumentException("No residents");
            long cents = BillAmountParser.parseCents(String.valueOf(binding.amount.getText()));
            BillCategory category = selectedCategory();
            BillKind kind = category.defaultKind();
            LocalDate last = kind == BillKind.SHARED ? start : end;
            long payerId = residents.get(binding.payer.getSelectedItemPosition()).id;
            Person me = Session.currentPerson(requireContext());
            List<BillParticipant> selected = new ArrayList<>();
            if (kind == BillKind.SHARED) {
                for (CheckBox box : participantBoxes) {
                    if (box.isChecked()) {
                        selected.add(BillParticipant.of(0, (Long) box.getTag()));
                    }
                }
                if (selected.isEmpty()) {
                    showError(R.string.bills_error_participants);
                    return;
                }
            }
            BillRecord bill = BillRecord.of(0, me.unitId, kind, category,
                    start, last, cents, payerId, LocalDate.now(), "");
            // Only SettlementService may save a bill: it also appends the ledger charges.
            new SettlementService(repo).addBill(bill, selected);
            getParentFragmentManager().setFragmentResult(RESULT_CREATED, new Bundle());
            dismiss();
        } catch (IllegalArgumentException e) {
            showError(classify(e));
        }
    }

    private int classify(IllegalArgumentException e) {
        String message = e.getMessage();
        if (message == null) return R.string.bills_error_generic;
        if (message.contains("92 days") || message.contains("at most")) {
            return R.string.bills_error_period_length;
        }
        if (message.contains("end date") || message.contains("before the start")) {
            return R.string.bills_error_date_order;
        }
        if (message.contains("No recipients") || message.contains("at least one")) {
            return R.string.bills_error_participants;
        }
        if (message.contains("amount") || message.contains("Amount") || message.contains("dollars") || message.contains("decimal")) {
            return R.string.bills_error_amount;
        }
        return R.string.bills_error_generic;
    }

    private void showError(int messageId) {
        binding.error.setText(messageId);
        binding.error.setVisibility(View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
