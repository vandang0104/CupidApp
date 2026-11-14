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

    /** Đánh dấu đã đọc tại chỗ sau khi POST /notifications/read thành công. */
    public void setReadAt(String readAt) { this.readAt = readAt; }

    /** Khóa để mở đúng màn: data của server cộng id người gây ra thông báo (actorId như trong push). */
    public java.util.Map<String, String> routeData() {
        java.util.Map<String, String> route = new java.util.HashMap<>();
        if (data != null) {
            route.putAll(data);
        }
        route.put("type", type);
        if (actor != null && !route.containsKey("actorId")) {
            route.put("actorId", actor.getId());
        }
        return route;
    }
}
