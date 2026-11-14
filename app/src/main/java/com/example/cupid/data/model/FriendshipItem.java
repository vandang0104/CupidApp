package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Kết quả gửi / chấp nhận lời mời: status PENDING hoặc ACCEPTED. */
public class FriendshipItem {

    @SerializedName("id")
    private String id;

    @SerializedName("status")
    private String status;

    @SerializedName("requesterId")
    private String requesterId;

    @SerializedName("user")
    private UserCard user;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("acceptedAt")
    private String acceptedAt;

    public String getId() { return id; }
    public String getStatus() { return status; }
    public String getRequesterId() { return requesterId; }
    public UserCard getUser() { return user; }
    public String getCreatedAt() { return createdAt; }
    public String getAcceptedAt() { return acceptedAt; }
}
