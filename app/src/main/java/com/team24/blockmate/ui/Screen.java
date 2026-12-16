package com.team24.blockmate.ui;

import androidx.fragment.app.Fragment;

import com.team24.blockmate.R;
import com.team24.blockmate.ui.bills.BillsFragment;
import com.team24.blockmate.ui.building.BuildingFragment;
import com.team24.blockmate.ui.home.HomeFragment;
import com.team24.blockmate.ui.market.MarketFragment;
import com.team24.blockmate.ui.notices.NoticesFragment;
import com.team24.blockmate.ui.rent.RentFragment;
import com.team24.blockmate.ui.settle.SettleFragment;

import java.util.function.Supplier;

/** Every screen in the app, with the fragment that draws it and its bottom-nav item (0 if none). */
public enum Screen {
    BUILDING(BuildingFragment::new, 0),
    HOME(HomeFragment::new, R.id.nav_home),
    BILLS(BillsFragment::new, R.id.nav_bills),
    SETTLE(SettleFragment::new, 0),
    RENT(RentFragment::new, R.id.nav_rent),
    NOTICES(NoticesFragment::new, R.id.nav_notices),
    MARKET(MarketFragment::new, R.id.nav_market);

    private final Supplier<Fragment> factory;
    public final int navItemId;

    Screen(Supplier<Fragment> factory, int navItemId) {
        this.factory = factory;
        this.navItemId = navItemId;
    }

    public Fragment create() {
        return factory.get();
    }

    /** The screen for a bottom-nav item, or null. */
    public static Screen forNavItem(int itemId) {
        for (Screen s : values()) {
            if (s.navItemId != 0 && s.navItemId == itemId) {
                return s;
            }
        }
        return null;
    }
}
