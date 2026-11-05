package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;
public class RegisterRequest {
    @SerializedName("registrationToken")
    private String registrationToken;

    @SerializedName("fullName")
    private String fullName;

    @SerializedName("password")
    private String password;

    public RegisterRequest(String registrationToken, String fullName, String password) {
        this.registrationToken = registrationToken;
        this.fullName = fullName;
        this.password = password;
    }
}