package com.example.cupid.data.local;

import androidx.annotation.Nullable;

/** Nơi giữ cặp token của phiên đăng nhập hiện tại. */
public interface TokenStore {

    @Nullable
    String getAuthToken();

    @Nullable
    String getRefreshToken();

    void saveTokens(String accessToken, @Nullable String refreshToken);

    /** Xóa phiên trong máy. */
    void clear();
}
