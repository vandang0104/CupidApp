package com.example.cupid.ui.home;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CardSwipeTest {

    private static final float WIDTH = 1000f;
    private static final float FLING = 2000f;

    @Test
    public void keoDuXaThiBayTheoChieuKeo() {
        assertEquals(1, CardSwipe.direction(300f, WIDTH, 0f, FLING));
        assertEquals(-1, CardSwipe.direction(-450f, WIDTH, 0f, FLING));
    }

    @Test
    public void keoNganMaKhongHatThiBatVe() {
        assertEquals(0, CardSwipe.direction(299f, WIDTH, 0f, FLING));
        assertEquals(0, CardSwipe.direction(-120f, WIDTH, 500f, FLING));
        assertEquals(0, CardSwipe.direction(0f, WIDTH, 5000f, FLING));
    }

    @Test
    public void hatNhanhCungChieuThiBayDuKeoNgan() {
        assertEquals(1, CardSwipe.direction(80f, WIDTH, 2500f, FLING));
        assertEquals(-1, CardSwipe.direction(-80f, WIDTH, -2500f, FLING));
    }

    @Test
    public void hatNguocChieuKeoThiKhongBay() {
        assertEquals(0, CardSwipe.direction(80f, WIDTH, -2500f, FLING));
    }

    @Test
    public void theChuaDoDuocKichThuocThiKhongLamGi() {
        assertEquals(0, CardSwipe.direction(500f, 0f, 0f, FLING));
        assertEquals(0f, CardSwipe.rotation(500f, 0f), 0f);
        assertEquals(0f, CardSwipe.stampAlpha(500f, 0f), 0f);
    }

    @Test
    public void nghiengTheoNgonTayCoGioiHan() {
        assertEquals(6f, CardSwipe.rotation(500f, WIDTH), 0.001f);
        assertEquals(-12f, CardSwipe.rotation(-3000f, WIDTH), 0.001f);
    }

    @Test
    public void nhanRoDanToiNguong() {
        assertEquals(0.5f, CardSwipe.stampAlpha(150f, WIDTH), 0.001f);
        assertEquals(1f, CardSwipe.stampAlpha(-900f, WIDTH), 0.001f);
    }
}
