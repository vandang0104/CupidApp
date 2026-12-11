package com.example.cupid.push;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * Đọc push cuộc gọi (INCOMING_CALL, MISSED_CALL, CALL_CANCELLED). Server gửi các push này dạng data-only để
 * app tự hiện, kể cả khi app đã bị tắt. Không phụ thuộc Android để test được.
 */
public final class CallPush {

    /** Cuộc gọi đổ chuông tối đa 30 giây. */
    public static final long MAX_RING_MS = 30_000;

    private CallPush() {
    }

    /** Push báo cuộc gọi đã kết thúc khi còn đổ chuông: nhỡ hoặc người gọi hủy. */
    public static boolean isCallOver(@Nullable String type) {
        return PushRoute.TYPE_MISSED_CALL.equals(type) || PushRoute.TYPE_CALL_CANCELLED.equals(type);
    }

    /**
     * Còn bao lâu nữa thì hết đổ chuông, tính theo {@code expiresAt} (ISO) của server, tối đa 30 giây.
     * Không đọc được {@code expiresAt} thì coi như còn đủ 30 giây. Trả về 0 nếu đã quá hạn.
     */
    public static long ringTimeoutMs(@Nullable String expiresAt, long nowMs) {
        if (expiresAt == null || expiresAt.isEmpty()) {
            return MAX_RING_MS;
        }
        long left;
        try {
            left = Instant.parse(expiresAt).toEpochMilli() - nowMs;
        } catch (DateTimeParseException e) {
            return MAX_RING_MS;
        }
        return Math.max(0, Math.min(MAX_RING_MS, left));
    }

    /** Push có phần notification thì lấy chữ ở đó, push data-only thì lấy {@code data[key]}. */
    @Nullable
    public static String text(@Nullable String fromNotification, @NonNull Map<String, String> data,
                              @NonNull String key) {
        if (fromNotification != null) {
            return fromNotification;
        }
        String value = data.get(key);
        return value == null || value.isEmpty() ? null : value;
    }
}
