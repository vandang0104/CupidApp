package com.example.cupid.ui.notifications;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentNotificationsBinding;
import com.example.cupid.databinding.ItemNotificationBinding;
import com.example.cupid.ui.common.SystemBars;

/** 9. Thông báo — dữ liệu mẫu theo Figma, vì backend chưa có API thông báo. */
public class NotificationsFragment extends Fragment {

    private static final String STATE_READ = "read";
    private static final String STATE_UNREAD_TAB = "unread_tab";

    private static final Item[] ITEMS = {
            new Item(R.string.notification_1, R.string.notification_1_meta,
                    R.drawable.img_profile_sample, R.id.action_notifications_to_chat),
            new Item(R.string.notification_2, R.string.notification_2_meta,
                    R.drawable.img_profile_sample, R.id.action_notifications_to_findFriends),
            new Item(R.string.notification_3, R.string.notification_3_meta,
                    R.drawable.img_profile_sample, R.id.action_notifications_to_comments),
            new Item(R.string.notification_4, R.string.notification_4_meta,
                    R.drawable.img_my_profile, R.id.action_notifications_to_comments),
            new Item(R.string.notification_5, R.string.notification_5_meta,
                    R.drawable.img_profile_sample, R.id.action_notifications_to_chat),
    };

    private FragmentNotificationsBinding binding;
    private boolean[] read = {false, false, false, true, true};
    private boolean unreadTab;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            boolean[] saved = savedInstanceState.getBooleanArray(STATE_READ);
            if (saved != null && saved.length == ITEMS.length) {
                read = saved;
            }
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
        binding.markAll.setOnClickListener(v -> {
            for (int i = 0; i < read.length; i++) {
                read[i] = true;
            }
            render();
        });
        render();
    }

    private void selectTab(boolean unread) {
        unreadTab = unread;
        render();
    }

    private int unreadCount() {
        int count = 0;
        for (boolean isRead : read) {
            if (!isRead) {
                count++;
            }
        }
        return count;
    }

    private void render() {
        int unread = unreadCount();
        binding.newCount.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
        binding.newCount.setText(getString(R.string.notifications_new_count, unread));
        binding.markAll.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
        binding.tabs.tabLeft.setText(R.string.notifications_tab_all);
        binding.tabs.tabRight.setText(unread > 0
                ? getString(R.string.notifications_tab_unread, unread)
                : getString(R.string.notifications_tab_unread_none));
        styleTab(binding.tabs.tabLeft, !unreadTab);
        styleTab(binding.tabs.tabRight, unreadTab);

        binding.list.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        int shown = 0;
        for (int i = 0; i < ITEMS.length; i++) {
            if (!unreadTab || !read[i]) {
                binding.list.addView(createRow(inflater, i));
                shown++;
            }
        }
        binding.endNote.setText(shown == 0 ? R.string.notifications_empty : R.string.notifications_end);
    }

    private void styleTab(android.widget.TextView tab, boolean selected) {
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_segment_selected);
        } else {
            tab.setBackground(null);
        }
        tab.setTextColor(ContextCompat.getColor(requireContext(),
                selected ? R.color.cupid_rose : R.color.cupid_text_muted));
    }

    private View createRow(LayoutInflater inflater, int index) {
        Item item = ITEMS[index];
        boolean isRead = read[index];
        ItemNotificationBinding row = ItemNotificationBinding.inflate(inflater, binding.list, false);
        row.avatar.setImageResource(item.avatar);
        row.message.setText(item.message);
        row.message.setTextColor(ContextCompat.getColor(requireContext(),
                isRead ? R.color.cupid_text_muted : R.color.cupid_text_dark));
        row.meta.setText(item.meta);
        row.unreadDot.setVisibility(isRead ? View.GONE : View.VISIBLE);
        row.getRoot().setBackgroundResource(isRead ? R.drawable.bg_notification_read : R.drawable.bg_notification_unread);
        row.getRoot().setOnClickListener(v -> {
            read[index] = true;
            NavHostFragment.findNavController(this).navigate(item.destination);
        });
        return row.getRoot();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBooleanArray(STATE_READ, read);
        outState.putBoolean(STATE_UNREAD_TAB, unreadTab);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private static final class Item {
        @StringRes
        final int message;
        @StringRes
        final int meta;
        @DrawableRes
        final int avatar;
        @IdRes
        final int destination;

        Item(int message, int meta, int avatar, int destination) {
            this.message = message;
            this.meta = meta;
            this.avatar = avatar;
            this.destination = destination;
        }
    }
}
