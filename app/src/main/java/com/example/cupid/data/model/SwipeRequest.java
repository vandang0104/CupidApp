package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Thân POST /swipes: action là LIKE hoặc PASS. */
public class SwipeRequest {

    @SerializedName("targetId")
    private final String targetId;

    @SerializedName("action")
    private final String action;

    public SwipeRequest(String targetId, String action) {
        this.targetId = targetId;
        this.action = action;
    }

    public String getTargetId() { return targetId; }
    public String getAction() { return action; }
}
