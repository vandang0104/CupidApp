package com.example.cupid.ui.likes;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.model.LikeItem;
import com.example.cupid.data.model.Page;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Danh sách "Đã thích bạn": các trang của GET /likes/received, bỏ người vừa Thích lại / Bỏ qua.
 * Không phụ thuộc Android để test được.
 */
public final class ReceivedLikes {

    private final List<LikeItem> items = new ArrayList<>();
    private boolean hasMore;
    private int total;

    /** Trang đầu: thay cả danh sách. */
    public void replace(@Nullable Page<LikeItem> page) {
        items.clear();
        hasMore = false;
        total = 0;
        append(page);
    }

    /** Trang tiếp theo: nối vào, bỏ người đã có (danh sách có thể đổi giữa hai lần tải). */
    public void append(@Nullable Page<LikeItem> page) {
        if (page == null) {
            return;
        }
        for (LikeItem item : page.getItems()) {
            if (item != null && item.getUser() != null && indexOf(item.getUser().getId()) < 0) {
                items.add(item);
            }
        }
        hasMore = page.isHasMore();
        Integer serverTotal = page.getTotal();
        total = Math.max(serverTotal == null ? 0 : serverTotal, items.size());
    }

    /** Đã Thích lại / Bỏ qua người này (hoặc người đó không còn): bỏ khỏi danh sách, giảm số đếm. */
    public boolean remove(@NonNull String userId) {
        int index = indexOf(userId);
        if (index < 0) {
            return false;
        }
        items.remove(index);
        total = Math.max(items.size(), total - 1);
        return true;
    }

    /**
     * Vị trí tải trang tiếp. Người đã vuốt cũng biến khỏi danh sách ở server, nên vị trí tiếp theo chính là số
     * người còn lại đang hiện.
     */
    public int nextOffset() {
        return items.size();
    }

    @NonNull
    public List<LikeItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public boolean hasMore() {
        return hasMore;
    }

    public int getTotal() {
        return total;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    /**
     * Thích lại / Bỏ qua bị từ chối vì đã vuốt người này rồi (ở Khám phá hay máy khác) hoặc người đó không còn:
     * bỏ thẻ đi thay vì báo lỗi.
     */
    public static boolean dropsCard(int status, @Nullable String code) {
        return status == 404 || "ALREADY_SWIPED".equals(code) || "USER_NOT_FOUND".equals(code);
    }

    private int indexOf(@Nullable String userId) {
        if (userId == null) {
            return -1;
        }
        for (int i = 0; i < items.size(); i++) {
            if (userId.equals(items.get(i).getUser().getId())) {
                return i;
            }
        }
        return -1;
    }
}
