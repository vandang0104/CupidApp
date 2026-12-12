package com.example.cupid.ui.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Tải thêm trên danh sách đổi giữa hai lần tải. "Server" ở đây là một List, trang = subList(offset, offset + limit)
 * giống LIMIT/OFFSET trong SQL.
 */
public class OffsetPagingTest {

    private static final Function<String, String> ID = s -> s;

    private static List<String> range(int from, int toInclusive) {
        List<String> out = new ArrayList<>();
        for (int i = from; i <= toInclusive; i++) {
            out.add("u" + i);
        }
        return out;
    }

    private static List<String> page(List<String> server, int limit, int offset) {
        int from = Math.min(offset, server.size());
        return new ArrayList<>(server.subList(from, Math.min(server.size(), from + limit)));
    }

    @Test
    public void offsetVaLimitChongLen() {
        assertEquals(0, OffsetPaging.offset(0));
        assertEquals(0, OffsetPaging.offset(2));
        assertEquals(7, OffsetPaging.offset(10));
        assertEquals(13, OffsetPaging.limit(10));
    }

    @Test
    public void appendNewBoTrungVaGiuThuTu() {
        List<String> target = new ArrayList<>(Arrays.asList("a", "b"));
        int added = OffsetPaging.appendNew(target, Arrays.asList("b", "c", null, "c", "d"), ID);
        assertEquals(2, added);
        assertEquals(Arrays.asList("a", "b", "c", "d"), target);
        assertEquals(0, OffsetPaging.appendNew(target, null, ID));
    }

    /** Khám phá: vuốt 8/10 người (server bỏ họ khỏi danh sách) rồi tải trang 2: không sót ai. */
    @Test
    public void khamPhaVuotXongTaiTiepKhongSot() {
        List<String> server = range(1, 30);
        List<String> cards = new ArrayList<>(page(server, 10, 0));
        int current = 8; // đã vuốt u1..u8, đang xem u9
        server.removeAll(range(1, 8));

        // Cách cũ: offset += PAGE_SIZE = 10 → bắt đầu từ u19, sót u11..u18.
        assertEquals("u19", page(server, 10, 10).get(0));

        int offset = OffsetPaging.offset(cards.size() - current);
        OffsetPaging.appendNew(cards, page(server, OffsetPaging.limit(10), offset), ID);
        assertEquals(range(1, 21), cards);
    }

    /** Khám phá: lượt vuốt chưa tới server lúc tải trang (server còn giữ người đó): trùng thì bỏ, không hiện lại. */
    @Test
    public void khamPhaLuotVuotChuaToiServerKhongHienLai() {
        List<String> server = range(1, 30);
        List<String> cards = new ArrayList<>(page(server, 10, 0));
        int current = 8;
        server.removeAll(range(1, 7)); // u8 vừa vuốt, request còn đang bay

        int offset = OffsetPaging.offset(cards.size() - current);
        OffsetPaging.appendNew(cards, page(server, OffsetPaging.limit(10), offset), ID);
        assertEquals(range(1, 20), cards);
    }

    /** Thông báo (mới nhất trước): có 2 thông báo mới giữa hai lần tải: trang 2 không lặp cái đã thấy. */
    @Test
    public void thongBaoMoiChenDauKhongLap() {
        List<String> server = new ArrayList<>();
        for (int i = 40; i >= 1; i--) {
            server.add("n" + i);
        }
        List<String> items = new ArrayList<>(page(server, 20, 0)); // n40..n21
        server.add(0, "n41");
        server.add(0, "n42");

        OffsetPaging.appendNew(items, page(server, OffsetPaging.limit(20), OffsetPaging.offset(items.size())), ID);
        List<String> expected = new ArrayList<>();
        for (int i = 40; i >= 3; i--) { // trang 2 lấy 23 cái từ vị trí 17: n25..n3, chưa tới n2, n1
            expected.add("n" + i);
        }
        assertEquals(expected, items);
    }

    /** Bình luận (cũ nhất trước): 2 bình luận phía trên bị xóa: trang 2 không sót. */
    @Test
    public void binhLuanBiXoaPhiaTrenKhongSot() {
        List<String> server = range(1, 40);
        List<String> comments = new ArrayList<>(page(server, 20, 0)); // u1..u20
        server.remove("u3");
        server.remove("u5");

        OffsetPaging.appendNew(comments, page(server, OffsetPaging.limit(20), OffsetPaging.offset(comments.size())), ID);
        assertEquals(range(1, 40), comments);
    }
}
