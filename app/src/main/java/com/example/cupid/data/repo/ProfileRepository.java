package com.example.cupid.data.repo;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.UserProfileResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Hồ sơ của tôi: giữ bản mới nhất từ GET /me để các màn hình dùng chung. */
public final class ProfileRepository {

    @Nullable
    private static volatile UserProfileResponse cached;

    private ProfileRepository() {
    }

    @Nullable
    public static UserProfileResponse cached() {
        return cached;
    }

    /** Lưu hồ sơ server vừa trả về (mọi API sửa hồ sơ đều trả về bản đầy đủ). */
    public static void update(@NonNull Context context, @Nullable UserProfileResponse me) {
        if (me != null) {
            cached = me;
            if (me.getOnboardingCompleted() != null) {
                TokenManager.getInstance(context).setOnboardingCompleted(me.getOnboardingCompleted());
            }
        }
    }

    public static void load(@NonNull Context context, @Nullable Callback<UserProfileResponse> callback) {
        Context appContext = context.getApplicationContext();
        ApiClient.getApiService(appContext).getMyProfile().enqueue(new Callback<UserProfileResponse>() {
            @Override
            public void onResponse(@NonNull Call<UserProfileResponse> call,
                                   @NonNull Response<UserProfileResponse> response) {
                if (response.isSuccessful()) {
                    update(appContext, response.body());
                }
                if (callback != null) {
                    callback.onResponse(call, response);
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserProfileResponse> call, @NonNull Throwable t) {
                if (callback != null) {
                    callback.onFailure(call, t);
                }
            }
        });
    }

    public static void clear() {
        cached = null;
    }
}
