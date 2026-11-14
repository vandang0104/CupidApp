package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Một dòng ở GET /matches. conversationId là null khi hai người chưa nhắn tin. */
public class MatchItem {

    @SerializedName("id")
    private String id;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("user")
    private UserCard user;

    @SerializedName("conversationId")
    private String conversationId;

    public String getId() { return id; }
    public String getCreatedAt() { return createdAt; }
    public UserCard getUser() { return user; }
    public String getConversationId() { return conversationId; }
}
