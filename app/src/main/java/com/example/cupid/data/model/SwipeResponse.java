package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Kết quả POST /swipes: matched = true thì có match.user để hiện "It's a match!". */
public class SwipeResponse {

    public static final String LIKE = "LIKE";
    public static final String PASS = "PASS";

    @SerializedName("matched")
    private boolean matched;
    @SerializedName("match")
    private MatchSummary match;

    public boolean isMatched() { return matched; }
    public MatchSummary getMatch() { return match; }

    public static class MatchSummary {
        @SerializedName("id")
        private String id;
        @SerializedName("createdAt")
        private String createdAt;
        @SerializedName("user")
        private UserCard user;

        public String getId() { return id; }
        public String getCreatedAt() { return createdAt; }
        public UserCard getUser() { return user; }
    }
}
