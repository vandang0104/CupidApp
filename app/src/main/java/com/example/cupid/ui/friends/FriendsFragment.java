package com.example.cupid.ui.friends;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentFriendsBinding;
import com.example.cupid.databinding.ItemFriendBinding;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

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
            row.chat.setOnClickListener(v -> navigateToChat());
            row.getRoot().setOnClickListener(v -> navigateToChat());
            binding.friendList.addView(row.getRoot());
        }

        binding.notifications.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        );

        binding.accept.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Đã chấp nhận lời mời kết bạn", Toast.LENGTH_SHORT).show();
            binding.requestCard.setVisibility(View.GONE);
        });

        binding.decline.setOnClickListener(v -> {
            Toast.makeText(requireContext(), "Đã từ chối lời mời", Toast.LENGTH_SHORT).show();
            binding.requestCard.setVisibility(View.GONE);
        });

        binding.findMore.setOnClickListener(v -> navigateToFindFriends());
        binding.tabs.tabRight.setOnClickListener(v -> navigateToFindFriends());
    }

    private void navigateToChat() {
        try {
            NavHostFragment.findNavController(this).navigate(R.id.action_home_to_chat);
        } catch (Exception ignored) {
            try {
                NavHostFragment.findNavController(requireParentFragment()).navigate(R.id.action_home_to_chat);
            } catch (Exception e) {
                // Fallback safe
            }
        }
    }

    private void navigateToFindFriends() {
        try {
            NavHostFragment.findNavController(this).navigate(R.id.action_home_to_findFriends);
        } catch (Exception ignored) {
            try {
                NavHostFragment.findNavController(requireParentFragment()).navigate(R.id.action_home_to_findFriends);
            } catch (Exception e) {
                // Fallback safe
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}