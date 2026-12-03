package com.example;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.ui.explore.ExploreFragment;
import com.example.ui.home.HomeFragment;
import com.example.ui.tools.ToolsFragment;
import com.example.ui.watchlist.WatchlistFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigationrail.NavigationRailView;

public class MainActivity extends AppCompatActivity {
    private static final String KEY_SELECTED_TAB = "selected_tab";
    private int currentTabId = R.id.nav_home;

    private BottomNavigationView bottomNav;
    private NavigationRailView navRail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View rootView = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, 0);
            return insets;
        });

        bottomNav = findViewById(R.id.bottom_nav);
        navRail = findViewById(R.id.nav_rail);

        if (savedInstanceState != null) {
            currentTabId = savedInstanceState.getInt(KEY_SELECTED_TAB, R.id.nav_home);
        } else {
            switchFragment(R.id.nav_home);
        }

        if (bottomNav != null) {
            bottomNav.setSelectedItemId(currentTabId);
            bottomNav.setOnItemSelectedListener(item -> {
                switchFragment(item.getItemId());
                return true;
            });
        }

        if (navRail != null) {
            navRail.setSelectedItemId(currentTabId);
            navRail.setOnItemSelectedListener(item -> {
                switchFragment(item.getItemId());
                return true;
            });
        }
    }

    public void selectNavTab(int menuId) {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(menuId);
        } else if (navRail != null) {
            navRail.setSelectedItemId(menuId);
        } else {
            switchFragment(menuId);
        }
    }

    private void switchFragment(int menuId) {
        currentTabId = menuId;
        Fragment target;
        if (menuId == R.id.nav_explore) {
            target = new ExploreFragment();
        } else if (menuId == R.id.nav_tools) {
            target = new ToolsFragment();
        } else if (menuId == R.id.nav_watchlist) {
            target = new WatchlistFragment();
        } else {
            target = new HomeFragment();
        }
        getSupportFragmentManager()
            .beginTransaction()
            .replace(R.id.fragment_container, target)
            .commit();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_SELECTED_TAB, currentTabId);
    }
}
