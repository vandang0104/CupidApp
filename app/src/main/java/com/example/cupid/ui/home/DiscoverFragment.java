package com.example.cupid.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentDiscoverBinding;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

/** 5. Khám phá — one sample profile from the design, then an empty state. */
public class DiscoverFragment extends Fragment {

    private static final String STATE_DISMISSED = "dismissed";

    private FragmentDiscoverBinding binding;
    private boolean dismissed;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDiscoverBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);
        if (savedInstanceState != null) {
            dismissed = savedInstanceState.getBoolean(STATE_DISMISSED);
        }

        for (String interest : Interests.defaults(requireContext()).subList(0, 3)) {
            binding.commonInterests.addView(Interests.badge(requireContext(), interest));
        }
        binding.openFilter.setOnClickListener(v -> openFilter());
        binding.emptyOpenFilter.setOnClickListener(v -> openFilter());
        binding.profileCard.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_home_to_match)
        );
        binding.skip.setOnClickListener(v -> dismissProfile(-1, false));
        binding.like.setOnClickListener(v -> dismissProfile(1, true));
        renderProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        renderActiveFilters();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_DISMISSED, dismissed);
    }

    private void openFilter() {
        NavHostFragment.findNavController(this).navigate(R.id.action_home_to_filter);
    }

    private void renderActiveFilters() {
        FilterState filter = FilterState.get(requireContext());
        binding.activeFilters.removeAllViews();
        Chip age = Interests.badge(requireContext(),
                getString(R.string.discover_age_range, filter.ageMin, filter.ageMax));
        Chip distance = Interests.badge(requireContext(),
                getString(R.string.discover_distance, filter.distanceKm));
        binding.activeFilters.addView(age);
        binding.activeFilters.addView(distance);
        // Badges are not clickable themselves, so taps fall through to the group.
        binding.activeFilters.setOnClickListener(v -> openFilter());
    }

    /** Swipes the card away to the left (skip) or right (like). */
    private void dismissProfile(int direction, boolean liked) {
        if (dismissed) {
            return;
        }
        dismissed = true;
        binding.skip.setEnabled(false);
        binding.like.setEnabled(false);
        binding.profileCard.animate()
                .translationX(direction * binding.profileCard.getWidth() * 1.2f)
                .rotation(direction * 12f)
                .alpha(0f)
                .setDuration(320)
                .withEndAction(() -> {
                    if (binding != null) {
                        renderProfile();
                    }
                })
                .start();
        if (liked) {
            Snackbar.make(binding.getRoot(),
                            getString(R.string.discover_liked, getString(R.string.sample_profile_first_name)),
                            Snackbar.LENGTH_SHORT)
                    .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                    .show();
        }
    }

    private void renderProfile() {
        binding.profileCard.setVisibility(dismissed ? View.INVISIBLE : View.VISIBLE);
        binding.actions.setVisibility(dismissed ? View.GONE : View.VISIBLE);
        binding.emptyState.setVisibility(dismissed ? View.VISIBLE : View.GONE);
        if (dismissed) {
            binding.emptyState.setAlpha(0f);
            binding.emptyState.animate().alpha(1f).setDuration(250).start();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
