package com.example.cupid.ui.feed;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.Post;
import com.example.cupid.data.model.ReactionRequest;
import com.example.cupid.data.model.ReactionSummary;
import com.example.cupid.data.model.UserCard;
import com.example.cupid.databinding.ItemPostBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.TimeFormat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.snackbar.Snackbar;
import com.google.gson.Gson;

import java.util.List;

/** Vẽ một bài viết (item_post) và xử lý cảm xúc / xóa bài, dùng chung cho Bảng tin và Bình luận. */
public final class PostBinder {

    /** Kết quả gửi về Bảng tin khi một bài đổi ở màn khác (Bình luận, Đăng bài). */
    public static final String RESULT_POST_CHANGED = "post_changed";
    public static final String RESULT_POST_CREATED = "post_created";
    private static final String KEY_POST_ID = "post_id";
    private static final String KEY_POST_JSON = "post_json";
    private static final Gson GSON = new Gson();

    private static final int[] REACTION_LABELS = {
            R.string.reaction_like, R.string.reaction_love, R.string.reaction_haha,
            R.string.reaction_wow, R.string.reaction_sad, R.string.reaction_angry};
    private static final int MULTI_IMAGE_DP = 180;

    public interface Listener {
        /** Bài vừa đổi tại chỗ (cảm xúc). */
        void onChanged(@NonNull Post post);

        /** Bài đã bị xóa. */
        void onDeleted(@NonNull Post post);

        void onOpenComments(@NonNull Post post);

        void onOpenAuthor(@NonNull UserCard author);
    }

    private PostBinder() {
    }

