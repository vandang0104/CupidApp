package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Lời mời kết bạn: id chính là friendshipId. */
public class FriendRequestItem {

    @SerializedName("id")
    private String id;

    @SerializedName("requesterId")
    private String requesterId;

    @SerializedName("user")
    private UserCard user;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() { return id; }
    public String getRequesterId() { return requesterId; }
    public UserCard getUser() { return user; }
    public String getCreatedAt() { return createdAt; }
}
