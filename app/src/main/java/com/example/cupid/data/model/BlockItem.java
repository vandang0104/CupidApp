package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Một người trong GET /blocks. */
public class BlockItem {

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("user")
    private UserCard user;

    public String getCreatedAt() { return createdAt; }
    public UserCard getUser() { return user; }
}
