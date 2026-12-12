package com.example.cupid.ui.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * Tải thêm theo limit/offset trên một danh sách server có thể đổi giữa hai lần tải
 * (vừa vuốt xong người ta biến khỏi Khám phá, có thông báo mới chèn lên đầu, bình luận bị xóa...).
 * <p>
 * Lấy chồng lên vài mục cuối đã có ({@link #OVERLAP}) rồi bỏ mục trùng id: danh sách co lại tối đa
 * {@code OVERLAP} mục thì không bị sót, danh sách dài ra thì không bị hiện hai lần.
 * Không phụ thuộc Android để test được.
 */
public final class OffsetPaging {

    /** Số mục cuối đã có được lấy lại ở trang sau. */
    public static final int OVERLAP = 3;

    private OffsetPaging() {
    }

    /** Lấy thêm {@link #OVERLAP} mục để trang sau vẫn đủ {@code pageSize} mục mới. */
    public static int limit(int pageSize) {
        return pageSize + OVERLAP;
    }

    /** Vị trí trang kế tiếp khi đã có {@code loaded} mục đang còn trong danh sách server. */
    public static int offset(int loaded) {
        return Math.max(0, loaded - OVERLAP);
    }

    /** Nối các mục chưa có vào {@code target} (so theo id), giữ thứ tự server. Trả về số mục đã nối. */
    public static <T> int appendNew(@NonNull List<T> target, @Nullable List<T> page,
                                    @NonNull Function<T, String> idOf) {
        if (page == null || page.isEmpty()) {
            return 0;
        }
        Set<String> seen = new HashSet<>();
        for (T item : target) {
            seen.add(idOf.apply(item));
        }
        int added = 0;
        for (T item : page) {
            if (item != null && seen.add(idOf.apply(item))) {
                target.add(item);
                added++;
            }
        }
        return added;
    }
}
