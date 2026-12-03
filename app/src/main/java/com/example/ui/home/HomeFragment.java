package com.example.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.MainActivity;
import com.example.R;
import com.example.data.repository.SeedCatalog;
import com.example.databinding.FragmentHomeBinding;
import com.example.model.AppItem;
import com.example.ui.AsoViewModel;
import com.example.ui.adapters.AppAdapter;
import com.example.ui.adapters.PublicSourceAdapter;
import com.example.ui.detail.AppDetailActivity;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private AsoViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(AsoViewModel.class);

        binding.rvPublicSources.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPublicSources.setAdapter(new PublicSourceAdapter(SeedCatalog.getPublicSources()));

        AppAdapter featuredAdapter = new AppAdapter(false, new AppAdapter.OnAppClickListener() {
            @Override
            public void onAppClick(AppItem app) {
                Intent intent = new Intent(requireContext(), AppDetailActivity.class);
                intent.putExtra(AppDetailActivity.EXTRA_APP_ITEM, app);
                startActivity(intent);
            }

            @Override
            public void onSaveClick(AppItem app) {
                viewModel.getRepository().addAppToDefaultWatchlist(app, listName -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "Saved to " + listName, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        featuredAdapter.submitList(SeedCatalog.getFeaturedApps());
        binding.rvFeaturedApps.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFeaturedApps.setAdapter(featuredAdapter);

        for (String line : SeedCatalog.getWhatsNewList()) {
            TextView tv = new TextView(requireContext());
            tv.setText("• " + line);
            tv.setTextSize(13f);
            tv.setPadding(0, 10, 0, 2);
            binding.llWhatsNew.addView(tv);
        }

        binding.btnHomeSearch.setOnClickListener(v -> triggerHomeSearch());
        binding.etHomeSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                triggerHomeSearch();
                return true;
            }
            return false;
        });

        binding.btnQuickCharts.setOnClickListener(v -> {
            viewModel.requestExploreTab(1);
            navigateToMainTab(R.id.nav_explore);
        });
        binding.btnQuickKeywords.setOnClickListener(v -> {
            viewModel.requestToolsTab(0);
            navigateToMainTab(R.id.nav_tools);
        });
        binding.btnQuickAudit.setOnClickListener(v -> {
            viewModel.requestToolsTab(1);
            navigateToMainTab(R.id.nav_tools);
        });
        binding.btnQuickCompare.setOnClickListener(v -> {
            viewModel.requestToolsTab(2);
            navigateToMainTab(R.id.nav_tools);
        });
        binding.btnQuickNewLaunches.setOnClickListener(v -> {
            viewModel.requestExploreTab(2);
            navigateToMainTab(R.id.nav_explore);
        });
        binding.btnQuickAppAds.setOnClickListener(v -> {
            viewModel.requestToolsTab(4);
            navigateToMainTab(R.id.nav_tools);
        });
        binding.btnQuickTrending.setOnClickListener(v -> {
            viewModel.requestExploreTab(3);
            navigateToMainTab(R.id.nav_explore);
        });
    }

    private void triggerHomeSearch() {
        CharSequence raw = binding.etHomeSearch.getText();
        String query = raw != null ? raw.toString().trim() : "";
        if (!query.isEmpty()) {
            viewModel.requestSearchQuery(query);
        }
        viewModel.requestExploreTab(0);
        navigateToMainTab(R.id.nav_explore);
    }

    private void navigateToMainTab(int menuId) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).selectNavTab(menuId);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
