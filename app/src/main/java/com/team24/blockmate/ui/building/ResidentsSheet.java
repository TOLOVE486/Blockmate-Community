package com.team24.blockmate.ui.building;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.Unit;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.ui.Navigator;
import com.team24.blockmate.ui.PersonColors;
import com.team24.blockmate.ui.Screen;
import com.team24.blockmate.ui.Session;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Who lives behind a lit window: one avatar bubble and first name per current resident. Only names
 * are shown, which is what neighbours in one building already know. Your own unit adds "Open my home".
 */
public class ResidentsSheet extends BottomSheetDialogFragment {

    static final String TAG = "residents";
    private static final String ARG_UNIT = "unit";

    static ResidentsSheet newInstance(long unitId) {
        Bundle args = new Bundle();
        args.putLong(ARG_UNIT, unitId);
        ResidentsSheet sheet = new ResidentsSheet();
        sheet.setArguments(args);
        return sheet;
    }

    /** Residents living in the unit today; people who have moved out are not behind the window. */
    static List<Person> currentResidents(BlockmateRepository repo, long unitId, LocalDate today) {
        List<Person> result = new ArrayList<>();
        for (Person p : repo.getResidentsOfUnit(unitId)) {
            if ((p.moveIn == null || !p.moveIn.isAfter(today)) && (p.moveOut == null || !p.moveOut.isBefore(today))) {
                result.add(p);
            }
        }
        return result;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        BlockmateRepository repo = RepositoryProvider.get(requireContext());
        long unitId = requireArguments().getLong(ARG_UNIT);
        Unit unit = repo.getUnit(unitId);
        Person me = Session.currentPerson(requireContext());

        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(20), dp(24), dp(24));

        TextView title = new TextView(requireContext());
        title.setText(getString(R.string.residents_title, unit.number, unit.level));
        title.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_HeadlineSmall);
        root.addView(title);

        LinearLayout bubbles = new LinearLayout(requireContext());
        bubbles.setOrientation(LinearLayout.HORIZONTAL);
        bubbles.setGravity(Gravity.CENTER_HORIZONTAL);
        bubbles.setPadding(0, dp(20), 0, dp(8));
        for (Person p : currentResidents(repo, unitId, LocalDate.now())) {
            bubbles.addView(bubble(p.id, p.name, p.id == me.id));
        }
        root.addView(bubbles, new LinearLayout.LayoutParams(-1, -2));

        if (me.unitId != null && me.unitId == unitId) {
            MaterialButton open = new MaterialButton(requireContext());
            open.setText(R.string.building_enter);
            open.setOnClickListener(v -> {
                dismiss();
                ((Navigator) requireActivity()).show(Screen.HOME);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(12);
            root.addView(open, lp);
        }
        return root;
    }

    private View bubble(long personId, String name, boolean isMe) {
        LinearLayout column = new LinearLayout(requireContext());
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(dp(10), 0, dp(10), 0);

        FrameLayout circle = new FrameLayout(requireContext());
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(PersonColors.forPerson(personId));
        circle.setBackground(bg);
        ImageView face = new ImageView(requireContext());
        face.setImageResource(R.drawable.avatar_silhouette);
        face.setContentDescription(getString(R.string.residents_avatar, name));
        circle.addView(face, new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER));
        column.addView(circle, new LinearLayout.LayoutParams(dp(76), dp(76)));

        TextView label = new TextView(requireContext());
        label.setText(name);
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        label.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink));
        label.setPadding(0, dp(8), 0, 0);
        column.addView(label);
        if (isMe) {
            TextView you = new TextView(requireContext());
            you.setText(R.string.residents_you);
            you.setTextSize(12);
            you.setTextColor(ContextCompat.getColor(requireContext(), R.color.teal));
            column.addView(you);
        }
        return column;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
