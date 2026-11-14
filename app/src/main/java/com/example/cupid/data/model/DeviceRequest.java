package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Thân POST /me/devices: FCM token của máy này. */
public class DeviceRequest {

    @SerializedName("token")
    private final String token;

    public DeviceRequest(String token) {
        this.token = token;
    }

    public String getToken() { return token; }
}
