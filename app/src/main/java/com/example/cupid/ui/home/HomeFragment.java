package com.example.cupid.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.cupid.R;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentHomeBinding;
import com.example.cupid.ui.chat.MatchesFragment;
import com.example.cupid.ui.feed.FeedFragment;
import com.example.cupid.ui.friends.FriendsFragment;
import com.example.cupid.ui.profile.ProfileFragment;

/** Main shell with the bottom navigation: "Khám phá" and "Hồ sơ" are built, the rest are placeholders. */
public class HomeFragment extends Fragment {

    private static final String STATE_TAB = "tab";

    private FragmentHomeBinding binding;
    // Survives the view being rebuilt when coming back from 5.1 or 10.1.
    private int currentTab = R.id.tab_discover;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            currentTab = savedInstanceState.getInt(STATE_TAB, R.id.tab_discover);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TAB, currentTab);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (ProfileRepository.cached() == null) {
            ProfileRepository.load(requireContext(), null); // Lời chào ở Bảng tin, tuổi ở Bộ lọc...
        }
        RealtimeClient.connect(requireContext()); // Tin mới, đang gõ, online cho các màn chat.
        showTab(currentTab);
        binding.bottomNav.getMenu().findItem(currentTab).setChecked(true);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        binding.bottomNav.setOnItemReselectedListener(item -> {
        });
    }

    private void showTab(int tabId) {
        currentTab = tabId;
        FragmentManager manager = getChildFragmentManager();
        String tag = "tab_" + tabId;
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        for (Fragment fragment : manager.getFragments()) {
            if (!tag.equals(fragment.getTag())) {
                transaction.hide(fragment);
            }
        }
        Fragment target = manager.findFragmentByTag(tag);
        if (target == null) {
            transaction.add(R.id.tab_container, createTab(tabId), tag);
        } else {
            transaction.show(target);
        }
        transaction.commit();
    }

    private static Fragment createTab(int tabId) {
        if (tabId == R.id.tab_friends) return new FriendsFragment();
        if (tabId == R.id.tab_feed) return new FeedFragment();
        if (tabId == R.id.tab_matches) return new MatchesFragment();
        if (tabId == R.id.tab_profile) return new ProfileFragment();
        return new DiscoverFragment();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
