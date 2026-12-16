package com.team24.blockmate.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;

import com.google.android.material.snackbar.Snackbar;
import com.team24.blockmate.R;
import com.team24.blockmate.data.entity.Listing;
import com.team24.blockmate.data.entity.Notice;
import com.team24.blockmate.data.entity.BillRecord;
import com.team24.blockmate.data.seed.DemoSeed;
import com.team24.blockmate.engine.SettlementService;
import com.team24.blockmate.engine.Transfer;
import com.team24.blockmate.util.Money;
import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.entity.Unit;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.FragmentHomeBinding;
import com.team24.blockmate.model.ListingStatus;
import com.team24.blockmate.ui.Navigator;
import com.team24.blockmate.ui.Screen;
import com.team24.blockmate.ui.Session;
import com.team24.blockmate.util.Dates;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Collections;

/**
 * A resident's dashboard: four cards that each lead to a screen. The overflow menu holds the
 * "Demo tools" used in the presentation.
 */
public class HomeFragment extends Fragment implements MenuProvider {

    private FragmentHomeBinding binding;
    private BlockmateRepository repo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = RepositoryProvider.get(requireContext());
        requireActivity().addMenuProvider(this, getViewLifecycleOwner(), Lifecycle.State.RESUMED);

        Navigator nav = (Navigator) requireActivity();
        binding.openSettle.setOnClickListener(v -> nav.show(Screen.SETTLE));
        binding.livingRoom.setOnSceneTapListener(new LivingRoomView.OnSceneTapListener() {
            @Override
            public void onPersonTapped(long personId) {
                nav.show(Screen.SETTLE);
            }

            @Override
            public void onBoardTapped() {
                nav.show(Screen.NOTICES);
            }
        });
        // Snap to whole pages after a drag or fling; the page dots follow.
        binding.sceneScroll.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.post(() -> {
                    if (binding == null) return;
                    int page = binding.livingRoom.pageFor(binding.sceneScroll.getScrollX());
                    binding.sceneScroll.smoothScrollTo(binding.livingRoom.pageOffset(page), 0);
                    showPage(page);
                });
            }
            return false;
        });
        showPage(0);
        binding.cardRent.setOnClickListener(v -> nav.show(Screen.RENT));
        binding.cardNotices.setOnClickListener(v -> nav.show(Screen.NOTICES));
        binding.cardMarket.setOnClickListener(v -> nav.show(Screen.MARKET));
    }

    @Override
    public void onResume() {
        super.onResume();
        // Refresh on every return, e.g. after reading notices or settling up on another screen.
        bind();
    }

    private void bind() {
        Person me = Session.currentPerson(requireContext());
        if (me.unitId == null) {
            return;   // the landlord has no Home tab
        }
        Unit unit = repo.getUnit(me.unitId);
        binding.name.setText(me.name);
        binding.residency.setText(me.moveOut != null
                ? getString(R.string.home_moved_out, unit.number, Dates.format(me.moveOut, Session.uiLocale(requireContext())))
                : getString(R.string.home_since, unit.number, Dates.format(me.moveIn, Session.uiLocale(requireContext()))));

        bindScene(me);
        binding.rentValue.setText(rentText(me));
        binding.noticesValue.setText(getString(R.string.home_notices_value, repo.countUnreadNotices(me.id)));
        binding.marketValue.setText(getString(R.string.home_market_value, countOnMyFloor(me, unit.level)));
    }

    private void showPage(int page) {
        binding.pageDots.setText(page == 0 ? R.string.scene_dots_flat : R.string.scene_dots_board);
    }

    /** Living room: one figure and bubble per resident, plus the boards with the next event. */
    private void bindScene(Person me) {
        LocalDate today = LocalDate.now();
        List<Transfer> transfers = new SettlementService(repo).simplified(me.unitId);
        List<FlatSceneModel.PersonBubble> bubbles = FlatSceneModel.build(
                repo.getResidentsOfUnit(me.unitId), me.id, transfers, today);
        List<LivingRoomView.Figure> figures = new ArrayList<>();
        StringBuilder description = new StringBuilder();
        for (FlatSceneModel.PersonBubble b : bubbles) {
            String line = bubbleLine(b);
            String extra = b.extraCount > 0 ? getString(R.string.scene_more, b.extraCount) : null;
            String label = b.isViewer ? getString(R.string.scene_label, b.name, getString(R.string.scene_you))
                    : b.movedOut ? getString(R.string.scene_label, b.name, getString(R.string.scene_moved_out))
                    : b.name;
            figures.add(new LivingRoomView.Figure(b.personId, b.slot, b.tone(), label, line, extra,
                    b.isViewer, b.movedOut));
            description.append(b.name).append(": ").append(line);
            if (extra != null) description.append(' ').append(extra);
            description.append(". ");
        }

        List<Notice> notices = repo.getNotices();
        Notice next = FlatSceneModel.nextEvent(notices, today);
        Locale locale = Session.uiLocale(requireContext());
        List<String> notes = new ArrayList<>();
        for (Notice n : FlatSceneModel.otherUpcoming(notices, next, today, 2)) {
            notes.add(n.title + " · " + Dates.format(n.date, locale));
        }
        LivingRoomView.Board board = next == null
                ? new LivingRoomView.Board(getString(R.string.scene_no_event), null, "",
                getString(R.string.scene_no_event), "", "", false, notes)
                : new LivingRoomView.Board(getString(R.string.scene_next), next.title,
                next.date.getDayOfWeek().getDisplayName(TextStyle.SHORT, locale),
                getString(R.string.scene_next_event),
                next.date.getDayOfWeek().getDisplayName(TextStyle.FULL, locale) + " · " + Dates.format(next.date, locale),
                next.location == null ? "" : next.location, FlatSceneModel.isPizza(next), notes);
        if (next != null) description.append(getString(R.string.scene_next_event)).append(": ").append(next.title);
        binding.livingRoom.setScene(figures, board);
        binding.livingRoom.setContentDescription(getString(R.string.scene_description, description.toString()));
    }

    private String bubbleLine(FlatSceneModel.PersonBubble b) {
        String money = Money.format(b.cents);
        switch (b.kind) {
            case VIEWER_OWES: return getString(R.string.scene_you_owe, nameOf(b.counterpartId), money);
            case VIEWER_IS_OWED: return getString(R.string.scene_owes_you, nameOf(b.counterpartId), money);
            case OTHER_OWES: return getString(R.string.scene_owes, nameOf(b.counterpartId), money);
            case OTHER_GETS: return getString(R.string.scene_gets, money);
            default: return getString(R.string.scene_settled);
        }
    }

    private String nameOf(long personId) {
        Person p = repo.getPerson(personId);
        return p == null ? "?" : p.name;
    }

    /** My rent status for the Rent card. */
    private String rentText(Person me) {
        com.team24.blockmate.data.entity.RentAgreement agreement = repo.getRentAgreementForTenant(me.id);
        if (agreement == null) return getString(R.string.rent_no_lease);
        com.team24.blockmate.engine.RentStatus status = com.team24.blockmate.engine.RentCalculator.statusOn(
                agreement, repo.getRentPayments(agreement.id), LocalDate.now());
        if (status.arrearsCents > 0) return getString(R.string.rent_arrears,
                Money.format(status.arrearsCents), status.daysOverdue);
        return getString(R.string.rent_paid_to, Dates.format(status.paidUpTo, Session.uiLocale(requireContext())));
    }

    /** Available items sold by other people who live on my floor. */
    private int countOnMyFloor(Person me, int myLevel) {
        int count = 0;
        for (Listing l : repo.getListings()) {
            if (l.status != ListingStatus.AVAILABLE || l.sellerId == me.id) {
                continue;
            }
            Person seller = repo.getPerson(l.sellerId);
            if (seller != null && seller.unitId != null && repo.getUnit(seller.unitId).level == myLevel) {
                count++;
            }
        }
        return count;
    }

    @Override
    public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
        menuInflater.inflate(R.menu.menu_home, menu);
    }

    @Override
    public boolean onMenuItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.demo_add_late_gas) {
            // Do not post a second identical late gas bill if the presenter taps twice.
            boolean alreadyAdded = false;
            for (BillRecord bill : repo.getBillsForUnit(DemoSeed.UNIT_508)) {
                if ("Gas, arrived late".equals(bill.note)) {
                    alreadyAdded = true;
                    break;
                }
            }
            if (alreadyAdded) {
                Snackbar.make(binding.getRoot(), R.string.demo_gas_already_added, Snackbar.LENGTH_SHORT).show();
            } else {
                try {
                    new SettlementService(repo).addBill(DemoSeed.lateGasBill(LocalDate.now()), Collections.emptyList());
                    Snackbar.make(binding.getRoot(), R.string.demo_gas_added, Snackbar.LENGTH_SHORT).show();
                } catch (IllegalArgumentException | IllegalStateException error) {
                    Snackbar.make(binding.getRoot(), R.string.demo_gas_error, Snackbar.LENGTH_SHORT).show();
                }
            }
            bind();
            return true;
        }
        if (id == R.id.demo_reset) {
            repo.resetDemoData(LocalDate.now());
            bind();
            Snackbar.make(binding.getRoot(), R.string.demo_reset_done, Snackbar.LENGTH_SHORT).show();
            return true;
        }
        return false;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
