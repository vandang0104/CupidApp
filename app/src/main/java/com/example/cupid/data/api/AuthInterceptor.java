package com.example.cupid.data.api;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.cupid.data.local.TokenManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/** Interceptor tự động thêm Header Authorization: Bearer <token> vào các API cần đăng nhập. */
public class AuthInterceptor implements Interceptor {

    private final Context context;

    public AuthInterceptor(Context context) {
        this.context = context.getApplicationContext();
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request originalRequest = chain.request();
        String token = TokenManager.getInstance(context).getAuthToken();
        if (token != null && !token.isEmpty() && originalRequest.header("Authorization") == null
                && needsAuth(originalRequest.url().encodedPath())) {
            Request authenticatedRequest = originalRequest.newBuilder()
                    .header("Authorization", "Bearer " + token)
                    .build();
            return chain.proceed(authenticatedRequest);
        }
        return chain.proceed(originalRequest);
    }

    /** Nhóm /auth là công khai, trừ đổi mật khẩu; 401 ở đó là sai thông tin, không phải hết phiên. */
    static boolean needsAuth(String path) {
        return !path.contains("/auth/") || path.endsWith("/auth/password/change");
    }
}
