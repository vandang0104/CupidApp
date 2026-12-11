package com.example.cupid.call;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.CallInfo;

/** Câu báo cho người dùng theo mã lỗi API cuộc gọi và lý do kết thúc (android-video-call.md). */
public final class CallMessages {

    public static final String CHAT_NOT_ALLOWED = "CHAT_NOT_ALLOWED";
    public static final String USER_BUSY = "USER_BUSY";
    public static final String CALL_NOT_CONFIGURED = "CALL_NOT_CONFIGURED";
    public static final String USER_NOT_FOUND = "USER_NOT_FOUND";
    public static final String CALL_NOT_FOUND = "CALL_NOT_FOUND";
    public static final String CALL_STATE_INVALID = "CALL_STATE_INVALID";

    private CallMessages() {
    }

    /** Câu riêng cho mã lỗi, hoặc null để dùng câu server gửi. */
    @Nullable
    @StringRes
    public static Integer forError(@NonNull String code) {
        switch (code) {
            case CHAT_NOT_ALLOWED:
                return R.string.call_error_not_allowed;
            case USER_BUSY:
                return R.string.call_error_busy;
            case CALL_NOT_CONFIGURED:
                return R.string.call_error_not_configured;
            case USER_NOT_FOUND:
                return R.string.call_error_user_not_found;
            case CALL_NOT_FOUND:
            case CALL_STATE_INVALID:
                return R.string.call_finished;
            default:
                return null;
        }
    }

    /** Cuộc gọi không còn (server khởi động lại, người kia vừa hủy...): đóng màn gọi. */
    public static boolean isCallGone(@NonNull ApiError error) {
        return error.is(CALL_NOT_FOUND) || error.is(CALL_STATE_INVALID);
    }

    /** Câu báo khi nhận call:ended. */
    @StringRes
    public static int forEndedReason(@Nullable String reason) {
        if (CallInfo.REASON_HANGUP.equals(reason)) {
            return R.string.call_peer_hung_up;
        }
        if (CallInfo.REASON_DISCONNECTED.equals(reason)) {
            return R.string.call_peer_disconnected;
        }
        return R.string.call_finished;
    }
}
