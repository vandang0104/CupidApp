package com.example.cupid.ui.chat;

import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.databinding.FragmentChatBinding;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

/** 8.1 Trò chuyện chi tiết — Màn hình nhắn tin với Thảo Linh. */
public class ChatFragment extends Fragment {

    static final String ARG_CONVERSATION_ID = "conversation_id";
    static final String ARG_USER_ID = "user_id";
    static final String ARG_NAME = "name";
    static final String ARG_PHOTO_URL = "photo_url";
    static final String ARG_CAN_CHAT = "can_chat";
    static final String ARG_ONLINE = "online";

    private FragmentChatBinding binding;

    public static Bundle args(@NonNull ConversationItem conversation) {
        Bundle args = new Bundle();
        args.putString(ARG_CONVERSATION_ID, conversation.getId());
        args.putString(ARG_USER_ID, conversation.getUser().getId());
        args.putString(ARG_NAME, conversation.getUser().getDisplayName());
        args.putString(ARG_PHOTO_URL, conversation.getUser().getMainPhotoUrl());
        args.putBoolean(ARG_CAN_CHAT, conversation.isCanChat());
        args.putBoolean(ARG_ONLINE, conversation.isOnline());
        return args;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);

        // Nút quay lại -> Trở về danh sách ghép đôi
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        // Nút gọi Video -> Chuyển sang màn hình Cuộc gọi Video
        binding.videoCallBtn.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_chat_to_videoCall)
        );

        // Nút gửi tin nhắn
        binding.sendMsgBtn.setOnClickListener(v -> sendMessage());

        binding.chatInput.setOnEditorActionListener((v1, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });

        binding.attachPhotoBtn.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        );

        binding.emojiBtn.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        );
    }

    private void sendMessage() {
        if (binding == null) return;
        String text = binding.chatInput.getText() != null ? binding.chatInput.getText().toString().trim() : "";
        if (text.isEmpty()) {
            return;
        }

        // Tạo bong bóng tin nhắn đã gửi (màu hồng)
        LinearLayout msgLayout = new LinearLayout(requireContext());
        msgLayout.setOrientation(LinearLayout.VERTICAL);
        msgLayout.setGravity(Gravity.END);

        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        layoutParams.setMargins(0, (int) (12 * getResources().getDisplayMetrics().density), 0, 0);
        msgLayout.setLayoutParams(layoutParams);

        TextView tvMsg = new TextView(requireContext());
        tvMsg.setText(text);
        tvMsg.setTextSize(14);
        tvMsg.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
        tvMsg.setBackgroundResource(R.drawable.bg_chat_bubble_sent);
        int paddingH = (int) (16 * getResources().getDisplayMetrics().density);
        int paddingV = (int) (12 * getResources().getDisplayMetrics().density);
        tvMsg.setPadding(paddingH, paddingV, paddingH, paddingV);

        LinearLayout.LayoutParams msgParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        msgParams.setMarginStart((int) (60 * getResources().getDisplayMetrics().density));
        tvMsg.setLayoutParams(msgParams);
        msgLayout.addView(tvMsg);

        TextView tvTime = new TextView(requireContext());
        tvTime.setText("Vừa xong · Đã xem");
        tvTime.setTextSize(11);
        tvTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_hint));
        LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        timeParams.setMargins(0, (int) (4 * getResources().getDisplayMetrics().density), 0, 0);
        tvTime.setLayoutParams(timeParams);
        msgLayout.addView(tvTime);

        binding.messagesContainer.addView(msgLayout);
        binding.chatInput.setText("");

        binding.chatScroll.post(() -> {
            if (binding != null) {
                binding.chatScroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}