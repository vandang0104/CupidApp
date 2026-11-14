package com.example.cupid.ui.chat;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.MatchItem;
import com.example.cupid.data.model.Message;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.UserCard;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.realtime.ChatLogic;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.data.realtime.RealtimeEvents;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentMatchesBinding;
import com.example.cupid.databinding.ItemConversationBinding;
import com.example.cupid.databinding.ItemPersonActionBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TimeFormat;
import com.example.cupid.ui.user.UserProfileFragment;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** 8. Ghép đôi — người vừa ghép đôi chưa nhắn tin (GET /matches) và danh sách chat (GET /conversations). */
public class MatchesFragment extends Fragment implements RealtimeClient.Listener {

    private static final int PAGE_SIZE = 50;

    private FragmentMatchesBinding binding;
    private final List<MatchItem> newMatches = new ArrayList<>();
    private final List<ConversationItem> conversations = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMatchesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);
        binding.notifications.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_global_notifications));
        binding.chatSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderConversations();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        RealtimeClient.addListener(this);
        render();
    }

    /** Các tab chỉ ẩn/hiện, nên tải lại cả khi quay lại màn này và khi tab được mở. */
    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            load();
        }
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && binding != null) {
            load();
        }
    }

    private void load() {
        ApiClient.getApiService(requireContext()).getMatches(PAGE_SIZE, 0)
                .enqueue(new ApiCallback<Page<MatchItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<MatchItem> page) {
                        newMatches.clear();
                        if (page != null) {
                            for (MatchItem item : page.getItems()) {
                                // Đã có hội thoại thì nằm ở danh sách chat bên dưới.
                                if (item.getConversationId() == null) {
                                    newMatches.add(item);
                                }
                            }
                        }
                        renderMatches();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        showError(error);
                    }
                });
        loadConversations();
    }

    private void loadConversations() {
        ApiClient.getApiService(requireContext()).getConversations(PAGE_SIZE, 0)
                .enqueue(new ApiCallback<Page<ConversationItem>>(this) {
                    @Override
                    protected void onSuccess(@Nullable Page<ConversationItem> page) {
                        conversations.clear();
                        if (page != null) {
                            conversations.addAll(page.getItems());
                        }
                        renderConversations();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        showError(error);
                    }
                });
    }

    private void showError(ApiError error) {
        if (!isHidden()) {
            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_retry, v -> load())
                    .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                    .show();
        }
    }

    private void render() {
        renderMatches();
        renderConversations();
    }

    private void renderMatches() {
        binding.newMatchesTitle.setText(getString(R.string.matches_new_title, newMatches.size()));
        binding.newMatchesList.removeAllViews();
        binding.newMatchesEmpty.setVisibility(newMatches.isEmpty() ? View.VISIBLE : View.GONE);
        for (MatchItem match : newMatches) {
            UserCard user = match.getUser();
            ItemPersonActionBinding row = ItemPersonActionBinding.inflate(getLayoutInflater(),
                    binding.newMatchesList, false);
            Images.load(row.avatar, user.getMainPhotoUrl());
            row.name.setText(user.getAge() == null ? user.getDisplayName()
                    : getString(R.string.profile_name_age, user.getDisplayName(), user.getAge()));
            int common = user.getCommonInterestNames().size();
            String when = TimeFormat.agoInSentence(match.getCreatedAt());
            row.subtitle.setText(common > 0 ? getString(R.string.matches_new_meta_common, when, common)
                    : getString(R.string.matches_new_meta, when));
            row.action.setText(R.string.user_profile_message);
            row.action.setOnClickListener(v -> ChatNavigator.openWith(this, user.getId()));
            row.getRoot().setOnClickListener(v -> openProfile(user.getId()));
            binding.newMatchesList.addView(row.getRoot());
        }
    }

    private void renderConversations() {
        if (binding == null) {
            return;
        }
        String query = binding.chatSearch.getText() == null ? ""
                : Interests.normalize(binding.chatSearch.getText().toString());
        UserProfileResponse me = ProfileRepository.cached();
        String myId = me == null ? null : me.getId();
        binding.chatList.removeAllViews();
        int shown = 0;
        for (ConversationItem conversation : conversations) {
            UserCard user = conversation.getUser();
            if (!query.isEmpty() && !Interests.normalize(user.getDisplayName()).contains(query)) {
                continue;
            }
            shown++;
            ItemConversationBinding row = ItemConversationBinding.inflate(getLayoutInflater(),
                    binding.chatList, false);
            Images.load(row.avatar, user.getMainPhotoUrl());
            row.onlineDot.setVisibility(conversation.isOnline() ? View.VISIBLE : View.GONE);
            row.name.setText(user.getDisplayName());
            row.lastMessage.setText(preview(conversation.getLastMessage(), myId));
            row.meta.setText(meta(conversation, myId));
            int unread = conversation.getUnreadCount();
            row.unread.setVisibility(unread > 0 ? View.VISIBLE : View.GONE);
            row.unread.setText(unread > 99 ? "99+" : String.valueOf(unread));
            row.getRoot().setOnClickListener(v -> ChatNavigator.open(this, conversation));
            binding.chatList.addView(row.getRoot());
        }
        binding.chatEmpty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
        binding.chatEmpty.setText(conversations.isEmpty() ? R.string.matches_chat_empty : R.string.matches_chat_no_result);
    }

    private String preview(@Nullable Message message, @Nullable String myId) {
        if (message == null) {
            return getString(R.string.matches_chat_say_hi);
        }
        String body = message.isImage() ? getString(R.string.matches_chat_photo) : message.getContent();
        return message.getSenderId().equals(myId) ? getString(R.string.matches_chat_mine, body) : body;
    }

    private String meta(ConversationItem conversation, @Nullable String myId) {
        Message last = conversation.getLastMessage();
        if (last == null) {
            return conversation.isCanChat() ? "" : getString(R.string.matches_chat_locked);
        }
        String time = TimeFormat.ago(last.getCreatedAt());
        if (last.getSenderId().equals(myId) && last.getReadAt() != null) {
            return getString(R.string.chat_meta_seen, time);
        }
        return conversation.isCanChat() ? time : getString(R.string.matches_chat_locked_meta, time);
    }

    private void openProfile(String userId) {
        NavHostFragment.findNavController(this).navigate(R.id.action_global_userProfile,
                UserProfileFragment.args(userId));
    }

    // ---------- Sự kiện socket ----------

    @Override
    public void onMessage(@NonNull Message message) {
        if (binding == null) {
            return;
        }
        UserProfileResponse me = ProfileRepository.cached();
        boolean known = ChatLogic.applyToConversations(conversations, message, me == null ? null : me.getId(),
                ChatFragment.openConversationId());
        if (known) {
            renderConversations();
        } else {
            load(); // Hội thoại mới (vd người vừa ghép đôi nhắn trước): tải lại cả hai phần.
        }
    }

    @Override
    public void onPresence(@NonNull RealtimeEvents.Presence event) {
        if (binding != null && ChatLogic.applyPresence(conversations, event.getUserId(), event.isOnline(),
                event.getLastActiveAt())) {
            renderConversations();
        }
    }

    @Override
    public void onReconnected() {
        if (binding != null) {
            loadConversations();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        RealtimeClient.removeListener(this);
        binding = null;
    }
}
