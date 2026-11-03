package com.example.cupid.ui.friends;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentFriendsBinding;
import com.example.cupid.databinding.ItemFriendBinding;
import com.example.cupid.ui.common.SystemBars;

/** 6.1 Bạn bè — dữ liệu demo hardcode. */
public class FriendsFragment extends Fragment {

    private static final class Friend {
        final String name;
        final int age;
        final String status;
        @DrawableRes final int avatar;

        Friend(String name, int age, String status, int avatar) {
            this.name = name;
            this.age = age;
            this.status = status;
            this.avatar = avatar;
        }
    }

    // TODO: thay avatar bằng ảnh export từ Figma (hiện dùng tạm 2 ảnh có sẵn).
    private static final Friend[] DEMO = {
            new Friend("Hoàng Nam", 28, "Đang hoạt động", R.drawable.img_my_profile),
            new Friend("Thảo Linh", 25, "TP. Hồ Chí Minh", R.drawable.img_profile_sample),
            new Friend("Tuấn Minh", 27, "Hoạt động 1 giờ trước", R.drawable.img_my_profile),
    };
    private static final int REQUEST_COUNT = 1;

    private FragmentFriendsBinding binding;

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

        binding.tabs.tabLeft.setText(getString(R.string.friends_tab_friends, DEMO.length));
        binding.tabs.tabRight.setText(getString(R.string.friends_tab_requests, REQUEST_COUNT));

        for (Friend f : DEMO) {
            ItemFriendBinding row = ItemFriendBinding.inflate(getLayoutInflater(), binding.friendList, false);
            String name = getString(R.string.profile_name_age, f.name, f.age);
            row.avatar.setImageResource(f.avatar);
            row.name.setText(name);
            row.status.setText(f.status);
            row.chat.setContentDescription(getString(R.string.friends_open_chat, f.name));
            row.chat.setOnClickListener(v -> { });
            binding.friendList.addView(row.getRoot());
        }

        // TODO(navigation): chuông, chấp nhận/từ chối, tìm thêm bạn mới — nối sau.
        binding.notifications.setOnClickListener(v -> { });
        binding.accept.setOnClickListener(v -> { });
        binding.decline.setOnClickListener(v -> { });
        binding.findMore.setOnClickListener(v -> { });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}