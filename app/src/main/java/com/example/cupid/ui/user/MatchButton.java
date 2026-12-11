package com.example.cupid.ui.user;

import androidx.annotation.Nullable;

/**
 * Nút "Ghép đôi" trên hồ sơ người khác, theo matchId và mySwipe của GET /users/{id}.
 * Ghép đôi và kết bạn là hai quan hệ riêng: bạn bè ngoài đời vẫn bấm được mà không phải tìm nhau ở Khám phá.
 */
public enum MatchButton {
    /** Đang match (đã có nút Hủy ghép đôi), hoặc đã bỏ qua người này: server không cho vuốt lại. */
    HIDDEN,
    /** Chưa vuốt: bấm = POST /swipes LIKE. */
    LIKE,
    /** Đã thích, chờ người kia: "Đã gửi ghép đôi", không bấm được. */
    SENT;

    public static MatchButton of(@Nullable String matchId, @Nullable String mySwipe) {
        if (matchId != null) {
            return HIDDEN;
        }
        if (mySwipe == null) {
            return LIKE;
        }
        return "LIKE".equals(mySwipe) || "SUPER_LIKE".equals(mySwipe) ? SENT : HIDDEN;
    }
}
