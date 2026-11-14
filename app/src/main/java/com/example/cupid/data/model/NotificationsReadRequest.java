package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Thân POST /notifications/read: không có ids là đánh dấu tất cả. */
public class NotificationsReadRequest {

    @SerializedName("ids")
    private final List<String> ids;

    private NotificationsReadRequest(List<String> ids) {
        this.ids = ids;
    }

    public static NotificationsReadRequest all() {
        return new NotificationsReadRequest(null);
    }

    public static NotificationsReadRequest only(List<String> ids) {
        return new NotificationsReadRequest(ids);
    }
}
