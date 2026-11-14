package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Một người bạn ở GET /friends. */
public class FriendItem {

    @SerializedName("friendshipId")
    private String friendshipId;

    @SerializedName("user")
    private UserCard user;

    @SerializedName("since")
    private String since;

    public String getFriendshipId() { return friendshipId; }
    public UserCard getUser() { return user; }
    public String getSince() { return since; }
}
