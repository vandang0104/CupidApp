package com.example.cupid.ui.friends;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.FriendItem;
import com.example.cupid.data.model.FriendRequestItem;
import com.example.cupid.data.model.FriendshipItem;
import com.example.cupid.data.model.Message;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.UserCard;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.ui.home.HomeFragment;
import com.example.cupid.databinding.FragmentFriendsBinding;
import com.example.cupid.databinding.ItemFriendBinding;
import com.example.cupid.databinding.ItemFriendRequestBinding;
import com.example.cupid.databinding.ItemPersonActionBinding;
import com.example.cupid.ui.chat.ChatNavigator;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TimeFormat;
import com.example.cupid.ui.user.UserProfileFragment;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 6.1 Bạn bè — GET /friends, lời mời đến và đã gửi (GET /friends/requests), chấp nhận / từ chối / hủy. */
public class FriendsFragment extends Fragment implements RealtimeClient.Listener {

    private static final String STATE_REQUESTS_TAB = "requests_tab";
    private static final int PAGE_SIZE = 50;
    private static final long POLL_INTERVAL_MS = 4000;

    private FragmentFriendsBinding binding;
    private final List<FriendItem> friends = new ArrayList<>();
    private final List<FriendRequestItem> incoming = new ArrayList<>();
    private final List<FriendRequestItem> outgoing = new ArrayList<>();
    private final Map<String, Integer> unreadMap = new HashMap<>();
    private boolean requestsTab;
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (binding != null && isResumed()) {
                loadSilent();
            }
            pollHandler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            requestsTab = savedInstanceState.getBoolean(STATE_REQUESTS_TAB);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFriendsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);
        binding.notifications.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_global_notifications));
        binding.tabs.tabLeft.setOnClickListener(v -> selectTab(false));
        binding.tabs.tabRight.setOnClickListener(v -> selectTab(true));
        binding.findMore.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_home_to_findFriends));
        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderFriends();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        RealtimeClient.addListener(this);
        render();
    }

    /** Tab chỉ ẩn/hiện nên tải lại khi quay về màn này hoặc khi tab được mở. */
    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            load();
            pollHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        pollHandler.removeCallbacks(pollRunnable);
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && binding != null) {
            load();
            pollHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS);
        } else {
            pollHandler.removeCallbacks(pollRunnable);
        }
    }

    private void selectTab(boolean requests) {
        requestsTab = requests;
        render();
    }

    private void loadSilent() {
        ApiClient.getApiService(requireContext()).getFriends(PAGE_SIZE, 0)
                .enqueue(new ApiCallback<Page<FriendItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<FriendItem> page) {
                        if (page != null && binding != null) {
                            friends.clear();
                            friends.addAll(page.getItems());
                            renderFriends();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                    }
                });

        ApiClient.getApiService(requireContext()).getFriendRequests("incoming", PAGE_SIZE, 0)
                .enqueue(new ApiCallback<Page<FriendRequestItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<FriendRequestItem> page) {
                        if (page != null && binding != null) {
                            int oldSize = incoming.size();
                            incoming.clear();
                            incoming.addAll(page.getItems());
                            renderRequests();
                            updateBadge();
                            if (incoming.size() > oldSize) {
                                Snackbar.make(binding.getRoot(), "Bạn có lời mời kết bạn mới!", Snackbar.LENGTH_SHORT)
                                        .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                                        .show();
                            }
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                    }
                });

        ApiClient.getApiService(requireContext()).getConversations(50, 0)
                .enqueue(new ApiCallback<Page<ConversationItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<ConversationItem> page) {
                        unreadMap.clear();
                        if (page != null && binding != null) {
                            for (ConversationItem conv : page.getItems()) {
                                if (conv.getUser() != null) {
                                    unreadMap.put(conv.getUser().getId(), conv.getUnreadCount());
                                }
                            }
                        }
                        updateBadge();
                        renderFriends();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                    }
                });
    }

    private void load() {
        ApiClient.getApiService(requireContext()).getFriends(PAGE_SIZE, 0)
                .enqueue(new ApiCallback<Page<FriendItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<FriendItem> page) {
                        friends.clear();
                        if (page != null) {
                            friends.addAll(page.getItems());
                        }
                        render();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        showError(error);
                    }
                });
        loadRequests("incoming", incoming);
        loadRequests("outgoing", outgoing);
        loadUnread();
    }

    /** Số tin chưa đọc trên từng dòng bạn bè. Badge ở thanh điều hướng do HomeFragment tính. */
    private void loadUnread() {
        ApiClient.getApiService(requireContext()).getConversations(PAGE_SIZE, 0)
                .enqueue(new ApiCallback<Page<ConversationItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<ConversationItem> page) {
                        unreadMap.clear();
                        if (page != null) {
                            for (ConversationItem conv : page.getItems()) {
                                if (conv.getUser() != null) {
                                    unreadMap.put(conv.getUser().getId(), conv.getUnreadCount());
                                }
                            }
                        }
                        updateBadge();
                        renderFriends();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                    }
                });
    }

    private void updateBadge() {
        Fragment parent = getParentFragment();
        if (parent instanceof HomeFragment) {
            ((HomeFragment) parent).refreshBadges();
        }
    }

    private void loadRequests(String direction, List<FriendRequestItem> target) {
        ApiClient.getApiService(requireContext()).getFriendRequests(direction, PAGE_SIZE, 0)
                .enqueue(new ApiCallback<Page<FriendRequestItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<FriendRequestItem> page) {
                        target.clear();
                        if (page != null) {
                            target.addAll(page.getItems());
                        }
                        render();
                        if ("incoming".equals(direction) && getParentFragment() instanceof HomeFragment) {
                            ((HomeFragment) getParentFragment()).onIncomingRequests(target.size());
                            updateBadge();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        // Lỗi đã báo ở danh sách bạn bè (cùng lúc, cùng nguyên nhân).
                    }
                });
    }

    /** Lời mời vừa đổi (chấp nhận, từ chối, hủy): badge tab Bạn bè tính lại. */
    private void refreshHomeBadges() {
        Fragment parent = getParentFragment();
        if (parent instanceof HomeFragment) {
            ((HomeFragment) parent).refreshBadges();
        }
    }

    private void showError(ApiError error) {
        if (!isHidden()) {
            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_retry, v -> load())
                    .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                    .show();
        }
    }

    private void render() {
        if (binding == null) {
            return;
        }
        binding.tabs.tabLeft.setText(getString(R.string.friends_tab_friends, friends.size()));
        binding.tabs.tabRight.setText(getString(R.string.friends_tab_requests, incoming.size()));
        styleTab(binding.tabs.tabLeft, !requestsTab);
        styleTab(binding.tabs.tabRight, requestsTab);
        binding.friendsPanel.setVisibility(requestsTab ? View.GONE : View.VISIBLE);
        binding.requestsPanel.setVisibility(requestsTab ? View.VISIBLE : View.GONE);
        renderFriends();
        renderRequests();
    }

    private void styleTab(TextView tab, boolean selected) {
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_segment_selected);
        } else {
            tab.setBackground(null);
        }
        tab.setTextColor(ContextCompat.getColor(requireContext(),
                selected ? R.color.cupid_rose : R.color.cupid_text_muted));
    }

    private void renderFriends() {
        if (binding == null) {
            return;
        }
        String query = binding.search.getText() == null ? ""
                : Interests.normalize(binding.search.getText().toString());
        binding.friendList.removeAllViews();
        for (FriendItem friend : friends) {
            UserCard user = friend.getUser();
            if (!query.isEmpty() && !Interests.normalize(user.getDisplayName()).contains(query)) {
                continue;
            }
            ItemFriendBinding row = ItemFriendBinding.inflate(getLayoutInflater(), binding.friendList, false);
            Images.load(row.avatar, user.getMainPhotoUrl());
            row.name.setText(nameAge(user));
            String city = user.getCityName();
            String since = getString(R.string.friends_since, TimeFormat.agoInSentence(friend.getSince()));
            row.status.setText(city == null ? since : getString(R.string.friends_meta, city, since));
            
            Integer unreadObj = unreadMap.get(user.getId());
            int unread = unreadObj != null ? unreadObj : 0;
            row.unreadBadge.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
            row.unreadBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));

            row.chat.setContentDescription(getString(R.string.friends_open_chat, user.getDisplayName()));
            row.chat.setOnClickListener(v -> ChatNavigator.openWith(this, user.getId()));
            row.getRoot().setOnClickListener(v -> openProfile(user.getId()));
            binding.friendList.addView(row.getRoot());
        }
        boolean empty = binding.friendList.getChildCount() == 0;
        binding.friendList.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.friendsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.friendsEmpty.setText(friends.isEmpty() ? R.string.friends_empty : R.string.friends_search_empty);
    }

    private void renderRequests() {
        binding.requestsList.removeAllViews();
        for (FriendRequestItem request : incoming) {
            UserCard user = request.getUser();
            ItemFriendRequestBinding card = ItemFriendRequestBinding.inflate(getLayoutInflater(),
                    binding.requestsList, false);
            Images.load(card.avatar, user.getMainPhotoUrl());
            card.name.setText(nameAge(user));
            String when = TimeFormat.ago(request.getCreatedAt());
            String city = user.getCityName();
            card.meta.setText(city == null ? when : getString(R.string.friends_meta, city, when));
            List<String> common = user.getCommonInterestNames();
            card.note.setVisibility(common.isEmpty() ? View.GONE : View.VISIBLE);
            card.note.setText(getString(R.string.friends_request_common, TextUtils.join(", ", common)));
            card.accept.setOnClickListener(v -> accept(request, card));
            card.decline.setOnClickListener(v -> delete(request, card, R.string.friends_declined));
            card.getRoot().setOnClickListener(v -> openProfile(user.getId()));
            binding.requestsList.addView(card.getRoot());
        }
        binding.requestsEmpty.setVisibility(incoming.isEmpty() ? View.VISIBLE : View.GONE);

        binding.outgoingList.removeAllViews();
        binding.outgoingTitle.setVisibility(outgoing.isEmpty() ? View.GONE : View.VISIBLE);
        for (FriendRequestItem request : outgoing) {
            UserCard user = request.getUser();
            ItemPersonActionBinding row = ItemPersonActionBinding.inflate(getLayoutInflater(),
                    binding.outgoingList, false);
            Images.load(row.avatar, user.getMainPhotoUrl());
            row.name.setText(nameAge(user));
            row.subtitle.setText(getString(R.string.friends_outgoing_meta, TimeFormat.agoInSentence(request.getCreatedAt())));
            row.action.setText(R.string.friends_cancel_request);
            row.action.setOnClickListener(v -> {
                row.action.setEnabled(false);
                ApiClient.getApiService(requireContext()).deleteFriendRequest(request.getId())
                        .enqueue(afterChange(R.string.friends_cancelled, () -> row.action.setEnabled(true)));
            });
            row.getRoot().setOnClickListener(v -> openProfile(user.getId()));
            binding.outgoingList.addView(row.getRoot());
        }
    }

    private void accept(FriendRequestItem request, ItemFriendRequestBinding card) {
        setCardEnabled(card, false);
        ApiClient.getApiService(requireContext()).acceptFriendRequest(request.getId())
                .enqueue(new ApiCallback<FriendshipItem>(this) {
                    @Override
                    protected void onSuccess(@Nullable FriendshipItem item) {
                        snack(getString(R.string.friends_accepted, request.getUser().getDisplayName()));
                        load();
                        refreshHomeBadges();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        setCardEnabled(card, true);
                        onChangeFailed(error);
                    }
                });
    }

    private void delete(FriendRequestItem request, ItemFriendRequestBinding card, int doneMessage) {
        setCardEnabled(card, false);
        ApiClient.getApiService(requireContext()).deleteFriendRequest(request.getId())
                .enqueue(afterChange(doneMessage, () -> setCardEnabled(card, true)));
    }

    private ApiCallback<Void> afterChange(int doneMessage, Runnable onFailed) {
        return new ApiCallback<Void>(this) {
            @Override
            protected void onSuccess(@Nullable Void nothing) {
                snack(getString(doneMessage));
                load();
                refreshHomeBadges();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                onFailed.run();
                onChangeFailed(error);
            }
        };
    }

    /** Người kia vừa hủy / đã chấp nhận ở máy khác: tải lại cho đúng thay vì chỉ báo lỗi. */
    private void onChangeFailed(ApiError error) {
        snack(error.getMessage());
        if (error.getStatus() == 404 || error.getStatus() == 409) {
            load();
            refreshHomeBadges();
        }
    }

    private static void setCardEnabled(ItemFriendRequestBinding card, boolean enabled) {
        card.accept.setEnabled(enabled);
        card.decline.setEnabled(enabled);
    }

    private String nameAge(UserCard user) {
        return user.getAge() == null ? user.getDisplayName()
                : getString(R.string.profile_name_age, user.getDisplayName(), user.getAge());
    }

    private void openProfile(String userId) {
        NavHostFragment.findNavController(this).navigate(R.id.action_global_userProfile,
                UserProfileFragment.args(userId));
    }

    private void snack(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT)
                .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                .show();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_REQUESTS_TAB, requestsTab);
    }

    @Override
    public void onMessage(@NonNull Message message) {
        if (binding == null) {
            return;
        }
        loadUnread();
        // Chỉ báo khi tin đến từ bạn bè và đang nhìn tab Bạn bè; tin của người chỉ match nằm ở tab Ghép đôi.
        if (!isHidden() && isResumed() && isFriend(message.getSenderId())) {
            snack(getString(R.string.friends_new_message));
        }
    }

    private boolean isFriend(@Nullable String userId) {
        if (userId == null) {
            return false;
        }
        for (FriendItem friend : friends) {
            if (friend.getUser() != null && userId.equals(friend.getUser().getId())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        RealtimeClient.removeListener(this);
        binding = null;
    }
}
