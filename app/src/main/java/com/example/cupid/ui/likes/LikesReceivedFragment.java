package com.example.cupid.ui.likes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.DiscoverResponse;
import com.example.cupid.data.model.LikeItem;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.SwipeRequest;
import com.example.cupid.data.model.SwipeResponse;
import com.example.cupid.databinding.FragmentLikesReceivedBinding;
import com.example.cupid.databinding.ItemLikeCardBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TimeFormat;
import com.example.cupid.ui.match.MatchFragment;
import com.example.cupid.ui.user.UserProfileFragment;
import com.google.android.material.snackbar.Snackbar;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Đã thích bạn (GET /likes/received): người đã Thích mình mà mình chưa vuốt. Thích lại (POST /swipes LIKE)
 * thì thành ghép đôi và mở "Hai bạn hợp gu rồi!"; Bỏ qua (PASS) thì bỏ khỏi danh sách.
 */
public class LikesReceivedFragment extends Fragment {

    private static final int PAGE_SIZE = 20;
    /** Cuộn tới gần cuối chừng này thẻ thì tải trang sau. */
    private static final int LOAD_MORE_THRESHOLD = 4;

    private FragmentLikesReceivedBinding binding;
    private final ReceivedLikes likes = new ReceivedLikes();
    /** Người đang gửi Thích lại / Bỏ qua: khóa nút để không bấm hai lần. */
    private final Set<String> busy = new HashSet<>();
    private final Adapter adapter = new Adapter();
    private boolean loading;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLikesReceivedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        GridLayoutManager grid = new GridLayoutManager(requireContext(), 2);
        binding.list.setLayoutManager(grid);
        binding.list.setAdapter(adapter);
        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView list, int dx, int dy) {
                if (dy > 0 && grid.findLastVisibleItemPosition() >= adapter.getItemCount() - LOAD_MORE_THRESHOLD) {
                    loadMore();
                }
            }
        });
        render();
        load(); // Quay lại từ hồ sơ / màn ghép đôi cũng tải lại cho đúng.
    }

    private void load() {
        loading = true;
        binding.loading.setVisibility(likes.isEmpty() ? View.VISIBLE : View.GONE);
        ApiClient.getApiService(requireContext()).getReceivedLikes(PAGE_SIZE, 0)
                .enqueue(new ApiCallback<Page<LikeItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<LikeItem> page) {
                        loading = false;
                        likes.replace(page);
                        render();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        loading = false;
                        render();
                        if (likes.isEmpty()) {
                            binding.empty.setVisibility(View.VISIBLE);
                            binding.empty.setText(error.is(ApiError.PROFILE_INCOMPLETE)
                                    ? getString(R.string.likes_profile_incomplete) : error.getMessage());
                        } else {
                            showMessage(error.getMessage());
                        }
                    }
                });
    }

    private void loadMore() {
        if (loading || !likes.hasMore()) {
            return;
        }
        loading = true;
        ApiClient.getApiService(requireContext()).getReceivedLikes(PAGE_SIZE, likes.nextOffset())
                .enqueue(new ApiCallback<Page<LikeItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<LikeItem> page) {
                        loading = false;
                        likes.append(page);
                        render();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        loading = false; // Cuộn tiếp sẽ thử lại.
                    }
                });
    }

    private void render() {
        binding.loading.setVisibility(loading && likes.isEmpty() ? View.VISIBLE : View.GONE);
        binding.empty.setVisibility(!loading && likes.isEmpty() ? View.VISIBLE : View.GONE);
        binding.empty.setText(R.string.likes_empty);
        int total = likes.getTotal();
        binding.title.setText(total > 0 ? getString(R.string.likes_title_count, total) : getString(R.string.likes_title));
        adapter.notifyDataSetChanged();
    }

    // ---------- Thích lại / Bỏ qua ----------

    private void swipe(@NonNull DiscoverResponse.UserProfile user, boolean like) {
        String userId = user.getId();
        if (!busy.add(userId)) {
            return;
        }
        adapter.notifyDataSetChanged();
        ApiClient.getApiService(requireContext())
                .swipe(new SwipeRequest(userId, like ? SwipeResponse.LIKE : SwipeResponse.PASS))
                .enqueue(new ApiCallback<SwipeResponse>(this) {
                    @Override
                    protected void onSuccess(@Nullable SwipeResponse result) {
                        busy.remove(userId);
                        likes.remove(userId);
                        render();
                        if (result != null && result.isMatched() && result.getMatch() != null) {
                            NavHostFragment.findNavController(LikesReceivedFragment.this).navigate(
                                    R.id.action_likes_to_match,
                                    MatchFragment.args(result.getMatch().getUser(), user.getDistanceKm()));
                        } else {
                            showMessage(getString(like ? R.string.discover_liked : R.string.likes_passed,
                                    user.getDisplayName()));
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        busy.remove(userId);
                        if (ReceivedLikes.dropsCard(error.getStatus(), error.getCode())) {
                            likes.remove(userId);
                            render();
                            showMessage(getString(R.string.likes_gone, user.getDisplayName()));
                        } else {
                            adapter.notifyDataSetChanged();
                            showMessage(error.is(ApiError.PROFILE_INCOMPLETE)
                                    ? getString(R.string.likes_profile_incomplete) : error.getMessage());
                        }
                    }
                });
    }

    private void showMessage(@NonNull String message) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void openProfile(@NonNull String userId) {
        NavHostFragment.findNavController(this).navigate(R.id.action_global_userProfile,
                UserProfileFragment.args(userId));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private final class Adapter extends RecyclerView.Adapter<Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemLikeCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            List<LikeItem> items = likes.getItems();
            LikeItem item = items.get(position);
            DiscoverResponse.UserProfile user = item.getUser();
            ItemLikeCardBinding card = holder.card;
            Images.load(card.photo, user.getMainPhotoUrl());
            card.photo.setContentDescription(getString(R.string.match_photo_of, user.getDisplayName()));
            card.nameAge.setText(user.getAge() == null ? user.getDisplayName()
                    : getString(R.string.profile_name_age, user.getDisplayName(), user.getAge()));
            card.meta.setText(getString(R.string.likes_meta, TimeFormat.agoInSentence(item.getLikedAt())));
            boolean enabled = !busy.contains(user.getId());
            card.like.setEnabled(enabled);
            card.pass.setEnabled(enabled);
            card.like.setOnClickListener(v -> swipe(user, true));
            card.pass.setOnClickListener(v -> swipe(user, false));
            card.getRoot().setOnClickListener(v -> openProfile(user.getId()));
        }

        @Override
        public int getItemCount() {
            return binding == null ? 0 : likes.getItems().size();
        }
    }

    private static final class Holder extends RecyclerView.ViewHolder {
        final ItemLikeCardBinding card;

        Holder(@NonNull ItemLikeCardBinding card) {
            super(card.getRoot());
            this.card = card;
        }
    }
}
