package com.example.cupid.ui.chat;

import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.call.CallActivity;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.CallInfo;
import com.example.cupid.data.model.ChatImage;
import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.Message;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.ReadResult;
import com.example.cupid.data.model.SendMessageRequest;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.realtime.ChatLogic;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.data.realtime.RealtimeEvents;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentChatBinding;
import com.example.cupid.databinding.ItemMessageBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.PhotoUploader;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TimeFormat;
import com.example.cupid.ui.user.UserProfileFragment;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import okhttp3.MultipartBody;

/** 8.1 Trò chuyện — gửi qua REST, nhận tin mới / đã xem / đang gõ / online qua socket. */
public class ChatFragment extends Fragment implements RealtimeClient.Listener {

    static final String ARG_CONVERSATION_ID = "conversation_id";
    static final String ARG_USER_ID = "user_id";
    static final String ARG_NAME = "name";
    static final String ARG_PHOTO_URL = "photo_url";
    static final String ARG_CAN_CHAT = "can_chat";
    static final String ARG_ONLINE = "online";
    static final String ARG_LAST_ACTIVE = "last_active";

    private static final int PAGE_SIZE = 30;
    private static final long TYPING_STOP_DELAY_MS = 2000;
    private static final long TYPING_HIDE_DELAY_MS = 3000;

    /** Hội thoại đang mở: push NEW_MESSAGE của hội thoại này không cần hiện (socket đã cập nhật). */
    @Nullable
    private static volatile String openConversationId;

    private FragmentChatBinding binding;
    private final List<Message> messages = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    @Nullable
    private String nextCursor;
    private boolean hasMore;
    private boolean loadingOlder;
    private boolean typingSent;
    private boolean canChat = true;
    private boolean online;
    @Nullable
    private String lastActiveAt;

    private final Runnable stopTyping = () -> {
        if (typingSent) {
            typingSent = false;
            RealtimeClient.typing(conversationId(), false);
        }
    };
    private final Runnable hideTyping = () -> {
        if (binding != null) {
            binding.typingIndicator.setVisibility(View.GONE);
        }
    };

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    public static Bundle args(@NonNull ConversationItem conversation) {
        Bundle args = new Bundle();
        args.putString(ARG_CONVERSATION_ID, conversation.getId());
        args.putString(ARG_USER_ID, conversation.getUser().getId());
        args.putString(ARG_NAME, conversation.getUser().getDisplayName());
        args.putString(ARG_PHOTO_URL, conversation.getUser().getMainPhotoUrl());
        args.putBoolean(ARG_CAN_CHAT, conversation.isCanChat());
        args.putBoolean(ARG_ONLINE, conversation.isOnline());
        args.putString(ARG_LAST_ACTIVE, conversation.getLastActiveAt());
        return args;
    }

    /** Mở từ push chỉ có conversationId: tên và trạng thái được lấy lại khi tải tin. */
    public static Bundle args(@NonNull String conversationId) {
        Bundle args = new Bundle();
        args.putString(ARG_CONVERSATION_ID, conversationId);
        return args;
    }

    @Nullable
    public static String openConversationId() {
        return openConversationId;
    }

