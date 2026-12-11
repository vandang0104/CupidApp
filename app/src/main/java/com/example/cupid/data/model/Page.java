package com.example.cupid.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Một trang danh sách: { items, hasMore } (offset), thêm nextCursor với tin nhắn và feed (con trỏ),
 * thêm unreadCount với thông báo, thêm total với "Đã thích bạn".
 */
public class Page<T> {

    @SerializedName("items")
    private List<T> items;
    @SerializedName("hasMore")
    private boolean hasMore;
    @SerializedName("nextCursor")
    private String nextCursor;
    @SerializedName("unreadCount")
    private Integer unreadCount;
    @SerializedName("total")
    private Integer total;

    public List<T> getItems() { return items == null ? new ArrayList<>() : items; }
    public boolean isHasMore() { return hasMore; }
    @Nullable public String getNextCursor() { return nextCursor; }
    @Nullable public Integer getUnreadCount() { return unreadCount; }
    /** Tổng số mục (chỉ danh sách "Đã thích bạn" có, để hiện số đếm). */
    @Nullable public Integer getTotal() { return total; }
}
