package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Số thông báo chưa đọc sau khi đánh dấu. */
public class UnreadCount {

    @SerializedName("unreadCount")
    private int unreadCount;

    public int getUnreadCount() { return unreadCount; }
}
