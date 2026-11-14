package com.example.cupid.ui.friends;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.api.ApiService;
import com.example.cupid.data.model.FriendshipItem;
import com.example.cupid.data.model.OtherUserProfile;
import com.example.cupid.data.model.UserIdRequest;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/** Thực hiện hành động của nút kết bạn, dùng chung cho hồ sơ người khác và màn Tìm bạn. */
public final class FriendActions {

    /** Trạng thái mới sau khi bấm (NONE / OUTGOING / INCOMING / FRIENDS) và friendshipId nếu có. */
    public interface Result {
        void onDone(@NonNull String friendStatus, @Nullable String friendshipId);
    }

    private FriendActions() {
    }

    public static void perform(@NonNull Fragment fragment, @NonNull String userId, @NonNull String displayName,
                               @NonNull String friendStatus, @Nullable String friendshipId, @NonNull Result result) {
        ApiService api = ApiClient.getApiService(fragment.requireContext());
        switch (FriendButton.of(friendStatus)) {
            case SEND:
                api.sendFriendRequest(new UserIdRequest(userId)).enqueue(friendship(fragment, result));
                break;
            case ACCEPT:
                api.acceptFriendRequest(friendshipId).enqueue(friendship(fragment, result));
                break;
            case CANCEL:
                api.deleteFriendRequest(friendshipId)
                        .enqueue(done(fragment, OtherUserProfile.FRIEND_NONE, result));
                break;
            case REMOVE:
                new MaterialAlertDialogBuilder(fragment.requireContext())
                        .setTitle(fragment.getString(R.string.friend_remove_title, displayName))
                        .setMessage(R.string.friend_remove_message)
                        .setNegativeButton(R.string.action_cancel, null)
                        .setPositiveButton(R.string.friend_action_remove, (d, w) -> api.removeFriend(userId)
                                .enqueue(done(fragment, OtherUserProfile.FRIEND_NONE, result)))
                        .show();
                break;
        }
    }

    private static ApiCallback<FriendshipItem> friendship(Fragment fragment, Result result) {
        return new ApiCallback<FriendshipItem>(fragment) {
            @Override
            protected void onSuccess(@Nullable FriendshipItem item) {
                if (item == null) {
                    return;
                }
                // Họ đã mời tôi trước thì gửi lời mời là thành bạn luôn (ACCEPTED).
                result.onDone("ACCEPTED".equals(item.getStatus())
                        ? OtherUserProfile.FRIEND_FRIENDS : OtherUserProfile.FRIEND_OUTGOING, item.getId());
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                handleError(fragment, error, result);
            }
        };
    }

    private static ApiCallback<Void> done(Fragment fragment, String status, Result result) {
        return new ApiCallback<Void>(fragment) {
            @Override
            protected void onSuccess(@Nullable Void nothing) {
                result.onDone(status, null);
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                handleError(fragment, error, result);
            }
        };
    }

    private static void handleError(Fragment fragment, ApiError error, Result result) {
        String status = FriendButton.statusAfterConflict(error.getCode());
        if (status != null) {
            result.onDone(status, null);
            return;
        }
        Snackbar.make(fragment.requireView(), error.getMessage(), Snackbar.LENGTH_LONG).show();
    }
}
