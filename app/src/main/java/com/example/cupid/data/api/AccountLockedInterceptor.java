package com.example.cupid.data.api;

import androidx.annotation.NonNull;

import com.example.cupid.data.local.TokenStore;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Response;

/** Bắt 403 ACCOUNT_LOCKED của mọi API cần đăng nhập. Body chỉ đọc thử, màn hình vẫn đọc lại được. */
public final class AccountLockedInterceptor implements Interceptor {

    private static final long MAX_ERROR_BODY_BYTES = 64 * 1024;

    private final TokenStore tokens;
    private final AccountLock.Handler handler;

    public AccountLockedInterceptor(@NonNull TokenStore tokens, @NonNull AccountLock.Handler handler) {
        this.tokens = tokens;
        this.handler = handler;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Response response = chain.proceed(chain.request());
        // Đăng nhập tài khoản bị khóa cũng trả 403 này, nhưng chưa có phiên nào: để màn Đăng nhập tự báo.
        if (response.code() == 403 && AuthInterceptor.needsAuth(response.request().url().encodedPath())) {
            ApiError locked = AccountLock.parse(403, response.peekBody(MAX_ERROR_BODY_BYTES).string());
            if (locked != null) {
                AccountLock.report(tokens, locked.detailString("reason"), handler);
            }
        }
        return response;
    }
}
