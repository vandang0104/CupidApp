package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Một dòng ở màn Thông báo. data chứa id để mở đúng màn (matchId, friendshipId, postId...). */
public class NotificationItem {

    @SerializedName("id")
    private String id;

    @SerializedName("type")
    private String type;

    @SerializedName("data")
    private java.util.Map<String, String> data;

    @SerializedName("actor")
    private UserCard actor;

    @SerializedName("readAt")
    private String readAt;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() { return id; }
    public String getType() { return type; }
    public java.util.Map<String, String> getData() { return data; }
    public UserCard getActor() { return actor; }
    public String getReadAt() { return readAt; }
    public String getCreatedAt() { return createdAt; }
}
