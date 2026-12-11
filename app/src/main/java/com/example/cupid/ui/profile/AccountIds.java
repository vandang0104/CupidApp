package com.example.cupid.ui.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Cách hiện tên tài khoản và UID ở hồ sơ của mình (để bạn bè tìm được ở màn Tìm bạn).
 * Không phụ thuộc Android để test được.
 */
public final class AccountIds {

    private static final int HEAD = 8;
    private static final int TAIL = 4;

    private AccountIds() {
    }

    /** "@tên_tài_khoản"; chưa có thì null. */
    @Nullable
    public static String handle(@Nullable String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        String name = username.trim();
        return name.startsWith("@") ? name : "@" + name;
    }

    /** UID dài 36 ký tự: chỉ hiện đầu và đuôi cho gọn, sao chép thì vẫn lấy đủ. */
    @NonNull
    public static String shortUid(@NonNull String id) {
        if (id.length() <= HEAD + TAIL + 1) {
            return id;
        }
        return id.substring(0, HEAD) + "…" + id.substring(id.length() - TAIL);
    }
}
