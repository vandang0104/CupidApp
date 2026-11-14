package com.example.cupid.ui.common;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.ui.home.FilterState;
import com.example.cupid.ui.onboarding.OnboardingData;

/** Bắt đầu và kết thúc phiên đăng nhập, gồm cả dọn dữ liệu của tài khoản trước. */
public final class Session {

    private static final MutableLiveData<Long> expiredEvents = new MutableLiveData<>();
    private static volatile boolean expiredPending;

    private Session() {
    }

    public static void start(@NonNull Context context, @NonNull LoginResponse auth) {
        clearLocalData();
        TokenManager tokens = TokenManager.getInstance(context);
        tokens.clear();
        tokens.saveTokens(auth.getAccessToken(), auth.getRefreshToken());
        tokens.setOnboardingCompleted(auth.isOnboardingCompleted());
    }

    public static void clear(@NonNull Context context) {
        TokenManager.getInstance(context).clear();
        clearLocalData();
        RouteNavigator.clearPending();
    }

    /** Refresh token không còn dùng được. Chạy trên thread của OkHttp. */
    public static void expire(@NonNull Context context) {
        clear(context);
        expiredPending = true;
        expiredEvents.postValue(System.currentTimeMillis());
    }

    /** MainActivity theo dõi để quay về màn đăng nhập. */
    @NonNull
    public static LiveData<Long> expiredEvents() {
        return expiredEvents;
    }

    /** LiveData phát lại giá trị cũ khi xoay màn hình, nên mỗi lần hết phiên chỉ xử lý một lần. */
    public static boolean consumeExpired() {
        boolean pending = expiredPending;
        expiredPending = false;
        return pending;
    }

    private static void clearLocalData() {
        RealtimeClient.disconnect();
        ProfileRepository.clear();
        FilterState.clear();
        OnboardingData.clear();
    }
}
