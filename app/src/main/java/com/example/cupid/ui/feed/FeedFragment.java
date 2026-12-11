package com.example.cupid.ui.feed;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.FriendItem;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.Post;
import com.example.cupid.data.model.UserCard;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentFeedBinding;
import com.example.cupid.databinding.ItemPostBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.user.UserProfileFragment;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 7. Bảng tin — GET /feed theo con trỏ: bài của tôi, bạn bè và người đang ghép đôi. */
public class FeedFragment extends Fragment implements PostBinder.Listener {

    private static final String STATE_FOR_YOU_SELECTED = "for_you_selected";
    private static final int PAGE_SIZE = 10;
    /** Còn cách cuối danh sách chừng này thì tải trang sau. */
    private static final int LOAD_MORE_THRESHOLD_DP = 600;
    private static final long POLL_INTERVAL_MS = 4000;

    private FragmentFeedBinding binding;
    private boolean isForYouSelected = true;
    // Giữ qua lúc view bị dựng lại (mở Bình luận rồi quay về) để không mất chỗ đang đọc.
    private final List<Post> posts = new ArrayList<>();
    private final Set<String> friendIds = new HashSet<>();
    @Nullable
    private String nextCursor;
    private boolean hasMore;
    private boolean loading;
    private boolean loaded;
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (binding != null && !loading && isResumed()) {
                loadSilent();
            }
            pollHandler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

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
        }
        binding.tabForYou.setOnClickListener(v -> selectTab(true));
        binding.tabFriends.setOnClickListener(v -> selectTab(false));
        binding.promptCard.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_home_to_createPost));
        binding.notifications.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_global_notifications));
        binding.feedNote.setOnClickListener(v -> {
            if (!loading && loaded && posts.isEmpty()) {
                loadFirst();
            }
        });
        binding.feedScroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (v, x, y, oldX, oldY) -> maybeLoadMore());

        PostBinder.resultManager(this).setFragmentResultListener(PostBinder.RESULT_POST_CHANGED,
                getViewLifecycleOwner(), (key, result) -> {
                    PostLogic.replace(posts, PostBinder.postId(result), PostBinder.post(result));
                    render();
                });
        PostBinder.resultManager(this).setFragmentResultListener(PostBinder.RESULT_POST_CREATED,
                getViewLifecycleOwner(), (key, result) -> {
                    Post created = PostBinder.post(result);
                    if (created != null && PostLogic.indexOf(posts, created.getId()) < 0) {
                        posts.add(0, created);
                        render();
                        binding.feedScroll.post(() -> {
                            if (binding != null) {
                                binding.feedScroll.smoothScrollTo(0, 0);
                            }
                        });
                    }
                });
        updateTabsUI();
        render();
        if (!loaded) {
            loadFirst();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_FOR_YOU_SELECTED, isForYouSelected);
    }

    @Override
    public void onResume() {
        super.onResume();
        renderPrompt();
        loadFirst();
        pollHandler.postDelayed(pollRunnable, POLL_INTERVAL_MS);
    }

    @Override
    public void onPause() {
        super.onPause();
        pollHandler.removeCallbacks(pollRunnable);
    }

    private void loadSilent() {
        ApiClient.getApiService(requireContext()).getFeed(PAGE_SIZE, null)
                .enqueue(new ApiCallback<Page<Post>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<Post> page) {
                        if (page != null && binding != null) {
                            posts.clear();
                            PostLogic.appendPage(posts, page.getItems());
                            nextCursor = page.getNextCursor();
                            hasMore = page.isHasMore() && nextCursor != null;
                            render();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        // Bỏ qua lỗi ngầm
                    }
                });
    }

    /** Các tab chỉ ẩn/hiện chứ không chạy lại onResume: mở lại tab thì làm mới từ đầu. */
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && binding != null) {
            renderPrompt();
            loadFirst();
        }
    }

    private void renderPrompt() {
        UserProfileResponse me = ProfileRepository.cached();
        binding.promptText.setText(me == null ? getString(R.string.post_input_hint)
                : getString(R.string.feed_prompt_hint, me.getDisplayName()));
        Images.load(binding.promptAvatar, me == null ? null : me.getMainPhotoUrl());
    }

    private void selectTab(boolean forYou) {
        if (isForYouSelected != forYou) {
            isForYouSelected = forYou;
            updateTabsUI();
            render();
        }
    }

    private void updateTabsUI() {
        styleTab(binding.tabForYou, isForYouSelected);
        styleTab(binding.tabFriends, !isForYouSelected);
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

    // ---------- Tải ----------

    private void loadFirst() {
        loadFriends();
        load(null);
    }

    /** Tab "Bạn bè" lọc theo danh sách bạn (feed không cho biết tác giả là bạn hay người ghép đôi). */
    private void loadFriends() {
        ApiClient.getApiService(requireContext()).getFriends(50, 0) // Tối đa 50 mỗi trang.
                .enqueue(new ApiCallback<Page<FriendItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<FriendItem> page) {
                        friendIds.clear();
                        if (page != null) {
                            for (FriendItem friend : page.getItems()) {
                                friendIds.add(friend.getUser().getId());
                            }
                        }
                        if (!isForYouSelected) {
                            render();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        // Lỗi mạng đã báo ở feed.
                    }
                });
    }

    private void load(@Nullable String before) {
        loading = true;
        renderNote();
        ApiClient.getApiService(requireContext()).getFeed(PAGE_SIZE, before)
                .enqueue(new ApiCallback<Page<Post>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<Post> page) {
                        loading = false;
                        loaded = true;
                        if (before == null) {
                            posts.clear();
                        }
                        if (page != null) {
                            PostLogic.appendPage(posts, page.getItems());
                            nextCursor = page.getNextCursor();
                            hasMore = page.isHasMore() && nextCursor != null;
                        }
                        render();
                        // Trang ngắn hơn màn hình thì không cuộn được: tải tiếp luôn.
                        binding.feedScroll.post(FeedFragment.this::maybeLoadMore);
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        loading = false;
                        loaded = true;
                        if (error.is("INVALID_CURSOR")) {
                            load(null);
                            return;
                        }
                        renderNote();
                        if (!isHidden()) {
                            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG)
                                    .setAction(R.string.action_retry, v -> load(before))
                                    .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                                    .show();
                        }
                    }
                });
    }

    private void maybeLoadMore() {
        if (binding == null || loading || !hasMore) {
            return;
        }
        View content = binding.feedScroll.getChildAt(0);
        int threshold = (int) (LOAD_MORE_THRESHOLD_DP * getResources().getDisplayMetrics().density);
        int remaining = content.getBottom() - (binding.feedScroll.getHeight() + binding.feedScroll.getScrollY());
        if (remaining < threshold) {
            load(nextCursor);
        }
    }

    // ---------- Vẽ ----------

    private void render() {
        if (binding == null) {
            return;
        }
        UserProfileResponse me = ProfileRepository.cached();
        String myId = me == null ? null : me.getId();
        List<Post> shown = isForYouSelected ? posts : PostLogic.byAuthors(posts, friendIds);
        binding.postList.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (Post post : shown) {
            ItemPostBinding row = ItemPostBinding.inflate(inflater, binding.postList, false);
            PostBinder.bind(this, row, post, myId, this);
            binding.postList.addView(row.getRoot());
        }
        renderNote();
    }

    private void renderNote() {
        boolean empty = binding.postList.getChildCount() == 0;
        if (loading) {
            binding.feedNote.setText(R.string.feed_loading);
        } else if (!loaded) {
            binding.feedNote.setText("");
        } else if (empty) {
            binding.feedNote.setText(isForYouSelected ? R.string.feed_empty : R.string.feed_empty_friends);
        } else {
            binding.feedNote.setText(hasMore ? R.string.feed_loading : R.string.feed_end);
        }
    }

    // ---------- PostBinder.Listener ----------

    @Override
    public void onChanged(@NonNull Post post) {
        // Đã cập nhật số trên thẻ; danh sách giữ cùng đối tượng nên không cần vẽ lại.
    }

    @Override
    public void onDeleted(@NonNull Post post) {
        PostLogic.replace(posts, post.getId(), null);
        render();
    }

    @Override
    public void onOpenComments(@NonNull Post post) {
        NavHostFragment.findNavController(this).navigate(R.id.action_home_to_comments,
                CommentsFragment.args(post.getId()));
    }

    @Override
    public void onOpenAuthor(@NonNull UserCard author) {
        NavHostFragment.findNavController(this).navigate(R.id.action_global_userProfile,
                UserProfileFragment.args(author.getId()));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
