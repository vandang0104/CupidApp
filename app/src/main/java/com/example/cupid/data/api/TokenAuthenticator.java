package com.example.cupid.data.api;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.local.TokenStore;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.model.RefreshTokenRequest;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.ResponseBody;
import okhttp3.Route;

/**
 * Khi API trả 401 vì access token hết hạn: gọi POST /auth/refresh, lưu cặp token mới rồi gửi lại
 * request. Refresh token cũ bị thu hồi sau mỗi lần đổi, nên luôn phải lưu cái mới. Nếu refresh token
 * cũng không còn dùng được thì kết thúc phiên đăng nhập; nếu tài khoản bị khóa thì báo {@link AccountLock}.
 * Mỗi request chỉ refresh tối đa một lần, nên không bao giờ gọi /auth/refresh lặp.
 */
public final class TokenAuthenticator implements Authenticator {

    private final TokenStore tokens;
    private final ApiService refreshService;
    private final Runnable onSessionExpired;
    private final AccountLock.Handler onAccountLocked;

    /** @param refreshService client riêng, không gắn authenticator này để tránh gọi lặp vô hạn. */
    public TokenAuthenticator(@NonNull TokenStore tokens, @NonNull ApiService refreshService,
                              @NonNull Runnable onSessionExpired, @NonNull AccountLock.Handler onAccountLocked) {
        this.tokens = tokens;
        this.refreshService = refreshService;
        this.onSessionExpired = onSessionExpired;
        this.onAccountLocked = onAccountLocked;
    }

    @Nullable
    @Override
    public Request authenticate(@Nullable Route route, @NonNull okhttp3.Response response) throws IOException {
        Request request = response.request();
        String sentHeader = request.header("Authorization");
        // Không gắn token (đăng nhập sai mật khẩu...) hoặc đã thử lại một lần: trả 401 về cho màn hình.
        if (sentHeader == null || response.priorResponse() != null) {
            return null;
        }
        synchronized (this) {
            String accessToken = tokens.getAuthToken();
            if (accessToken == null) {
                return null; // Người dùng vừa đăng xuất trong lúc request đang chạy.
            }
            if (!sentHeader.equals(bearer(accessToken))) {
                return withToken(request, accessToken); // Request khác đã refresh xong trước đó.
            }
            String refreshToken = tokens.getRefreshToken();
            if (refreshToken == null) {
                onSessionExpired.run();
                return null;
            }
            retrofit2.Response<LoginResponse> refreshed =
                    refreshService.refresh(new RefreshTokenRequest(refreshToken)).execute();
            LoginResponse pair = refreshed.body();
            if (refreshed.isSuccessful() && pair != null && pair.getAccessToken() != null) {
                tokens.saveTokens(pair.getAccessToken(), pair.getRefreshToken());
                return withToken(request, pair.getAccessToken());
            }
            ApiError locked = AccountLock.parse(refreshed.code(), errorBody(refreshed));
            if (locked != null) {
                AccountLock.report(tokens, locked.detailString("reason"), onAccountLocked);
                return null;
            }
            // Chỉ kết thúc phiên khi server từ chối hẳn; lỗi 5xx thì giữ nguyên để lần sau thử lại.
            if (refreshed.code() == 400 || refreshed.code() == 401) {
                onSessionExpired.run();
            }
            return null;
        }
    }

    @Nullable
    private static String errorBody(retrofit2.Response<?> response) {
        try (ResponseBody body = response.errorBody()) {
            return body == null ? null : body.string();
        } catch (IOException unreadable) {
            return null;
        }
    }

    private static Request withToken(Request request, String accessToken) {
        return request.newBuilder().header("Authorization", bearer(accessToken)).build();
    }

    private static String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }
}
