package com.example.cupid.ui.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.UserIdRequest;
import com.google.android.material.snackbar.Snackbar;

/** Mở màn chat với một người: lấy hội thoại đã có hoặc tạo mới (POST /conversations), rồi chuyển màn. */
public final class ChatNavigator {

    private ChatNavigator() {
    }

    public static void openWith(@NonNull Fragment fragment, @NonNull String userId) {
        ApiClient.getApiService(fragment.requireContext()).openConversation(new UserIdRequest(userId))
                .enqueue(new ApiCallback<ConversationItem>(fragment) {
                    @Override
                    protected void onSuccess(@Nullable ConversationItem conversation) {
                        if (conversation != null) {
                            open(fragment, conversation);
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        Snackbar.make(fragment.requireView(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    public static void open(@NonNull Fragment fragment, @NonNull ConversationItem conversation) {
        NavHostFragment.findNavController(fragment)
                .navigate(R.id.action_global_chat, ChatFragment.args(conversation));
    }
}
