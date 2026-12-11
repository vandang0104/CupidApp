package com.example.cupid.push;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Push cuộc gọi data-only: thời gian đổ chuông còn lại và chữ của thông báo. */
public class CallPushTest {

    private static final long NOW = Instant.parse("2026-12-11T13:00:00.000Z").toEpochMilli();

    @Test
    public void remainingRingTime() {
        assertEquals(12_000, CallPush.ringTimeoutMs("2026-12-11T13:00:12.000Z", NOW));
        assertEquals(29_500, CallPush.ringTimeoutMs("2026-12-11T13:00:29.500Z", NOW));
    }

    @Test
    public void neverMoreThanThirtySeconds() {
        // Đồng hồ máy chậm hơn server: không reng quá 30 giây.
        assertEquals(30_000, CallPush.ringTimeoutMs("2026-12-11T13:05:00.000Z", NOW));
    }

    @Test
    public void expiredMeansZero() {
        assertEquals(0, CallPush.ringTimeoutMs("2026-12-11T13:00:00.000Z", NOW));
        assertEquals(0, CallPush.ringTimeoutMs("2026-12-11T12:59:40.000Z", NOW));
    }

    @Test
    public void missingOrBadExpiryRingsFullTime() {
        assertEquals(30_000, CallPush.ringTimeoutMs(null, NOW));
        assertEquals(30_000, CallPush.ringTimeoutMs("", NOW));
        assertEquals(30_000, CallPush.ringTimeoutMs("không phải ngày", NOW));
    }

    @Test
    public void textFromNotificationOrData() {
        Map<String, String> data = new HashMap<>();
        data.put("title", "Hoàng Phúc");
        data.put("body", "");
        assertEquals("Tiêu đề", CallPush.text("Tiêu đề", data, "title"));
        assertEquals("Hoàng Phúc", CallPush.text(null, data, "title"));
        assertNull(CallPush.text(null, data, "body"));
        assertNull(CallPush.text(null, data, "callerName"));
    }

    @Test
    public void callOverTypes() {
        assertTrue(CallPush.isCallOver("MISSED_CALL"));
        assertTrue(CallPush.isCallOver("CALL_CANCELLED"));
        assertFalse(CallPush.isCallOver("INCOMING_CALL"));
        assertFalse(CallPush.isCallOver(null));
    }
}
