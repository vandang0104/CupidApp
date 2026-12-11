package com.example.cupid.ui.home;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.FriendItem;
import com.example.cupid.data.model.FriendRequestItem;
import com.example.cupid.data.model.Message;
import com.example.cupid.data.model.Page;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Main shell with the bottom navigation: "Khám phá" and "Hồ sơ" are built, the rest are placeholders. */
public class HomeFragment extends Fragment implements RealtimeClient.Listener {

    private static final String STATE_TAB = "tab";
    private static final String PREFS_UI = "cupid_ui_prefs";
    private static final String KEY_NOTIFICATION_ASKED = "notification_permission_asked";
    /** Tối đa của server cho một trang; tab Ghép đôi cũng chỉ liệt kê bấy nhiêu hội thoại. */
    private static final int BADGE_PAGE = 50;
    private static final int MAX_FRIEND_PAGES = 20;
    /** Nhiều tin tới liền nhau thì chỉ tải lại một lần. */
    private static final long MESSAGE_REFRESH_DELAY_MS = 600;

    /** Tab cần mở khi quay về Home (từ màn Thông báo hoặc push). */
    private static volatile int requestedTab;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
            });

    private FragmentHomeBinding binding;
    // Survives the view being rebuilt when coming back from 5.1 or 10.1.
    private int currentTab = R.id.tab_discover;

    // Dữ liệu cho badge, tính ngay khi vào Home dù chưa mở tab Bạn bè hay Ghép đôi.
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refreshConversations = this::loadBadgeConversations;
    private final List<ConversationItem> badgeConversations = new ArrayList<>();
    private final Set<String> friendIds = new HashSet<>();
    private int incomingRequests;
    private int badgeGeneration;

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
        RealtimeClient.addListener(this);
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
        refreshBadges(); // Cả khi quay lại từ màn chat: tin vừa đọc phải trừ khỏi badge.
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

    // ---------- Badge Bạn bè / Ghép đôi ----------

    /** Tải lại lời mời, danh sách bạn và hội thoại rồi tính lại hai badge (vd sau khi chấp nhận lời mời). */
    public void refreshBadges() {
        if (binding == null) {
            return;
        }
        badgeGeneration++;
        handler.removeCallbacks(refreshConversations);
        loadFriendIds(badgeGeneration, 0, new HashSet<>());
        ApiClient.getApiService(requireContext()).getFriendRequests("incoming", BADGE_PAGE, 0)
                .enqueue(new ApiCallback<Page<FriendRequestItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<FriendRequestItem> page) {
                        incomingRequests = page == null ? 0 : page.getItems().size();
                        renderBadges();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        // Badge là phụ: lỗi mạng thì giữ số cũ.
                    }
                });
        loadBadgeConversations();
    }

    /** Tab Bạn bè vừa tải lại lời mời: badge theo đúng danh sách đang hiện, không chờ lượt tải sau. */
    public void onIncomingRequests(int count) {
        incomingRequests = count;
        renderBadges();
    }

    private void loadFriendIds(int generation, int offset, Set<String> collected) {
        ApiClient.getApiService(requireContext()).getFriends(BADGE_PAGE, offset)
                .enqueue(new ApiCallback<Page<FriendItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<FriendItem> page) {
                        if (generation != badgeGeneration) {
                            return; // Đã có lượt tải mới hơn.
                        }
                        List<FriendItem> items = page == null ? new ArrayList<>() : page.getItems();
                        for (FriendItem item : items) {
                            if (item.getUser() != null) {
                                collected.add(item.getUser().getId());
                            }
                        }
                        int next = offset + items.size();
                        if (page != null && page.isHasMore() && !items.isEmpty()
                                && next < BADGE_PAGE * MAX_FRIEND_PAGES) {
                            loadFriendIds(generation, next, collected);
                            return;
                        }
                        friendIds.clear();
                        friendIds.addAll(collected);
                        renderBadges();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                    }
                });
    }

    private void loadBadgeConversations() {
        if (binding == null) {
            return;
        }
        ApiClient.getApiService(requireContext()).getConversations(BADGE_PAGE, 0)
                .enqueue(new ApiCallback<Page<ConversationItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<ConversationItem> page) {
                        badgeConversations.clear();
                        if (page != null) {
                            badgeConversations.addAll(page.getItems());
                        }
                        renderBadges();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                    }
                });
    }

    private void renderBadges() {
        if (binding == null) {
            return;
        }
        setBadge(R.id.tab_friends, UnreadBadges.friends(incomingRequests, badgeConversations, friendIds));
        setBadge(R.id.tab_matches, UnreadBadges.matches(badgeConversations));
    }

    private void setBadge(int tabId, int count) {
        if (count > 0) {
            BadgeDrawable badge = binding.bottomNav.getOrCreateBadge(tabId);
            badge.setVisible(true);
            badge.setNumber(count);
        } else {
            BadgeDrawable badge = binding.bottomNav.getBadge(tabId);
            if (badge != null) {
                badge.setVisible(false);
                badge.clearNumber();
            }
        }
    }

    /** Tin mới (socket message:new): số chưa đọc đổi, tải lại hội thoại. */
    @Override
    public void onMessage(@NonNull Message message) {
        handler.removeCallbacks(refreshConversations);
        handler.postDelayed(refreshConversations, MESSAGE_REFRESH_DELAY_MS);
    }

    @Override
    public void onReconnected() {
        refreshBadges();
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
        RealtimeClient.removeListener(this);
        handler.removeCallbacks(refreshConversations);
        binding = null;
    }
}
