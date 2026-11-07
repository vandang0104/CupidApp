package com.example.cupid.ui.feed;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentFeedBinding;
import com.example.cupid.ui.common.SystemBars;

/** 7. Bảng tin — Màn hình bảng tin chia sẻ bài viết. */
public class FeedFragment extends Fragment {

    private static final String STATE_FOR_YOU_SELECTED = "for_you_selected";
    private static final String STATE_POST1_LIKED = "post1_liked";
    private static final String STATE_POST1_LIKES = "post1_likes";

    private FragmentFeedBinding binding;
    private boolean isForYouSelected = true;
    private boolean isPost1Liked = false;
    private int post1Likes = 24;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFeedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);

        if (savedInstanceState != null) {
            isForYouSelected = savedInstanceState.getBoolean(STATE_FOR_YOU_SELECTED, true);
            isPost1Liked = savedInstanceState.getBoolean(STATE_POST1_LIKED, false);
            post1Likes = savedInstanceState.getInt(STATE_POST1_LIKES, 24);
        }

        setupTabs();
        setupActions();
        updateLikeUI();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_FOR_YOU_SELECTED, isForYouSelected);
        outState.putBoolean(STATE_POST1_LIKED, isPost1Liked);
        outState.putInt(STATE_POST1_LIKES, post1Likes);
    }

    @Override
    public void onResume() {
        super.onResume();
        renderPrompt();
    }

    /** Các tab chỉ ẩn/hiện chứ không chạy lại onResume, nên cập nhật cả khi tab được mở. */
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && binding != null) {
            renderPrompt();
        }
    }

    private void renderPrompt() {
        UserProfileResponse me = ProfileRepository.cached();
        binding.promptText.setText(me == null ? getString(R.string.post_input_hint)
                : getString(R.string.feed_prompt_hint, me.getDisplayName()));
    }

    private void setupTabs() {
        updateTabsUI();

        binding.tabForYou.setOnClickListener(v -> {
            if (!isForYouSelected) {
                isForYouSelected = true;
                updateTabsUI();
            }
        });

        binding.tabFriends.setOnClickListener(v -> {
            if (isForYouSelected) {
                isForYouSelected = false;
                updateTabsUI();
            }
        });
    }

    private void updateTabsUI() {
        if (isForYouSelected) {
            binding.tabForYou.setBackgroundResource(R.drawable.bg_segment_selected);
            binding.tabForYou.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_rose));
            binding.tabFriends.setBackground(null);
            binding.tabFriends.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_muted));
        } else {
            binding.tabFriends.setBackgroundResource(R.drawable.bg_segment_selected);
            binding.tabFriends.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_rose));
            binding.tabForYou.setBackground(null);
            binding.tabForYou.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_muted));
        }
    }

    private void setupActions() {
        // Open Create Post screen when clicking prompt card
        binding.promptCard.setOnClickListener(v -> navigateToCreatePost());

        // Like button toggle for post 1
        binding.post1LikeBtn.setOnClickListener(v -> {
            isPost1Liked = !isPost1Liked;
            if (isPost1Liked) {
                post1Likes++;
            } else {
                post1Likes--;
            }
            updateLikeUI();
        });

        // Open Comments screen when clicking comment button
        binding.post1CommentBtn.setOnClickListener(v -> navigateToComments());

        binding.notifications.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_global_notifications));
    }

    private void updateLikeUI() {
        if (binding == null) return;
        binding.post1LikeIcon.setImageResource(isPost1Liked ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        binding.post1LikeCount.setText(getString(R.string.feed_like_count, post1Likes));
    }

    private void navigateToCreatePost() {
        try {
            NavHostFragment.findNavController(this).navigate(R.id.action_home_to_createPost);
        } catch (Exception ignored) {
            try {
                NavHostFragment.findNavController(requireParentFragment()).navigate(R.id.action_home_to_createPost);
            } catch (Exception e) {
                // Fallback safe
            }
        }
    }

    private void navigateToComments() {
        try {
            NavHostFragment.findNavController(this).navigate(R.id.action_home_to_comments);
        } catch (Exception ignored) {
            try {
                NavHostFragment.findNavController(requireParentFragment()).navigate(R.id.action_home_to_comments);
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