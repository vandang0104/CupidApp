package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Thân POST /posts/{id}/comments. */
public class CommentRequest {

    @SerializedName("content")
    private final String content;

    public CommentRequest(String content) {
        this.content = content;
    }

    public String getContent() { return content; }
}
