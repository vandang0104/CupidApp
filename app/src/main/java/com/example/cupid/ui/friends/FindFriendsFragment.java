package com.example.cupid.ui.friends;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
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
import com.example.cupid.data.model.InterestModel;
import com.example.cupid.data.model.OtherUserProfile;
import com.example.cupid.data.model.Page;
import com.example.cupid.databinding.FragmentFindFriendsBinding;
import com.example.cupid.databinding.ItemSuggestionBinding;
import com.example.cupid.ui.chat.ChatNavigator;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.user.UserProfileFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/** 6. Tìm và kết bạn — GET /users/search theo tên, tên tài khoản hoặc UID; nút theo friendStatus. */
public class FindFriendsFragment extends Fragment {

    private static final long DEBOUNCE_MS = 300;
    private static final int PAGE_SIZE = 20;
    private static final int MAX_INTERESTS_SHOWN = 3;

    private FragmentFindFriendsBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<OtherUserProfile> results = new ArrayList<>();
    private final Runnable searchNow = this::search;
    @Nullable
    private Call<Page<OtherUserProfile>> inFlight;
    private boolean hasMore;
    private boolean searched;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFindFriendsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.tabs.tabLeft.setText(R.string.friends_tab_find);
        binding.tabs.tabRight.setText(R.string.friends_title);
        styleTab(binding.tabs.tabLeft, true);
        styleTab(binding.tabs.tabRight, false);
        binding.tabs.tabRight.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.notifications.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_global_notifications));
        binding.search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacks(searchNow);
                handler.postDelayed(searchNow, DEBOUNCE_MS);
            }
        });
        binding.search.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                handler.removeCallbacks(searchNow);
                search();
                return true;
            }
            return false;
        });
        render();
        if (query().length() > 0) {
            search(); // Quay lại từ hồ sơ: trạng thái kết bạn có thể đã đổi.
        }
    }

    private String query() {
        return binding.search.getText() == null ? "" : binding.search.getText().toString().trim();
    }

    private void search() {
        if (binding == null) {
            return;
        }
        if (inFlight != null) {
            inFlight.cancel();
        }
        String q = query();
        if (q.isEmpty()) {
            // Server trả 400 với q rỗng: không gọi, chỉ xóa kết quả.
            binding.loading.setVisibility(View.GONE);
            results.clear();
            searched = false;
            hasMore = false;
            render();
            return;
        }
        binding.loading.setVisibility(View.VISIBLE);
        Call<Page<OtherUserProfile>> call = ApiClient.getApiService(requireContext()).searchUsers(q, PAGE_SIZE, 0);
        inFlight = call;
        call.enqueue(new ApiCallback<Page<OtherUserProfile>>(this) {
            @Override
            protected void onSuccess(@Nullable Page<OtherUserProfile> page) {
                inFlight = null;
                if (binding != null) {
                    binding.loading.setVisibility(View.GONE);
                }
                if (!q.equals(query())) {
                    return; // Kết quả của từ khóa cũ.
                }
                results.clear();
                if (page != null) {
                    results.addAll(page.getItems());
                    hasMore = page.isHasMore();
                }
                searched = true;
                render();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                inFlight = null;
                if (binding != null) {
                    binding.loading.setVisibility(View.GONE);
                }
                if (!call.isCanceled()) {
                    Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void render() {
        String q = query();
        binding.resultsTitle.setVisibility(searched ? View.VISIBLE : View.GONE);
        if (!searched) {
            binding.count.setText(R.string.friends_find_prompt);
        } else if (results.isEmpty()) {
            binding.count.setText(getString(R.string.friends_find_no_result, q));
        } else {
            binding.count.setText(hasMore ? getString(R.string.friends_find_count_more, results.size())
                    : getString(R.string.friends_find_count, results.size()));
        }
        binding.list.removeAllViews();
        for (OtherUserProfile user : results) {
            binding.list.addView(createRow(user));
        }
    }

    private View createRow(OtherUserProfile user) {
        ItemSuggestionBinding row = ItemSuggestionBinding.inflate(getLayoutInflater(), binding.list, false);
        Images.load(row.avatar, user.getMainPhotoUrl());
        row.name.setText(user.getAge() == null ? user.getDisplayName()
                : getString(R.string.profile_name_age, user.getDisplayName(), user.getAge()));
        String handle = user.getUsername() == null ? null : getString(R.string.user_profile_username, user.getUsername());
        String city = user.getCityName();
        row.city.setText(handle != null && city != null ? getString(R.string.friends_meta, handle, city)
                : handle != null ? handle : city);
        row.interests.setText(interests(user));
        bindAction(row.action, user);
        row.getRoot().setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_global_userProfile, UserProfileFragment.args(user.getId())));
        return row.getRoot();
    }

    /** Sở thích chung trước, rồi các sở thích khác, tối đa 3 cái. */
    private String interests(OtherUserProfile user) {
        List<String> names = new ArrayList<>(user.getCommonInterestNames());
        if (user.getInterests() != null) {
            for (InterestModel interest : user.getInterests()) {
                if (!names.contains(interest.getName())) {
                    names.add(interest.getName());
                }
            }
        }
        return TextUtils.join(" · ", names.subList(0, Math.min(MAX_INTERESTS_SHOWN, names.size())));
    }

    /** Một nút theo friendStatus. Đã là bạn thì nút là "Nhắn tin"; xóa bạn ở hồ sơ của người đó. */
    private void bindAction(MaterialButton action, OtherUserProfile user) {
        FriendButton button = FriendButton.of(user.getFriendStatus());
        boolean primary = button == FriendButton.SEND || button == FriendButton.ACCEPT;
        action.setText(button == FriendButton.REMOVE ? R.string.user_profile_message : button.label);
        if (primary) {
            action.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.cupid_primary)));
            action.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            action.setStrokeWidth(0);
        }
        action.setOnClickListener(v -> {
            if (button == FriendButton.REMOVE) {
                ChatNavigator.openWith(this, user.getId());
                return;
            }
            FriendActions.perform(this, user.getId(), user.getDisplayName(), user.getFriendStatus(),
                    user.getFriendshipId(), (status, friendshipId) -> {
                        if (friendshipId == null && !OtherUserProfile.FRIEND_NONE.equals(status)
                                && !OtherUserProfile.FRIEND_FRIENDS.equals(status)) {
                            search(); // 409: thiếu friendshipId để hủy / chấp nhận, lấy lại từ server.
                            return;
                        }
                        user.setFriendship(status, friendshipId);
                        render();
                    });
        });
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        if (inFlight != null) {
            inFlight.cancel();
        }
        binding = null;
    }
}
