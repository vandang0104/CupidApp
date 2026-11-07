package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

public class VerifyPasswordOtpResponse {

    @SerializedName("token")
    private String token;

    public String getToken() {
        return token;
    }
}