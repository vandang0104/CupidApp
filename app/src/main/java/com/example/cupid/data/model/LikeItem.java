package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Một người đã Thích mình mà mình chưa vuốt (GET /likes/received). Thẻ người giống ở Khám phá. */
public class LikeItem {

    @SerializedName("likedAt")
    private String likedAt;
    @SerializedName("user")
    private DiscoverResponse.UserProfile user;

    public String getLikedAt() { return likedAt; }
    public DiscoverResponse.UserProfile getUser() { return user; }
}