    public static void bind(@NonNull Fragment fragment, @NonNull ItemPostBinding row, @NonNull Post post,
                            @Nullable String myId, @NonNull Listener listener) {
        Context context = fragment.requireContext();
        UserCard author = post.getAuthor();
        boolean mine = author != null && author.getId().equals(myId);
        Images.load(row.avatar, author == null ? null : author.getMainPhotoUrl());
        if (author != null) {
            row.name.setText(author.getAge() == null ? author.getDisplayName()
                    : context.getString(R.string.profile_name_age, author.getDisplayName(), author.getAge()));
            String city = author.getCityName();
            String when = TimeFormat.ago(post.getCreatedAt());
            row.meta.setText(city == null ? when : context.getString(R.string.feed_post_meta, city, when));
            row.author.setOnClickListener(mine ? null : v -> listener.onOpenAuthor(author));
            row.author.setClickable(!mine);
        }
        row.content.setVisibility(TextUtils.isEmpty(post.getContent()) ? View.GONE : View.VISIBLE);
        row.content.setText(post.getContent());
        bindImages(context, row, post.getImages());
        bindCounts(context, row, post);

        row.likeBtn.setOnClickListener(v -> react(fragment, row, post, PostLogic.nextReaction(post.getMyReaction(), null), listener));
        row.likeBtn.setOnLongClickListener(v -> {
            showPicker(fragment, row, post, listener);
            return true;
        });
        row.commentBtn.setOnClickListener(v -> listener.onOpenComments(post));

        // Chỉ tác giả xóa được bài (server trả 403 với người khác), nên chỉ hiện nút với bài của tôi.
        row.more.setVisibility(mine ? View.VISIBLE : View.GONE);
        row.more.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(context, row.more);
            menu.getMenu().add(Menu.NONE, 1, Menu.NONE, R.string.post_delete);
            menu.setOnMenuItemClickListener(item -> {
                confirmDelete(fragment, post, listener);
                return true;
            });
            menu.show();
        });
    }

    static void bindCounts(Context context, ItemPostBinding row, Post post) {
        String mine = post.getMyReaction();
        row.likeIcon.setImageResource(mine != null ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        int count = post.getReactionCount();
        if (count == 0) {
            row.likeCount.setText(R.string.feed_react);
        } else {
            StringBuilder emojis = new StringBuilder();
            for (String type : PostLogic.topReactions(post.getReactions(), 3)) {
                emojis.append(Reactions.emoji(type));
            }
            row.likeCount.setText(context.getString(R.string.feed_reaction_summary, emojis, count));
        }
        row.likeBtn.setContentDescription(mine != null
                ? context.getString(R.string.feed_reacted_desc, Reactions.emoji(mine))
                : context.getString(R.string.feed_react_desc));
        row.commentCount.setText(context.getString(R.string.feed_comment_count, post.getCommentCount()));
    }

    private static void bindImages(Context context, ItemPostBinding row, @Nullable List<Post.Image> images) {
        int count = images == null ? 0 : images.size();
        row.imageSingle.setVisibility(count == 1 ? View.VISIBLE : View.GONE);
        row.imageStrip.setVisibility(count > 1 ? View.VISIBLE : View.GONE);
        row.imageRow.removeAllViews();
        if (count == 1) {
            Images.load(row.imageMain, images.get(0).getUrl());
            return;
        }
        float density = context.getResources().getDisplayMetrics().density;
        int size = (int) (MULTI_IMAGE_DP * density);
        int gap = (int) (8 * density);
        for (int i = 0; i < count; i++) {
            ShapeableImageView image = new ShapeableImageView(context);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMarginEnd(i == count - 1 ? 0 : gap);
            image.setLayoutParams(params);
            image.setScaleType(ShapeableImageView.ScaleType.CENTER_CROP);
            image.setShapeAppearanceModel(ShapeAppearanceModel.builder().setAllCornerSizes(12 * density).build());
            image.setContentDescription(context.getString(R.string.post_image));
            Images.load(image, images.get(i).getUrl());
            row.imageRow.addView(image);
        }
    }

    private static void showPicker(Fragment fragment, ItemPostBinding row, Post post, Listener listener) {
        PopupMenu menu = new PopupMenu(fragment.requireContext(), row.likeBtn);
        for (int i = 0; i < Post.REACTION_TYPES.length; i++) {
            String type = Post.REACTION_TYPES[i];
            String label = Reactions.emoji(type) + "  " + fragment.getString(REACTION_LABELS[i]);
            menu.getMenu().add(Menu.NONE, i, i, type.equals(post.getMyReaction())
                    ? fragment.getString(R.string.feed_reaction_selected, label) : label);
        }
        menu.setOnMenuItemClickListener(item -> {
            String chosen = Post.REACTION_TYPES[item.getItemId()];
            react(fragment, row, post, PostLogic.nextReaction(post.getMyReaction(), chosen), listener);
            return true;
        });
        menu.show();
    }

    /** PUT hoặc DELETE /posts/{id}/reaction rồi cập nhật số tại chỗ từ response. */
    private static void react(Fragment fragment, ItemPostBinding row, Post post, @Nullable String type,
                              Listener listener) {
        row.likeBtn.setEnabled(false);
        ApiCallback<ReactionSummary> callback = new ApiCallback<ReactionSummary>(fragment) {
            @Override
            protected void onSuccess(@Nullable ReactionSummary summary) {
                row.likeBtn.setEnabled(true);
                if (summary != null) {
                    post.applyReaction(summary);
                    bindCounts(fragment.requireContext(), row, post);
                    listener.onChanged(post);
                }
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                row.likeBtn.setEnabled(true);
                if (error.is("POST_NOT_FOUND")) {
                    listener.onDeleted(post);
                }
                Snackbar.make(fragment.requireView(), error.getMessage(), Snackbar.LENGTH_LONG).show();
            }
        };
        if (type == null) {
            ApiClient.getApiService(fragment.requireContext()).removeReaction(post.getId()).enqueue(callback);
        } else {
            ApiClient.getApiService(fragment.requireContext()).react(post.getId(), new ReactionRequest(type))
                    .enqueue(callback);
        }
    }

    private static void confirmDelete(Fragment fragment, Post post, Listener listener) {
        new MaterialAlertDialogBuilder(fragment.requireContext())
                .setTitle(R.string.post_delete_title)
                .setMessage(R.string.post_delete_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.post_delete, (d, w) ->
                        ApiClient.getApiService(fragment.requireContext()).deletePost(post.getId())
                                .enqueue(new ApiCallback<Void>(fragment) {
                                    @Override
                                    protected void onSuccess(@Nullable Void nothing) {
                                        listener.onDeleted(post);
                                    }

                                    @Override
                                    protected void onError(@NonNull ApiError error) {
                                        if (error.is("POST_NOT_FOUND")) {
                                            listener.onDeleted(post);
                                        } else {
                                            Snackbar.make(fragment.requireView(), error.getMessage(),
                                                    Snackbar.LENGTH_LONG).show();
                                        }
                                    }
                                }))
                .show();
    }

    // ---------- Báo bài đổi về Bảng tin ----------

    /** Bảng tin nằm trong Home; Bình luận / Đăng bài là màn ngang hàng với Home trong NavHost. */
    public static void publish(@NonNull Fragment from, @NonNull String key, @NonNull String postId,
                               @Nullable Post post) {
        Bundle result = new Bundle();
        result.putString(KEY_POST_ID, postId);
        if (post != null) {
            result.putString(KEY_POST_JSON, GSON.toJson(post));
        }
        from.getParentFragmentManager().setFragmentResult(key, result);
    }

    @NonNull
    public static String postId(@NonNull Bundle result) {
        return result.getString(KEY_POST_ID, "");
    }

    /** null nghĩa là bài đã bị xóa. */
    @Nullable
    public static Post post(@NonNull Bundle result) {
        String json = result.getString(KEY_POST_JSON);
        return json == null ? null : GSON.fromJson(json, Post.class);
    }

    /** FragmentManager nơi Bình luận / Đăng bài gửi kết quả, nhìn từ một tab trong Home. */
    @NonNull
    public static FragmentManager resultManager(@NonNull Fragment tab) {
        return tab.requireParentFragment().getParentFragmentManager();
    }
}
