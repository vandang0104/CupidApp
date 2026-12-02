package com.example.cupid.data.realtime;

import androidx.annotation.Nullable;

/**
 * Xử lý connect_error của socket. Server chỉ kiểm tra token lúc bắt tay, nên khi socket tự nối lại sau
 * lúc rớt mạng mà token đã hết hạn thì nhận TOKEN_EXPIRED: làm mới token rồi nối lại một lần.
 */
public enum ConnectErrorPolicy {
    /** TOKEN_EXPIRED: gọi một API bất kỳ để TokenAuthenticator làm mới token, rồi kết nối lại. */
    REFRESH_THEN_RECONNECT,
    /** INVALID_TOKEN / UNAUTHORIZED: phiên hỏng, không thử lại (REST sẽ đưa về màn đăng nhập). */
    STOP,
    /** ACCOUNT_LOCKED: không thử lại, không refresh; kết thúc phiên và về màn đăng nhập. */
    LOCKED,
    /** Lỗi mạng: để thư viện tự nối lại. */
    RETRY;

    public static ConnectErrorPolicy of(@Nullable String message, boolean alreadyRefreshed) {
        if ("ACCOUNT_LOCKED".equals(message)) {
            return LOCKED;
        }
        if ("TOKEN_EXPIRED".equals(message)) {
            return alreadyRefreshed ? STOP : REFRESH_THEN_RECONNECT;
        }
        if ("INVALID_TOKEN".equals(message) || "UNAUTHORIZED".equals(message)) {
            return STOP;
        }
        return RETRY;
    }
}
