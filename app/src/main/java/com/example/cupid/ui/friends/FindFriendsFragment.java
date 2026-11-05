package com.example.cupid.ui.friends;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentFindFriendsBinding;
import com.example.cupid.databinding.ItemSuggestionBinding;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

/** 6. Tìm và kết bạn — dữ liệu demo hardcode. */
public class FindFriendsFragment extends Fragment {

    private enum Action { RESPOND, ADD, FRIEND }

    private static final class Suggestion {
        final String name;
        final int age;
        final String interests;
        @DrawableRes final int avatar;
        final Action action;

        Suggestion(String name, int age, String interests, int avatar, Action action) {
            this.name = name;
            this.age = age;
            this.interests = interests;
            this.avatar = avatar;
            this.action = action;
        }
    }

    private static final Suggestion[] DEMO = {
            new Suggestion("Ngọc Hạ", 24, "Đọc sách · Cà phê", R.drawable.img_profile_sample, Action.RESPOND),
            new Suggestion("Quỳnh Mai", 26, "Du lịch · Nấu ăn", R.drawable.img_profile_sample, Action.ADD),
            new Suggestion("Hoàng Nam", 28, "Âm nhạc · Thể thao", R.drawable.img_my_profile, Action.FRIEND),
    };
    private static final int FRIEND_COUNT = 3;

    private FragmentFindFriendsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFindFriendsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);

        String city = getString(R.string.sample_my_city);
        binding.tabs.tabLeft.setText(R.string.friends_tab_find);
        binding.tabs.tabRight.setText(getString(R.string.friends_tab_friends, FRIEND_COUNT));
        binding.count.setText(getString(R.string.friends_suggest_count, DEMO.length, city));

        for (Suggestion s : DEMO) {
            ItemSuggestionBinding row = ItemSuggestionBinding.inflate(getLayoutInflater(), binding.list, false);
            row.avatar.setImageResource(s.avatar);
            row.name.setText(getString(R.string.profile_name_age, s.name, s.age));
            row.city.setText(city);
            row.interests.setText(s.interests);
            bindAction(row, s.action, s.name);
            binding.list.addView(row.getRoot());
        }

        binding.notifications.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        );

        binding.tabs.tabRight.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
    }

    private void bindAction(ItemSuggestionBinding row, Action action, String name) {
        switch (action) {
            case RESPOND:
                row.action.setText(R.string.friends_action_respond);
                row.action.setOnClickListener(v -> {
                    Toast.makeText(requireContext(), "Đã chấp nhận lời mời từ " + name, Toast.LENGTH_SHORT).show();
                    row.action.setText(R.string.friends_action_friend);
                });
                break;
            case FRIEND:
                row.action.setText(R.string.friends_action_friend);
                row.action.setOnClickListener(v ->
                        Toast.makeText(requireContext(), "Đã là bạn bè với " + name, Toast.LENGTH_SHORT).show()
                );
                break;
            case ADD:
                row.action.setText(R.string.friends_action_add);
                row.action.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), R.color.cupid_primary)));
                row.action.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
                row.action.setStrokeWidth(0);
                row.action.setOnClickListener(v -> {
                    Toast.makeText(requireContext(), "Đã gửi lời mời kết bạn đến " + name, Toast.LENGTH_SHORT).show();
                    row.action.setText("Đã gửi");
                });
                break;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}