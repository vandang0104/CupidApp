package com.example.cupid.ui.notifications;

import android.os.Bundle;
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
import com.example.cupid.data.model.NotificationItem;
import com.example.cupid.data.model.NotificationsReadRequest;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.UnreadCount;
import com.example.cupid.data.model.UserCard;
import com.example.cupid.databinding.FragmentNotificationsBinding;
import com.example.cupid.databinding.ItemNotificationBinding;
import com.example.cupid.push.PushRoute;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.OffsetPaging;
import com.example.cupid.ui.common.RouteNavigator;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TimeFormat;
import com.example.cupid.ui.feed.Reactions;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 9. Thông báo — GET /notifications: ghép đôi, kết bạn, bình luận, cảm xúc (tin nhắn chỉ có push). */
public class NotificationsFragment extends Fragment {

    private static final String STATE_UNREAD_TAB = "unread_tab";
    private static final int PAGE_SIZE = 20;

    private FragmentNotificationsBinding binding;
    private final List<NotificationItem> items = new ArrayList<>();
    private int unreadCount;
    private boolean hasMore;
    private boolean loading;
    private boolean loaded;
    private boolean unreadTab;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            unreadTab = savedInstanceState.getBoolean(STATE_UNREAD_TAB);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.tabs.tabLeft.setOnClickListener(v -> selectTab(false));
        binding.tabs.tabRight.setOnClickListener(v -> selectTab(true));
        binding.markAll.setOnClickListener(v -> markAllRead());
        binding.endNote.setOnClickListener(v -> {
            if (hasMore && !loading) {
                load(true);
            }
        });
        render();
        load(false);
    }

    private void selectTab(boolean unread) {
        unreadTab = unread;
        render();
    }

    /** {@code more} = tải thêm trang sau; không thì tải lại từ đầu. */
    private void load(boolean more) {
        loading = true;
        // Thông báo mới chèn lên đầu làm cả danh sách trôi xuống: lấy chồng lên và bỏ cái đã có.
        int offset = more ? OffsetPaging.offset(items.size()) : 0;
        int limit = more ? OffsetPaging.limit(PAGE_SIZE) : PAGE_SIZE;
        ApiClient.getApiService(requireContext()).getNotifications(limit, offset)
                .enqueue(new ApiCallback<Page<NotificationItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<NotificationItem> page) {
                        loading = false;
                        loaded = true;
                        if (!more) {
                            items.clear();
                        }
                        if (page != null) {
                            OffsetPaging.appendNew(items, page.getItems(), NotificationItem::getId);
                            hasMore = page.isHasMore();
                            if (page.getUnreadCount() != null) {
                                unreadCount = page.getUnreadCount();
                            }
                        }
                        render();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        loading = false;
                        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG)
                                .setAction(R.string.action_retry, v -> load(more))
                                .show();
                    }
                });
    }

    private void markAllRead() {
        markRead(NotificationsReadRequest.all());
        String now = TimeFormat.nowIso();
        for (NotificationItem item : items) {
            if (item.getReadAt() == null) {
                item.setReadAt(now);
            }
        }
        unreadCount = 0;
        render();
    }

    private void markRead(NotificationsReadRequest request) {
        ApiClient.getApiService(requireContext()).markNotificationsRead(request)
                .enqueue(new ApiCallback<UnreadCount>(this) {
                    @Override
                    protected void onSuccess(@Nullable UnreadCount result) {
                        if (result != null && unreadCount != result.getUnreadCount()) {
                            unreadCount = result.getUnreadCount();
                            render();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        // Lần mở sau server vẫn báo chưa đọc, không cần làm phiền người dùng.
                    }
                });
    }

    private void render() {
        binding.newCount.setVisibility(unreadCount > 0 ? View.VISIBLE : View.GONE);
        binding.newCount.setText(getString(R.string.notifications_new_count, unreadCount));
        binding.markAll.setVisibility(unreadCount > 0 ? View.VISIBLE : View.GONE);
        binding.tabs.tabLeft.setText(R.string.notifications_tab_all);
        binding.tabs.tabRight.setText(unreadCount > 0
                ? getString(R.string.notifications_tab_unread, unreadCount)
                : getString(R.string.notifications_tab_unread_none));
        styleTab(binding.tabs.tabLeft, !unreadTab);
        styleTab(binding.tabs.tabRight, unreadTab);

        binding.list.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        int shown = 0;
        for (NotificationItem item : items) {
            if (!unreadTab || item.getReadAt() == null) {
                binding.list.addView(createRow(inflater, item));
                shown++;
            }
        }
        if (!loaded) {
            binding.endNote.setText("");
        } else if (hasMore) {
            binding.endNote.setText(R.string.notifications_load_more);
        } else if (shown == 0) {
            binding.endNote.setText(unreadTab ? R.string.notifications_empty : R.string.notifications_none);
        } else {
            binding.endNote.setText(R.string.notifications_end);
        }
        binding.endNote.setTextColor(ContextCompat.getColor(requireContext(),
                hasMore ? R.color.cupid_rose : R.color.cupid_text_hint));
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

    private View createRow(LayoutInflater inflater, NotificationItem item) {
        boolean isRead = item.getReadAt() != null;
        ItemNotificationBinding row = ItemNotificationBinding.inflate(inflater, binding.list, false);
        UserCard actor = item.getActor();
        Images.load(row.avatar, actor == null ? null : actor.getMainPhotoUrl());
        row.message.setText(message(item));
        row.message.setTextColor(ContextCompat.getColor(requireContext(),
                isRead ? R.color.cupid_text_muted : R.color.cupid_text_dark));
        row.meta.setText(getString(R.string.notification_meta, TimeFormat.ago(item.getCreatedAt()),
                getString(category(item.getType()))));
        row.unreadDot.setVisibility(isRead ? View.GONE : View.VISIBLE);
        row.getRoot().setBackgroundResource(isRead ? R.drawable.bg_notification_read : R.drawable.bg_notification_unread);
        row.getRoot().setOnClickListener(v -> open(item));
        return row.getRoot();
    }

    private void open(NotificationItem item) {
        if (item.getReadAt() == null) {
            item.setReadAt(TimeFormat.nowIso());
            unreadCount = Math.max(0, unreadCount - 1);
            markRead(NotificationsReadRequest.only(Collections.singletonList(item.getId())));
        }
        PushRoute route = PushRoute.of(item.routeData());
        if (route.getTarget() == PushRoute.Target.NONE) {
            render();
        } else {
            RouteNavigator.open(this, route);
        }
    }

    private String message(NotificationItem item) {
        UserCard actor = item.getActor();
        String name = actor == null ? getString(R.string.notification_someone) : actor.getDisplayName();
        String type = item.getType() == null ? "" : item.getType();
        switch (type) {
            case PushRoute.TYPE_NEW_MATCH:
                return getString(R.string.notification_new_match, name);
            case PushRoute.TYPE_FRIEND_REQUEST:
                return getString(R.string.notification_friend_request, name);
            case PushRoute.TYPE_FRIEND_ACCEPTED:
                return getString(R.string.notification_friend_accepted, name);
            case PushRoute.TYPE_POST_COMMENT:
                return getString(R.string.notification_post_comment, name);
            case PushRoute.TYPE_POST_REACTION:
                String reaction = item.getData() == null ? null : item.getData().get("reaction");
                return getString(R.string.notification_post_reaction, name, Reactions.emoji(reaction));
            default:
                return getString(R.string.notification_other, name);
        }
    }

    private static int category(@Nullable String type) {
        if (PushRoute.TYPE_NEW_MATCH.equals(type)) {
            return R.string.notification_category_match;
        }
        if (PushRoute.TYPE_FRIEND_REQUEST.equals(type) || PushRoute.TYPE_FRIEND_ACCEPTED.equals(type)) {
            return R.string.notification_category_friend;
        }
        return R.string.notification_category_feed;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_UNREAD_TAB, unreadTab);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
