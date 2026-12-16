package com.team24.blockmate;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.team24.blockmate.data.entity.Person;
import com.team24.blockmate.data.repo.BlockmateRepository;
import com.team24.blockmate.data.repo.RepositoryProvider;
import com.team24.blockmate.databinding.ActivityMainBinding;
import com.team24.blockmate.model.Role;
import com.team24.blockmate.ui.Navigator;
import com.team24.blockmate.ui.Screen;
import com.team24.blockmate.ui.Session;

import java.util.ArrayList;
import java.util.List;

/**
 * The single activity. Every screen is a Fragment swapped into {@code container}.
 * The toolbar holds the "Viewing as" identity switch and the EN/中文 toggle; the bottom nav
 * depends on the person's role and is hidden on the Building screen.
 */
public class MainActivity extends AppCompatActivity implements Navigator {

    private static final String KEY_SCREEN = "screen";

    private ActivityMainBinding binding;
    private BlockmateRepository repo;
    private Screen current = Screen.BUILDING;
    /** True while we change the selected nav item ourselves, so the listener does not navigate again. */
    private boolean syncingNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        repo = RepositoryProvider.get(this);

        setUpIdentitySpinner();
        applyRoleMenu();
        binding.bottomNav.setOnItemSelectedListener(item -> {
            Screen target = Screen.forNavItem(item.getItemId());
            if (!syncingNav && target != null) {
                show(target);
            }
            return true;
        });

        if (savedInstanceState == null) {
            show(Screen.BUILDING);
        } else {
            // The FragmentManager restores the fragment itself (e.g. after a language change).
            current = Screen.valueOf(savedInstanceState.getString(KEY_SCREEN, Screen.BUILDING.name()));
            updateChrome();
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_SCREEN, current.name());
    }

    @Override
    public void show(Screen screen) {
        current = screen;
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.container, screen.create(), screen.name())
                .commit();
        updateChrome();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_language) {
            String next = "zh".equals(Session.uiLanguage(this)) ? "en" : "zh";
            // AppCompat recreates the activity in the new language and remembers the choice.
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setUpIdentitySpinner() {
        List<Person> people = repo.getAllPeople();
        List<String> names = new ArrayList<>();
        int selected = 0;
        long currentId = Session.currentPersonId(this);
        for (int i = 0; i < people.size(); i++) {
            names.add(people.get(i).name);
            if (people.get(i).id == currentId) {
                selected = i;
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_identity, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.identitySpinner.setAdapter(adapter);
        binding.identitySpinner.setSelection(selected, false);
        binding.identitySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Person person = people.get(position);
                if (person.id != Session.currentPersonId(MainActivity.this)) {
                    switchIdentity(person);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    /** Becomes another person: new bottom nav, back to the Building screen, and that person's language. */
    private void switchIdentity(Person person) {
        Session.setCurrentPersonId(this, person.id);
        applyRoleMenu();
        show(Screen.BUILDING);
        if (person.language != null && !person.language.equals(Session.uiLanguage(this))) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(person.language));
        }
    }

    private boolean isLandlord() {
        return Session.currentPerson(this).role == Role.LANDLORD;
    }

    private void applyRoleMenu() {
        syncingNav = true;
        binding.bottomNav.getMenu().clear();
        binding.bottomNav.inflateMenu(isLandlord() ? R.menu.bottom_landlord : R.menu.bottom_resident);
        syncingNav = false;
    }

    private Screen firstTab() {
        return isLandlord() ? Screen.RENT : Screen.HOME;
    }

    private void updateChrome() {
        binding.bottomNav.setVisibility(current == Screen.BUILDING ? View.GONE : View.VISIBLE);
        // An on-screen back arrow on every page but the first, following the same order as system Back.
        if (current == Screen.BUILDING) {
            binding.toolbar.setNavigationIcon(null);
        } else {
            binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
            binding.toolbar.setNavigationContentDescription(R.string.nav_back);
            binding.toolbar.setNavigationOnClickListener(v -> goBack());
        }
        if (current.navItemId != 0 && binding.bottomNav.getMenu().findItem(current.navItemId) != null) {
            syncingNav = true;
            binding.bottomNav.setSelectedItemId(current.navItemId);
            syncingNav = false;
        }
    }

    /** Back goes tab -> first tab -> Building -> exit. */
    private void goBack() {
        if (current == Screen.BUILDING) {
            finish();
        } else if (current == firstTab()) {
            show(Screen.BUILDING);
        } else {
            show(firstTab());
        }
    }
}
