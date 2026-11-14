package com.example.cupid.ui.feed;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentCommentsBinding;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.imageview.ShapeableImageView;

/** 7.2 Bình luận — Màn hình chi tiết bài viết và danh sách bình luận. */
public class CommentsFragment extends Fragment {

    static final String ARG_POST_ID = "post_id";

    private FragmentCommentsBinding binding;
    private int commentCount = 3;

    public static Bundle args(@NonNull String postId) {
        Bundle args = new Bundle();
        args.putString(ARG_POST_ID, postId);
        return args;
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

        binding.sendBtn.setOnClickListener(v -> postComment());

        binding.commentInput.setOnEditorActionListener((v1, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                postComment();
                return true;
            }
            return false;
        });
    }

    private void postComment() {
        if (binding == null) return;
        String text = binding.commentInput.getText() != null ? binding.commentInput.getText().toString().trim() : "";
        if (text.isEmpty()) {
            return;
        }

        commentCount++;
        binding.commentsHeader.setText(getString(R.string.comments_all_header, commentCount));

        // Dynamically add new comment row
        View commentRow = createCommentView("Minh Anh", text, "Vừa xong", R.drawable.img_my_profile);
        binding.commentsList.addView(commentRow);

        binding.commentInput.setText("");

        // Scroll to the new comment
        binding.getRoot().post(() -> {
            if (binding != null) {
                binding.getRoot().findViewById(R.id.comments_list).requestLayout();
            }
        });

        Toast.makeText(requireContext(), "Đã đăng bình luận", Toast.LENGTH_SHORT).show();
    }

    private View createCommentView(String authorName, String commentText, String timeAgo, int avatarResId) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundResource(R.drawable.bg_card);

        int paddingDp = (int) (14 * getResources().getDisplayMetrics().density);
        row.setPadding(paddingDp, paddingDp, paddingDp, paddingDp);

        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        int marginTopDp = (int) (10 * getResources().getDisplayMetrics().density);
        rowParams.setMargins(0, marginTopDp, 0, 0);
        row.setLayoutParams(rowParams);

        // Avatar
        ShapeableImageView avatar = new ShapeableImageView(requireContext());
        int avatarSizeDp = (int) (36 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(avatarSizeDp, avatarSizeDp);
        avatar.setLayoutParams(avatarParams);
        avatar.setScaleType(ShapeableImageView.ScaleType.CENTER_CROP);
        avatar.setImageResource(avatarResId);
        avatar.setShapeAppearanceModel(
                avatar.getShapeAppearanceModel().toBuilder()
                        .setAllCornerSizes(avatarSizeDp / 2f)
                        .build()
        );
        row.addView(avatar);

        // Content Column
        LinearLayout contentCol = new LinearLayout(requireContext());
        contentCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1.0f
        );
        int marginStartDp = (int) (12 * getResources().getDisplayMetrics().density);
        colParams.setMarginStart(marginStartDp);
        contentCol.setLayoutParams(colParams);

        // Author Name
        TextView tvName = new TextView(requireContext());
        tvName.setText(authorName);
        tvName.setTextSize(15);
        tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_dark));
        tvName.setTypeface(null, Typeface.BOLD);
        contentCol.addView(tvName);

        // Comment Text
        TextView tvText = new TextView(requireContext());
        tvText.setText(commentText);
        tvText.setTextSize(14);
        tvText.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_dark));
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        textParams.setMargins(0, (int) (2 * getResources().getDisplayMetrics().density), 0, 0);
        tvText.setLayoutParams(textParams);
        contentCol.addView(tvText);

        // Time & Reply
        TextView tvSub = new TextView(requireContext());
        tvSub.setText(timeAgo + " · Trả lời");
        tvSub.setTextSize(12);
        tvSub.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_muted));
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        subParams.setMargins(0, (int) (4 * getResources().getDisplayMetrics().density), 0, 0);
        tvSub.setLayoutParams(subParams);
        contentCol.addView(tvSub);

        row.addView(contentCol);
        return row;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}