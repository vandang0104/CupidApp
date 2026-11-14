package com.example.cupid.ui.common;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.TimeZone;

public class TimeFormatTest {

    private static final TimeZone VN = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
    // 2026-11-16 10:00:00 giờ VN
    private static final long NOW = TimeFormat.parse("2026-11-16T03:00:00.000Z").getTime();

    @Test
    public void ago() {
        assertEquals("Vừa xong", TimeFormat.ago("2026-11-16T02:59:30.000Z", NOW, VN));
        assertEquals("5 phút trước", TimeFormat.ago("2026-11-16T02:55:00.000Z", NOW, VN));
        assertEquals("3 giờ trước", TimeFormat.ago("2026-11-16T00:00:00.000Z", NOW, VN));
        assertEquals("Hôm qua", TimeFormat.ago("2026-11-15T01:00:00.000Z", NOW, VN));
        assertEquals("3 ngày trước", TimeFormat.ago("2026-11-13T03:00:00.000Z", NOW, VN));
        assertEquals("01/11", TimeFormat.ago("2026-11-01T03:00:00.000Z", NOW, VN));
        assertEquals("", TimeFormat.ago(null, NOW, VN));
    }

    /** Ghép giữa câu: "Hoạt động vừa xong", "kết bạn hôm qua". */
    @Test
    public void agoInSentence() {
        assertEquals("vừa xong", TimeFormat.agoInSentence("2026-11-16T02:59:30.000Z", NOW, VN));
        assertEquals("hôm qua", TimeFormat.agoInSentence("2026-11-15T01:00:00.000Z", NOW, VN));
        assertEquals("5 phút trước", TimeFormat.agoInSentence("2026-11-16T02:55:00.000Z", NOW, VN));
        assertEquals("", TimeFormat.agoInSentence(null, NOW, VN));
    }

    @Test
    public void clock() {
        assertEquals("09:41", TimeFormat.clock("2026-11-16T02:41:00.000Z", NOW, VN));
        assertEquals("15/11 20:00", TimeFormat.clock("2026-11-15T13:00:00.000Z", NOW, VN));
        assertEquals("09:41", TimeFormat.clock("2026-11-16T02:41:00Z", NOW, VN));
    }
}
