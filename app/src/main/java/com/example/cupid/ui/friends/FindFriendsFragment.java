package com.example.cupid.ui.friends;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentFindFriendsBinding;
import com.example.cupid.databinding.ItemSuggestionBinding;
import com.example.cupid.ui.common.SystemBars;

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

    // TODO: thay avatar bằng ảnh export từ Figma (hiện dùng tạm 2 ảnh có sẵn).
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
            bindAction(row, s.action);
            binding.list.addView(row.getRoot());
        }

        // TODO(navigation): chuông thông báo, tìm kiếm, các nút hành động — nối sau.
        binding.notifications.setOnClickListener(v -> { });
    }

    private void bindAction(ItemSuggestionBinding row, Action action) {
        switch (action) {
            case RESPOND:
                row.action.setText(R.string.friends_action_respond);
                break;
            case FRIEND:
                row.action.setText(R.string.friends_action_friend);
                break;
            case ADD:
                row.action.setText(R.string.friends_action_add);
                row.action.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), R.color.cupid_primary)));
                row.action.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
                row.action.setStrokeWidth(0);
                break;
        }
        row.action.setOnClickListener(v -> { });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}