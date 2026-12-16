package com.team24.blockmate.ui.notices;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.repo.*;
import com.team24.blockmate.ui.*;
import com.team24.blockmate.util.Dates;

/** Notice read state belongs to a person, and Home refreshes its unread count on return. */
public class NoticesFragment extends Fragment {
  private LinearLayout content;
  private BlockmateRepository repo;

  @Nullable
  @Override
  public View onCreateView(
      @NonNull LayoutInflater inflater, @Nullable ViewGroup parent, @Nullable Bundle state) {
    ScrollView scroll = new ScrollView(requireContext());
    content = new LinearLayout(requireContext());
    content.setOrientation(LinearLayout.VERTICAL);
    int pad = Math.round(20 * getResources().getDisplayMetrics().density);
    content.setPadding(pad, pad, pad, pad);
    scroll.addView(content);
    return scroll;
  }

  @Override
  public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
    repo = RepositoryProvider.get(requireContext());
  }

  @Override
  public void onResume() {
    super.onResume();
    if (content != null) refresh();
  }

  private void refresh() {
    content.removeAllViews();
    long viewer = Session.currentPersonId(requireContext());
    if (repo.getNotices().isEmpty()) {
      TextView empty = new TextView(requireContext());
      empty.setText(R.string.notices_empty);
      content.addView(empty);
    }
    for (Notice n : repo.getNotices()) {
      LinearLayout row = new LinearLayout(requireContext());
      row.setOrientation(LinearLayout.VERTICAL);
      row.setPadding(0, 16, 0, 24);
      TextView title = new TextView(requireContext());
      title.setTextSize(18);
      boolean read = repo.isNoticeRead(n.id, viewer);
      title.setText(read ? n.title : getString(R.string.notices_unread, n.title));
      title.setTypeface(null, read ? Typeface.NORMAL : Typeface.BOLD);
      row.addView(title);
      com.google.android.material.chip.Chip kind =
          new com.google.android.material.chip.Chip(requireContext());
      kind.setText(EnumLabels.get(requireContext(), "kind", n.kind));
      kind.setClickable(false);
      row.addView(kind);
      TextView detail = new TextView(requireContext());
      detail.setText(meta(n));
      row.addView(detail);
      row.setBackgroundResource(android.R.drawable.list_selector_background);
      row.setFocusable(true);
      row.setClickable(true);
      row.setOnClickListener(
          v -> {
            repo.markNoticeRead(n.id, Session.currentPersonId(requireContext()));
            new MaterialAlertDialogBuilder(requireContext())
                .setTitle(n.title)
                .setMessage(meta(n) + "\n\n" + n.body)
                .setPositiveButton(R.string.notices_close, null)
                .show();
            refresh();
          });
      content.addView(row);
    }
  }

  private String meta(Notice n) {
    return n.location + " · " + Dates.format(n.date, Session.uiLocale(requireContext()));
  }

  @Override
  public void onDestroyView() {
    super.onDestroyView();
    content = null;
  }
}
