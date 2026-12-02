package com.example.cupid.push;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.DeviceRequest;
import com.google.firebase.messaging.FirebaseMessaging;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Gửi FCM token lên server để nhận push, và gỡ trước khi đăng xuất. */
public final class PushTokens {

    private static final String PREFS = "cupid_push";
    private static final String KEY_TOKEN = "fcm_token";

    private PushTokens() {
    }

    /** Gọi khi vào app đã đăng nhập: lấy token hiện tại và gửi lên (server bỏ qua nếu đã có). */
    public static void register(@NonNull Context context) {
        Context app = context.getApplicationContext();
        if (!TokenManager.getInstance(app).isLoggedIn()) {
            return;
        }
        try {
            FirebaseMessaging.getInstance().getToken()
                    .addOnSuccessListener(token -> send(app, token));
        } catch (IllegalStateException noFirebase) {
            // Máy không có Google Play services: không nhận được push, app vẫn chạy bình thường.
        }
    }

    /** FirebaseMessagingService báo token mới. */
    static void onNewToken(@NonNull Context context, @NonNull String token) {
        Context app = context.getApplicationContext();
        save(app, token);
        if (TokenManager.getInstance(app).isLoggedIn()) {
            send(app, token);
        }
    }

    /**
     * DELETE /me/devices/{token} để máy không nhận push của tài khoản này nữa, xong mới chạy {@code then}
     * (gọi /auth/logout). Truyền access token sẵn vì phiên trong máy đã bị xóa trước đó.
     */
    public static void unregister(@NonNull Context context, @Nullable String accessToken, @NonNull Runnable then) {
        Context app = context.getApplicationContext();
        String token = prefs(app).getString(KEY_TOKEN, null);
        if (token == null || accessToken == null) {
            then.run();
            return;
        }
        ApiClient.getApiService(app).unregisterDevice("Bearer " + accessToken, token)
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                        then.run();
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                        then.run();
                    }
                });
    }

    /**
     * Tài khoản bị khóa: không gọi được DELETE /me/devices nữa, nên hủy luôn FCM token trong máy để server
     * không đẩy push của tài khoản đó tới máy này. Lần đăng nhập sau {@link #register} lấy token mới.
     */
    public static void forget(@NonNull Context context) {
        Context app = context.getApplicationContext();
        prefs(app).edit().remove(KEY_TOKEN).apply();
        try {
            FirebaseMessaging.getInstance().deleteToken();
        } catch (IllegalStateException noFirebase) {
            // Không có Google Play services thì cũng không có token để hủy.
        }
    }

    private static void send(Context app, String token) {
        save(app, token);
        ApiClient.getApiService(app).registerDevice(new DeviceRequest(token)).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                // Lần mở app sau gửi lại.
            }
        });
    }

    private static void save(Context app, String token) {
        prefs(app).edit().putString(KEY_TOKEN, token).apply();
    }

    private static SharedPreferences prefs(Context app) {
        return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
