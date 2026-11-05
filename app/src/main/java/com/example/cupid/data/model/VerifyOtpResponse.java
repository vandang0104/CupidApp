package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

public class VerifyOtpResponse {

    @SerializedName("token")
    private String token;

    public String getRegistrationToken() {
        return token;
    }
}
