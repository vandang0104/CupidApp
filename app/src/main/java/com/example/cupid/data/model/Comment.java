package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Bình luận của một bài viết. */
public class Comment {

    @SerializedName("id")
    private String id;

    @SerializedName("postId")
    private String postId;

    @SerializedName("author")
    private UserCard author;

    @SerializedName("content")
    private String content;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() { return id; }
    public String getPostId() { return postId; }
    public UserCard getAuthor() { return author; }
    public String getContent() { return content; }
    public String getCreatedAt() { return createdAt; }
}
