package com.team24.blockmate.ui.building;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Building;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.Unit;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.FragmentBuildingBinding;
import com.team24.blockmate.ui.Navigator;
import com.team24.blockmate.ui.Screen;
import com.team24.blockmate.ui.Session;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/** Opening screen: the tower with the viewer's unit lit. Tapping your own unit opens Home. */
public class BuildingFragment extends Fragment {

    private FragmentBuildingBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentBuildingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        BlockmateRepository repo = RepositoryProvider.get(requireContext());
        Navigator nav = (Navigator) requireActivity();
        Person me = Session.currentPerson(requireContext());
        Building building = repo.getBuilding();
        Unit myUnit = me.unitId != null ? repo.getUnit(me.unitId) : null;

        binding.buildingName.setText(building.name);
        // The seed uses the unit number as its id, which is also how the scene numbers windows.
        // Light every unit someone lives in today, so a lit window always has residents behind it.
        Set<Integer> occupied = new HashSet<>();
        for (Unit unit : repo.getUnits()) {
            if (!ResidentsSheet.currentResidents(repo, unit.id, LocalDate.now()).isEmpty()) {
                occupied.add((int) unit.id);
            }
        }
        binding.buildingView.setBuilding(building.floors, myUnit != null ? (int) myUnit.id : 0, occupied);

        if (myUnit != null) {
            binding.who.setText(getString(R.string.building_who, me.name, myUnit.number));
            binding.hint.setText(getString(R.string.building_hint, myUnit.level));
            binding.enter.setText(R.string.building_enter);
            binding.enter.setOnClickListener(v -> nav.show(Screen.HOME));
        } else {
            // The seed name already says "(building manager)".
            binding.who.setText(me.name);
            binding.hint.setText(R.string.building_hint_landlord);
            binding.enter.setText(R.string.building_enter_landlord);
            binding.enter.setOnClickListener(v -> nav.show(Screen.RENT));
        }

        binding.buildingView.setOnUnitTapListener(unit -> {
            if (occupied.contains(unit) || (myUnit != null && unit == myUnit.id)) {
                if (getChildFragmentManager().findFragmentByTag(ResidentsSheet.TAG) == null) {
                    ResidentsSheet.newInstance(unit).show(getChildFragmentManager(), ResidentsSheet.TAG);
                }
            } else if (myUnit != null) {
                Snackbar.make(view, getString(R.string.building_not_your_unit, String.valueOf(unit)),
                        Snackbar.LENGTH_SHORT).show();
            } else {
                Snackbar.make(view, getString(R.string.building_unit, String.valueOf(unit)),
                        Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
