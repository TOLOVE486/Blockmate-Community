package com.team24.blockmate.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.team24.blockmate.R;
import com.team24.blockmate.databinding.FragmentPlaceholderBinding;

/** Stand-in for a screen another team member is building, so navigation works end to end today. */
public abstract class PlaceholderFragment extends Fragment {

    protected abstract int titleRes();

    protected abstract String owner();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        FragmentPlaceholderBinding binding = FragmentPlaceholderBinding.inflate(inflater, container, false);
        String title = getString(titleRes());
        binding.title.setText(title);
        binding.body.setText(getString(R.string.placeholder_body, title, owner()));
        return binding.getRoot();
    }
}
