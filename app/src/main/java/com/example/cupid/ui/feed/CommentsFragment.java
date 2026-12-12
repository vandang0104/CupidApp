package com.example.cupid.ui.feed;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.Comment;
import com.example.cupid.data.model.CommentRequest;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.Post;
import com.example.cupid.data.model.UserCard;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentCommentsBinding;
import com.example.cupid.databinding.ItemCommentBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.OffsetPaging;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TimeFormat;
import com.example.cupid.ui.user.UserProfileFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** 7.2 Bình luận — GET /posts/{id} và bình luận (cũ nhất trước), gửi / xóa bình luận, thả cảm xúc. */
public class CommentsFragment extends Fragment implements PostBinder.Listener {

    static final String ARG_POST_ID = "post_id";
    private static final int PAGE_SIZE = 20;

    private FragmentCommentsBinding binding;
    @Nullable
    private Post post;
    private final List<Comment> comments = new ArrayList<>();
    private boolean hasMore;
    private boolean loadingComments;
    private boolean sending;

    public static Bundle args(@NonNull String postId) {
        Bundle args = new Bundle();
        args.putString(ARG_POST_ID, postId);
        return args;
    }

    private String postId() {
        return requireArguments().getString(ARG_POST_ID, "");
    }

    @Nullable
    private String myId() {
        UserProfileResponse me = ProfileRepository.cached();
        return me == null ? null : me.getId();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCommentsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.sendBtn.setOnClickListener(v -> send());
        binding.commentInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                send();
                return true;
            }
            return false;
        });
        binding.commentsNote.setOnClickListener(v -> {
            if (hasMore && !loadingComments) {
                loadComments(true);
            }
        });
        UserProfileResponse me = ProfileRepository.cached();
        Images.load(binding.myAvatar, me == null ? null : me.getMainPhotoUrl());
        if (post != null) {
            renderPost();
            renderComments();
        } else {
            loadPost();
            loadComments(false);
        }
    }

    private void loadPost() {
        ApiClient.getApiService(requireContext()).getPost(postId()).enqueue(new ApiCallback<Post>(this) {
            @Override
            protected void onSuccess(@Nullable Post loaded) {
                post = loaded;
                renderPost();
                renderComments();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                if (error.is("POST_NOT_FOUND")) {
                    gone(error);
                } else {
                    Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG)
                            .setAction(R.string.action_retry, v -> loadPost())
                            .show();
                }
            }
        });
    }

    /** {@code more} = tải thêm trang sau; không thì tải từ đầu. */
    private void loadComments(boolean more) {
        loadingComments = true;
        // Bình luận phía trên bị xóa làm danh sách dồn lên: lấy chồng lên vài cái cuối và bỏ cái đã có.
        int offset = more ? OffsetPaging.offset(comments.size()) : 0;
        int limit = more ? OffsetPaging.limit(PAGE_SIZE) : PAGE_SIZE;
        ApiClient.getApiService(requireContext()).getComments(postId(), limit, offset)
                .enqueue(new ApiCallback<Page<Comment>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<Comment> page) {
                        loadingComments = false;
                        if (!more) {
                            comments.clear();
                        }
                        if (page != null) {
                            OffsetPaging.appendNew(comments, page.getItems(), Comment::getId);
                            hasMore = page.isHasMore();
                        }
                        renderComments();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        loadingComments = false;
                        if (!error.is("POST_NOT_FOUND")) {
                            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                        }
                    }
                });
    }

    /** Bài đã bị xóa hoặc bị chặn: báo, gỡ khỏi Bảng tin và quay lại. */
    private void gone(ApiError error) {
        PostBinder.publish(this, PostBinder.RESULT_POST_CHANGED, postId(), null);
        Snackbar.make(requireActivity().findViewById(android.R.id.content), error.getMessage(),
                Snackbar.LENGTH_LONG).show();
        NavHostFragment.findNavController(this).popBackStack();
    }

    private void renderPost() {
        if (post == null) {
            return;
        }
        binding.post.getRoot().setVisibility(View.VISIBLE);
        PostBinder.bind(this, binding.post, post, myId(), this);
        binding.post.commentBtn.setOnClickListener(v -> {
            binding.commentInput.requestFocus();
            binding.scroll.post(() -> binding.scroll.fullScroll(View.FOCUS_DOWN));
        });
    }

    private void renderComments() {
        int total = post == null ? comments.size() : post.getCommentCount();
        binding.commentsHeader.setText(getString(R.string.comments_all_header, total));
        binding.commentsList.removeAllViews();
        String me = myId();
        boolean postIsMine = post != null && post.getAuthor() != null && post.getAuthor().getId().equals(me);
        for (Comment comment : comments) {
            ItemCommentBinding row = ItemCommentBinding.inflate(getLayoutInflater(), binding.commentsList, false);
            UserCard author = comment.getAuthor();
            Images.load(row.avatar, author == null ? null : author.getMainPhotoUrl());
            row.name.setText(author == null ? "" : author.getDisplayName());
            row.text.setText(comment.getContent());
            row.meta.setText(TimeFormat.ago(comment.getCreatedAt()));
            boolean mine = author != null && author.getId().equals(me);
            if (author != null && !mine) {
                row.avatar.setOnClickListener(v -> onOpenAuthor(author));
                row.name.setOnClickListener(v -> onOpenAuthor(author));
            }
            // Người viết bình luận hoặc chủ bài được xóa (server trả 403 với người khác).
            if (mine || postIsMine) {
                row.getRoot().setOnLongClickListener(v -> {
                    confirmDelete(comment);
                    return true;
                });
            }
            binding.commentsList.addView(row.getRoot());
        }
        if (hasMore) {
            binding.commentsNote.setText(R.string.comments_load_more);
            binding.commentsNote.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_rose));
        } else {
            binding.commentsNote.setText(comments.isEmpty() ? R.string.comments_empty : R.string.comments_delete_hint);
            binding.commentsNote.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_hint));
        }
    }

    private void send() {
        String text = binding.commentInput.getText() == null ? "" : binding.commentInput.getText().toString().trim();
        if (text.isEmpty() || sending) {
            return;
        }
        sending = true;
        binding.sendBtn.setEnabled(false);
        ApiClient.getApiService(requireContext()).addComment(postId(), new CommentRequest(text))
                .enqueue(new ApiCallback<Comment>(this) {
                    @Override
                    protected void onSuccess(@Nullable Comment comment) {
                        sending = false;
                        binding.sendBtn.setEnabled(true);
                        binding.commentInput.setText("");
                        if (comment != null && !hasMore) {
                            // Cũ nhất trước: bình luận mới nằm cuối. Còn trang chưa tải thì nó sẽ hiện khi tải tới.
                            comments.add(comment);
                        }
                        changeCount(+1);
                        binding.scroll.post(() -> {
                            if (binding != null) {
                                binding.scroll.fullScroll(View.FOCUS_DOWN);
                            }
                        });
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        sending = false;
                        binding.sendBtn.setEnabled(true);
                        if (error.is("POST_NOT_FOUND")) {
                            gone(error);
                        } else {
                            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void confirmDelete(Comment comment) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.comments_delete_title)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.comments_delete, (d, w) ->
                        ApiClient.getApiService(requireContext()).deleteComment(comment.getId())
                                .enqueue(new ApiCallback<Void>(this) {
                                    @Override
                                    protected void onSuccess(@Nullable Void nothing) {
                                        comments.remove(comment);
                                        changeCount(-1);
                                    }

                                    @Override
                                    protected void onError(@NonNull ApiError error) {
                                        if (error.is("COMMENT_NOT_FOUND")) {
                                            comments.remove(comment);
                                            changeCount(-1);
                                        } else {
                                            Snackbar.make(binding.getRoot(), error.getMessage(),
                                                    Snackbar.LENGTH_LONG).show();
                                        }
                                    }
                                }))
                .show();
    }

    /** Cập nhật số bình luận tại chỗ (không tải lại) và báo Bảng tin. */
    private void changeCount(int delta) {
        if (post != null) {
            post.setCommentCount(Math.max(0, post.getCommentCount() + delta));
            PostBinder.bindCounts(requireContext(), binding.post, post);
            PostBinder.publish(this, PostBinder.RESULT_POST_CHANGED, post.getId(), post);
        }
        renderComments();
    }

    // ---------- PostBinder.Listener ----------

    @Override
    public void onChanged(@NonNull Post changed) {
        PostBinder.publish(this, PostBinder.RESULT_POST_CHANGED, changed.getId(), changed);
    }

    @Override
    public void onDeleted(@NonNull Post deleted) {
        PostBinder.publish(this, PostBinder.RESULT_POST_CHANGED, deleted.getId(), null);
        NavHostFragment.findNavController(this).popBackStack();
    }

    @Override
    public void onOpenComments(@NonNull Post target) {
        // Đang ở màn bình luận: nút bình luận đưa con trỏ vào ô nhập (gán lại trong renderPost).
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
