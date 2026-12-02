package com.example.cupid.ui.common;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.cupid.data.api.AccountLock;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.push.PushTokens;
import com.example.cupid.ui.home.FilterState;
import com.example.cupid.ui.onboarding.OnboardingData;

/** Bắt đầu và kết thúc phiên đăng nhập, gồm cả dọn dữ liệu của tài khoản trước. */
public final class Session {

    /** Phiên bị kết thúc từ phía server: hết hạn, hoặc tài khoản bị khóa. */
    public static final class End {
        public final boolean locked;
        /** Lý do khóa admin ghi, null nếu không có. */
        @Nullable
        public final String reason;

        End(boolean locked, @Nullable String reason) {
            this.locked = locked;
            this.reason = reason;
        }
    }

    private static final MutableLiveData<Long> endedEvents = new MutableLiveData<>();
    @Nullable
    private static volatile End pendingEnd;

    private Session() {
    }

    public static void start(@NonNull Context context, @NonNull LoginResponse auth) {
        clearLocalData();
        TokenManager tokens = TokenManager.getInstance(context);
        tokens.clear();
        tokens.saveTokens(auth.getAccessToken(), auth.getRefreshToken());
        tokens.setOnboardingCompleted(auth.isOnboardingCompleted());
        AccountLock.reset();
    }

    public static void clear(@NonNull Context context) {
        TokenManager.getInstance(context).clear();
        clearLocalData();
        RouteNavigator.clearPending();
    }

    /** Refresh token không còn dùng được. Chạy trên thread của OkHttp. */
    public static void expire(@NonNull Context context) {
        clear(context);
        end(new End(false, null));
    }

    /**
     * Admin đã khóa tài khoản (qua {@link AccountLock}): xóa phiên, ngắt socket, hủy FCM token trong máy rồi
     * báo MainActivity về màn đăng nhập. Chạy trên thread của OkHttp hoặc socket.
     */
    public static void lock(@NonNull Context context, @Nullable String reason) {
        PushTokens.forget(context);
        clear(context);
        end(new End(true, reason));
    }

    private static void end(End end) {
        pendingEnd = end;
        endedEvents.postValue(System.currentTimeMillis());
    }

    /** MainActivity theo dõi để quay về màn đăng nhập. */
    @NonNull
    public static LiveData<Long> endedEvents() {
        return endedEvents;
    }

    /** LiveData phát lại giá trị cũ khi xoay màn hình, nên mỗi lần kết thúc phiên chỉ xử lý một lần. */
    @Nullable
    public static End consumeEnd() {
        End end = pendingEnd;
        pendingEnd = null;
        return end;
    }

    private static void clearLocalData() {
        RealtimeClient.disconnect();
        ProfileRepository.clear();
        FilterState.clear();
        OnboardingData.clear();
    }
}
