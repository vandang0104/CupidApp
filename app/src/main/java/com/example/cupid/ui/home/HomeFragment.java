package com.example.cupid.ui.home;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.cupid.R;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentHomeBinding;
import com.example.cupid.push.PushRoute;
import com.example.cupid.push.PushTokens;
import com.example.cupid.ui.chat.MatchesFragment;
import com.example.cupid.ui.common.RouteNavigator;
import com.example.cupid.ui.feed.FeedFragment;
import com.example.cupid.ui.friends.FriendsFragment;
import com.example.cupid.ui.profile.ProfileFragment;
import com.google.android.material.badge.BadgeDrawable;

/** Main shell with the bottom navigation: "Khám phá" and "Hồ sơ" are built, the rest are placeholders. */
public class HomeFragment extends Fragment {

    private static final String STATE_TAB = "tab";
    private static final String PREFS_UI = "cupid_ui_prefs";
    private static final String KEY_NOTIFICATION_ASKED = "notification_permission_asked";

    /** Tab cần mở khi quay về Home (từ màn Thông báo hoặc push). */
    private static volatile int requestedTab;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            });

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
        PushTokens.register(requireContext());
        askNotificationPermissionOnce();
        showTab(currentTab);
        binding.bottomNav.getMenu().findItem(currentTab).setChecked(true);
        binding.bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        binding.bottomNav.setOnItemReselectedListener(item -> {
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        int tab = requestedTab;
        requestedTab = 0;
        if (tab != 0) {
            selectTab(tab);
        }
        PushRoute route = RouteNavigator.takePending();
        if (route != null) {
            RouteNavigator.open(this, route);
        }
    }

    public static void requestTab(int tabId) {
        requestedTab = tabId;
    }

    /** Đổi tab như khi bấm thanh điều hướng. */
    public void selectTab(int tabId) {
        if (binding != null) {
            binding.bottomNav.setSelectedItemId(tabId);
        }
    }

    /** Android 13+ phải xin quyền mới hiện được push. Chỉ hỏi một lần, sau đó người dùng tự bật trong Cài đặt. */
    private void askNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_UI, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_NOTIFICATION_ASKED, false)) {
            prefs.edit().putBoolean(KEY_NOTIFICATION_ASKED, true).apply();
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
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

    public void updateFriendsBadge(int count) {
        if (binding == null) {
            return;
        }
        if (count > 0) {
            BadgeDrawable badge = binding.bottomNav.getOrCreateBadge(R.id.tab_friends);
            badge.setVisible(true);
            badge.setNumber(count);
        } else {
            BadgeDrawable badge = binding.bottomNav.getBadge(R.id.tab_friends);
            if (badge != null) {
                badge.setVisible(false);
                badge.clearNumber();
            }
        }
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
