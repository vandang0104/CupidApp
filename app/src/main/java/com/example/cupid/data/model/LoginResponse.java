package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** AuthResponse (đăng nhập, đăng ký) và TokenPair (refresh, đổi mật khẩu; không có user). */
public class LoginResponse {

    @SerializedName("user")
    private User user;

    @SerializedName("accessToken")
    private String accessToken;

    @SerializedName("refreshToken")
    private String refreshToken;

    @SerializedName("accessTokenExpiresIn")
    private long accessTokenExpiresIn;

    @SerializedName("onboardingCompleted")
    private boolean onboardingCompleted;

    public User getUser() { return user; }
    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public long getAccessTokenExpiresIn() { return accessTokenExpiresIn; }
    public boolean isOnboardingCompleted() { return onboardingCompleted; }

    public static class User {
        @SerializedName("id")
        private String id;
        @SerializedName("email")
        private String email;
        @SerializedName("username")
        private String username;
        @SerializedName("displayName")
        private String displayName;

        public String getId() { return id; }
        public String getEmail() { return email; }
        public String getUsername() { return username; }
        public String getDisplayName() { return displayName; }
    }
}
