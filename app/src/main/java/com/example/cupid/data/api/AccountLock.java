package com.example.cupid.data.api;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.local.TokenStore;

/**
 * Tài khoản bị admin khóa: mọi API cần đăng nhập, POST /auth/refresh và socket đều trả ACCOUNT_LOCKED.
 * Mọi nơi phát hiện mã này (interceptor, authenticator, connect_error của socket) đều báo về đây, nên mỗi
 * phiên chỉ xử lý một lần: xóa token rồi gọi {@link Handler} để ngắt socket, quên FCM token và về màn đăng nhập.
 */
public final class AccountLock {

    public interface Handler {
        /** @param reason lý do admin ghi, null nếu không có. */
        void onAccountLocked(@Nullable String reason);
    }

    private static volatile boolean tripped;

    private AccountLock() {
    }

    /** Lỗi đã đọc nếu response là 403 ACCOUNT_LOCKED, không thì null. */
    @Nullable
    public static ApiError parse(int status, @Nullable String body) {
        if (status != 403 || body == null) {
            return null;
        }
        ApiError error = ApiError.parse(status, body);
        return error.is(ApiError.ACCOUNT_LOCKED) ? error : null;
    }

    /** Nhiều request cùng lúc có thể cùng nhận 403: chỉ lần đầu xóa phiên và báo handler. */
    public static void report(@NonNull TokenStore tokens, @Nullable String reason, @NonNull Handler handler) {
        synchronized (AccountLock.class) {
            if (tripped) {
                return;
            }
            tripped = true;
        }
        tokens.clear();
        handler.onAccountLocked(reason);
    }

    /** Đăng nhập lại: phiên mới chưa bị khóa. */
    public static void reset() {
        tripped = false;
    }

    public static boolean isTripped() {
        return tripped;
    }

    /**
     * Sau khi phiên bị khóa, kết quả của API cần đăng nhập (403, hoặc 401 khi refresh bị từ chối) không còn
     * nghĩa với màn sắp đóng: bỏ qua để không hiện lỗi chồng lên thông báo khóa. API công khai như đăng nhập
     * vẫn nhận kết quả bình thường.
     */
    public static boolean ignoresResultOf(@NonNull String path) {
        return tripped && AuthInterceptor.needsAuth(path);
    }
}
