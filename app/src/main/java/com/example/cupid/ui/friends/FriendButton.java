package com.example.cupid.ui.friends;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.cupid.R;
import com.example.cupid.data.model.OtherUserProfile;

/** Nút kết bạn theo friendStatus của server (bảng trong android-social.md). */
public enum FriendButton {
    /** NONE: chưa có gì, bấm để gửi lời mời. */
    SEND(R.string.friend_action_send),
    /** OUTGOING: tôi đã gửi, bấm để hủy lời mời. */
    CANCEL(R.string.friend_action_cancel),
    /** INCOMING: họ đã gửi cho tôi, bấm để chấp nhận. */
    ACCEPT(R.string.friend_action_accept),
    /** FRIENDS: đã là bạn, bấm để xóa bạn. */
    REMOVE(R.string.friend_action_remove);

    @StringRes
    public final int label;

    FriendButton(@StringRes int label) {
        this.label = label;
    }

    @NonNull
    public static FriendButton of(@Nullable String friendStatus) {
        if (OtherUserProfile.FRIEND_OUTGOING.equals(friendStatus)) return CANCEL;
        if (OtherUserProfile.FRIEND_INCOMING.equals(friendStatus)) return ACCEPT;
        if (OtherUserProfile.FRIEND_FRIENDS.equals(friendStatus)) return REMOVE;
        return SEND;
    }

    /** Lỗi 409 khi bấm lại: đổi nút theo trạng thái thật thay vì báo lỗi. */
    @Nullable
    public static String statusAfterConflict(@NonNull String errorCode) {
        if ("REQUEST_ALREADY_SENT".equals(errorCode)) return OtherUserProfile.FRIEND_OUTGOING;
        if ("ALREADY_FRIENDS".equals(errorCode)) return OtherUserProfile.FRIEND_FRIENDS;
        return null;
    }
}
