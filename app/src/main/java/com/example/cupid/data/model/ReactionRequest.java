package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Thân PUT /posts/{id}/reaction: LIKE, LOVE, HAHA, WOW, SAD hoặc ANGRY. */
public class ReactionRequest {

    @SerializedName("type")
    private final String type;

    public ReactionRequest(String type) {
        this.type = type;
    }

    public String getType() { return type; }
}
