package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** POST /calls: gọi ai, gọi video hay gọi thoại. */
public class CreateCallRequest {

    @SerializedName("calleeId")
    private final String calleeId;
    @SerializedName("type")
    private final String type;

    public CreateCallRequest(String calleeId, String type) {
        this.calleeId = calleeId;
        this.type = type;
    }

    public String getCalleeId() { return calleeId; }
    public String getType() { return type; }
}
