package com.example.cupid.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

/** Quản lý lưu trữ Auth Token và thông tin phiên đăng nhập người dùng. */
public class TokenManager implements TokenStore {

    private static final String PREF_NAME = "cupid_auth_prefs";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_ONBOARDING_COMPLETED = "onboarding_completed";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";

    private static TokenManager instance;
    private final SharedPreferences prefs;

    private TokenManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized TokenManager getInstance(Context context) {
        if (instance == null) {
            instance = new TokenManager(context);
        }
        return instance;
    }

    @Nullable
    @Override
    public String getAuthToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    @Nullable
    @Override
    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    @Override
    public void saveTokens(String accessToken, @Nullable String refreshToken) {
        SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_TOKEN, accessToken)
                .putBoolean(KEY_IS_LOGGED_IN, true);
        if (refreshToken != null) {
            editor.putString(KEY_REFRESH_TOKEN, refreshToken);
        }
        editor.apply();
    }

    public void setOnboardingCompleted(boolean completed) {
        prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETED, completed).apply();
    }

    public boolean isOnboardingCompleted() {
        return prefs.getBoolean(KEY_ONBOARDING_COMPLETED, true);
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false) && getAuthToken() != null;
    }

    @Override
    public void clear() {
        prefs.edit().clear().apply();
    }
}
