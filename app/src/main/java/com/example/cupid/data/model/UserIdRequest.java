package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Thân request chỉ có userId: mở hội thoại, chặn, gửi lời mời kết bạn. */
public class UserIdRequest {

    @SerializedName("userId")
    private final String userId;

    public UserIdRequest(String userId) {
        this.userId = userId;
    }

    public String getUserId() { return userId; }
}