    private String conversationId() {
        return requireArguments().getString(ARG_CONVERSATION_ID, "");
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
        binding = FragmentChatBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        Bundle args = requireArguments();
        canChat = args.getBoolean(ARG_CAN_CHAT, true);
        online = args.getBoolean(ARG_ONLINE, false);
        lastActiveAt = args.getString(ARG_LAST_ACTIVE);
        bindHeader(args.getString(ARG_NAME, ""), args.getString(ARG_PHOTO_URL));

        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.headerInfo.setOnClickListener(v -> openProfile());
        binding.voiceCall.setOnClickListener(v -> startCall(CallInfo.TYPE_AUDIO));
        binding.videoCall.setOnClickListener(v -> startCall(CallInfo.TYPE_VIDEO));
        binding.sendMsgBtn.setOnClickListener(v -> sendText());
        binding.chatInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendText();
                return true;
            }
            return false;
        });
        binding.chatInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                onTyping(s.length() > 0);
            }
        });
        binding.attachPhotoBtn.setOnClickListener(v -> pickPhoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        binding.chatScroll.setOnScrollChangeListener((androidx.core.widget.NestedScrollView.OnScrollChangeListener)
                (v, x, y, oldX, oldY) -> {
                    if (y == 0 && hasMore && !loadingOlder) {
                        loadOlder();
                    }
                });
        renderInputState();
        renderStatus();
        // Mở từ push chỉ có id; quay về từ hồ sơ thì quyền chat có thể đã đổi (hủy ghép đôi, chặn).
        loadConversationInfo();
        RealtimeClient.addListener(this);
        RealtimeClient.connect(requireContext());
        if (ProfileRepository.cached() == null) {
            // Cần id của tôi để xếp tin trái / phải.
            ProfileRepository.load(requireContext(), new ApiCallback<UserProfileResponse>(this) {
                @Override
                protected void onSuccess(@Nullable UserProfileResponse me) {
                    loadLatest();
                }

                @Override
                protected void onError(@NonNull ApiError error) {
                    showError(error);
                }
            });
        } else {
            loadLatest();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        openConversationId = conversationId();
    }

    @Override
    public void onPause() {
        super.onPause();
        openConversationId = null;
        handler.removeCallbacks(stopTyping);
        stopTyping.run();
    }

    private void bindHeader(String name, @Nullable String photoUrl) {
        binding.chatName.setText(name);
        binding.chatInput.setHint(name.isEmpty() ? getString(R.string.chat_input_hint_generic)
                : getString(R.string.chat_input_hint, name));
        Images.load(binding.typingAvatar, photoUrl);
        binding.typingText.setText(name.isEmpty() ? getString(R.string.chat_typing_generic)
                : getString(R.string.chat_typing_indicator, name));
    }

    private void renderStatus() {
        if (online) {
            binding.chatStatus.setText(R.string.chat_status_online);
        } else if (lastActiveAt != null) {
            binding.chatStatus.setText(getString(R.string.chat_status_last_active, TimeFormat.agoInSentence(lastActiveAt)));
        } else {
            binding.chatStatus.setText("");
        }
        binding.chatStatus.setVisibility(binding.chatStatus.getText().length() == 0 ? View.GONE : View.VISIBLE);
    }

    private void renderInputState() {
        binding.chatInput.setEnabled(canChat);
        binding.sendMsgBtn.setEnabled(canChat);
        binding.attachPhotoBtn.setEnabled(canChat);
        binding.sendMsgBtn.setAlpha(canChat ? 1f : 0.4f);
        binding.attachPhotoBtn.setAlpha(canChat ? 1f : 0.4f);
        binding.chatLocked.setVisibility(canChat ? View.GONE : View.VISIBLE);
        // Luật được gọi giống luật chat; server vẫn kiểm tra lại (CHAT_NOT_ALLOWED).
        boolean canCall = canChat && requireArguments().getString(ARG_USER_ID) != null;
        binding.voiceCall.setVisibility(canCall ? View.VISIBLE : View.GONE);
        binding.videoCall.setVisibility(canCall ? View.VISIBLE : View.GONE);
    }

    private void startCall(@NonNull String type) {
        Bundle args = requireArguments();
        String userId = args.getString(ARG_USER_ID);
        if (userId != null) {
            CallActivity.startCall(requireContext(), userId, args.getString(ARG_NAME),
                    args.getString(ARG_PHOTO_URL), type);
        }
    }

    private void lockInput() {
        canChat = false;
        renderInputState();
    }

    private void openProfile() {
        String userId = requireArguments().getString(ARG_USER_ID);
        if (userId != null) {
            NavHostFragment.findNavController(this).navigate(R.id.action_global_userProfile,
                    UserProfileFragment.args(userId));
        }
    }

    // ---------- Tải tin ----------

    /**
     * Lấy lại tên, ảnh, online và quyền chat từ danh sách chat. Hội thoại không còn trong danh sách đầy đủ
     * (đã chặn nhau) thì khóa ô nhập.
     */
    private void loadConversationInfo() {
        ApiClient.getApiService(requireContext()).getConversations(50, 0)
                .enqueue(new ApiCallback<Page<ConversationItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<ConversationItem> page) {
                        if (page == null) {
                            return;
                        }
                        for (ConversationItem item : page.getItems()) {
                            if (item.getId().equals(conversationId())) {
                                requireArguments().putAll(args(item));
                                canChat = item.isCanChat();
                                online = item.isOnline();
                                lastActiveAt = item.getLastActiveAt();
                                bindHeader(item.getUser().getDisplayName(), item.getUser().getMainPhotoUrl());
                                renderInputState();
                                renderStatus();
                                return;
                            }
                        }
                        if (!page.isHasMore()) {
                            lockInput();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        // Vẫn đọc được tin, chỉ thiếu tên trên đầu màn.
                    }
                });
    }

    private void loadLatest() {
        ApiClient.getApiService(requireContext()).getMessages(conversationId(), PAGE_SIZE, null)
                .enqueue(new ApiCallback<Page<Message>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<Message> page) {
                        messages.clear();
                        if (page != null) {
                            List<Message> items = new ArrayList<>(page.getItems());
                            Collections.reverse(items); // Server trả mới nhất trước, màn chat xếp cũ trước.
                            messages.addAll(items);
                            nextCursor = page.getNextCursor();
                            hasMore = page.isHasMore();
                        }
                        renderAll();
                        scrollToBottom();
                        markRead();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        showError(error);
                    }
                });
    }

    private void loadOlder() {
        if (nextCursor == null) {
            return;
        }
        loadingOlder = true;
        ApiClient.getApiService(requireContext()).getMessages(conversationId(), PAGE_SIZE, nextCursor)
                .enqueue(new ApiCallback<Page<Message>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<Message> page) {
                        loadingOlder = false;
                        if (page == null) {
                            return;
                        }
                        List<Message> older = new ArrayList<>(page.getItems());
                        Collections.reverse(older);
                        int heightBefore = binding.messagesContainer.getHeight();
                        messages.addAll(0, older);
                        nextCursor = page.getNextCursor();
                        hasMore = page.isHasMore();
                        renderAll();
                        // Giữ nguyên vị trí đang đọc thay vì nhảy lên đầu.
                        binding.messagesContainer.post(() -> {
                            if (binding != null) {
                                binding.chatScroll.scrollTo(0,
                                        binding.messagesContainer.getHeight() - heightBefore);
                            }
                        });
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        loadingOlder = false;
                        if (error.is("INVALID_CURSOR")) {
                            loadLatest();
                        }
                    }
                });
    }

    private void markRead() {
        ApiClient.getApiService(requireContext()).markConversationRead(conversationId())
                .enqueue(new ApiCallback<ReadResult>(this) {
                    @Override
                    protected void onSuccess(@Nullable ReadResult result) {
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        // Không ảnh hưởng việc đọc tin.
                    }
                });
    }

    private void showError(ApiError error) {
        if (error.is("CONVERSATION_NOT_FOUND")) {
            Snackbar.make(requireActivity().findViewById(android.R.id.content), error.getMessage(),
                    Snackbar.LENGTH_LONG).show();
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG)
                .setAction(R.string.action_retry, v -> loadLatest())
                .show();
    }

    // ---------- Gửi tin ----------

    private void sendText() {
        String text = binding.chatInput.getText() == null ? "" : binding.chatInput.getText().toString().trim();
        if (text.isEmpty() || !canChat) {
            return;
        }
        binding.chatInput.setText("");
        handler.removeCallbacks(stopTyping);
        stopTyping.run();
        send(SendMessageRequest.text(text), text);
    }

    private void send(SendMessageRequest request, @Nullable String restoreText) {
        binding.sendMsgBtn.setEnabled(false);
        ApiClient.getApiService(requireContext()).sendMessage(conversationId(), request)
                .enqueue(new ApiCallback<Message>(this) {
                    @Override
                    protected void onSuccess(@Nullable Message message) {
                        binding.sendMsgBtn.setEnabled(canChat);
                        if (message != null && ChatLogic.addIfAbsent(messages, message)) {
                            renderAll();
                            scrollToBottom();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        binding.sendMsgBtn.setEnabled(canChat);
                        if (restoreText != null) {
                            binding.chatInput.setText(restoreText);
                            binding.chatInput.setSelection(restoreText.length());
                        }
                        if (error.is("CHAT_NOT_ALLOWED")) {
                            lockInput();
                        }
                        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    private void onPhotoPicked(@Nullable Uri uri) {
        if (uri == null || binding == null) {
            return;
        }
        binding.attachPhotoBtn.setEnabled(false);
        PhotoUploader.prepare(requireContext(), uri, "image", new PhotoUploader.Listener() {
            @Override
            public void onReady(@NonNull MultipartBody.Part part) {
                if (binding == null) {
                    return;
                }
                ApiClient.getApiService(requireContext()).uploadChatImage(part)
                        .enqueue(new ApiCallback<ChatImage>(ChatFragment.this) {
                            @Override
                            protected void onSuccess(@Nullable ChatImage image) {
                                binding.attachPhotoBtn.setEnabled(canChat);
                                if (image != null) {
                                    send(SendMessageRequest.image(image.getUrl()), null);
                                }
                            }

                            @Override
                            protected void onError(@NonNull ApiError error) {
                                binding.attachPhotoBtn.setEnabled(canChat);
                                Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                            }
                        });
            }

            @Override
            public void onFailed() {
                if (binding != null) {
                    binding.attachPhotoBtn.setEnabled(canChat);
                    Snackbar.make(binding.getRoot(), R.string.edit_photo_invalid, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    /** Báo "đang gõ" một lần khi bắt đầu, và "ngừng gõ" sau 2 giây không gõ thêm. */
    private void onTyping(boolean hasText) {
        if (!canChat) {
            return;
        }
        if (hasText && !typingSent) {
            typingSent = true;
            RealtimeClient.typing(conversationId(), true);
        }
        handler.removeCallbacks(stopTyping);
        handler.postDelayed(stopTyping, hasText ? TYPING_STOP_DELAY_MS : 0);
    }

    // ---------- Sự kiện socket ----------

    @Override
    public void onMessage(@NonNull Message message) {
        if (binding == null || !message.getConversationId().equals(conversationId())) {
            return;
        }
        if (ChatLogic.addIfAbsent(messages, message)) {
            renderAll();
            scrollToBottom();
        }
        if (!message.getSenderId().equals(myId())) {
            hideTyping.run();
            markRead();
        }
    }

    @Override
    public void onRead(@NonNull RealtimeEvents.Read event) {
        if (binding != null && event.getConversationId().equals(conversationId())
                && ChatLogic.markMineRead(messages, myId(), event.getReadAt()) > 0) {
            renderAll();
        }
    }

    @Override
    public void onTyping(@NonNull RealtimeEvents.Typing event) {
        if (binding == null || !event.getConversationId().equals(conversationId())
                || event.getUserId().equals(myId())) {
            return;
        }
        handler.removeCallbacks(hideTyping);
        binding.typingIndicator.setVisibility(event.isTyping() ? View.VISIBLE : View.GONE);
        if (event.isTyping()) {
            handler.postDelayed(hideTyping, TYPING_HIDE_DELAY_MS);
        }
    }

    @Override
    public void onPresence(@NonNull RealtimeEvents.Presence event) {
        if (binding != null && event.getUserId().equals(requireArguments().getString(ARG_USER_ID))) {
            online = event.isOnline();
            if (event.getLastActiveAt() != null) {
                lastActiveAt = event.getLastActiveAt();
            }
            renderStatus();
        }
    }

    @Override
    public void onReconnected() {
        if (binding != null) {
            loadLatest(); // Socket không gửi bù tin trong lúc mất kết nối.
        }
    }

    // ---------- Vẽ tin ----------

    private void renderAll() {
        binding.messagesContainer.removeAllViews();
        binding.messagesContainer.addView(binding.emptyChat); // Dòng "gửi lời chào" nằm chung khung tin.
        binding.emptyChat.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
        String me = myId();
        int lastMine = ChatLogic.lastMineIndex(messages, me);
        LayoutInflater inflater = getLayoutInflater();
        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);
            boolean mine = message.getSenderId().equals(me);
            ItemMessageBinding row = ItemMessageBinding.inflate(inflater, binding.messagesContainer, false);
            row.row.setGravity(mine ? Gravity.END : Gravity.START);
            LinearLayout.LayoutParams bubble = (LinearLayout.LayoutParams) row.text.getLayoutParams();
            int side = (int) (60 * getResources().getDisplayMetrics().density);
            bubble.setMarginStart(mine ? side : 0);
            bubble.setMarginEnd(mine ? 0 : side);
            row.text.setBackgroundResource(mine ? R.drawable.bg_chat_bubble_sent : R.drawable.bg_card);
            row.text.setTextColor(ContextCompat.getColor(requireContext(),
                    mine ? R.color.white : R.color.cupid_text_dark));
            if (message.isImage()) {
                row.text.setVisibility(View.GONE);
                row.image.setVisibility(View.VISIBLE);
                LinearLayout.LayoutParams image = (LinearLayout.LayoutParams) row.image.getLayoutParams();
                image.setMarginStart(mine ? side : 0);
                image.setMarginEnd(mine ? 0 : side);
                Images.load(row.image, message.getMediaUrl());
            } else {
                row.text.setText(message.getContent());
            }
            String time = TimeFormat.clock(message.getCreatedAt());
            row.meta.setText(i == lastMine && message.getReadAt() != null
                    ? getString(R.string.chat_meta_seen, time) : time);
            binding.messagesContainer.addView(row.getRoot());
        }
    }

    private void scrollToBottom() {
        binding.chatScroll.post(() -> {
            if (binding != null) {
                binding.chatScroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        RealtimeClient.removeListener(this);
        handler.removeCallbacksAndMessages(null);
        binding = null;
    }
}
