package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
    @SerializedName("accessToken") // Đổi theo đúng tên field token trên Swagger
    private String accessToken;

    @SerializedName("refreshToken")
    private String refreshToken;

    @SerializedName("accessTokenExpiresIn")
    private  long accessTokenExpiresIn;

    @SerializedName("onboardingCompleted")
    private boolean onboardingCompleted;

    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public long getAccessTokenExpiresIn() { return accessTokenExpiresIn; }
    public boolean isOnboardingCompleted() { return onboardingCompleted; }
}
