package com.example.cupid.ui.common;

import androidx.annotation.Nullable;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Đổi thời gian ISO UTC của server ("2026-11-16T09:12:00.000Z") sang chữ theo giờ máy. */
public final class TimeFormat {

    private static final long MINUTE = 60_000L;
    private static final long HOUR = 60 * MINUTE;
    private static final long DAY = 24 * HOUR;

    private TimeFormat() {
    }

    @Nullable
    public static Date parse(@Nullable String iso) {
        if (iso == null) {
            return null;
        }
        SimpleDateFormat format = new SimpleDateFormat(
                iso.contains(".") ? "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'" : "yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            return format.parse(iso);
        } catch (ParseException e) {
            return null;
        }
    }

    /** Thời điểm hiện tại theo cùng dạng của server, để đánh dấu đã đọc tại chỗ. */
    public static String nowIso() {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date());
    }

    /** "Vừa xong", "5 phút trước", "3 giờ trước", "Hôm qua", "4 ngày trước", rồi "12/11". */
    public static String ago(@Nullable String iso, long nowMillis, TimeZone zone) {
        Date date = parse(iso);
        if (date == null) {
            return "";
        }
        long diff = Math.max(0, nowMillis - date.getTime());
        if (diff < MINUTE) return "Vừa xong";
        if (diff < HOUR) return (diff / MINUTE) + " phút trước";
        if (diff < DAY) return (diff / HOUR) + " giờ trước";
        if (isYesterday(date.getTime(), nowMillis, zone)) return "Hôm qua";
        if (diff < 7 * DAY) return (diff / DAY) + " ngày trước";
        return pattern("dd/MM", zone).format(date);
    }

    public static String ago(@Nullable String iso) {
        return ago(iso, System.currentTimeMillis(), TimeZone.getDefault());
    }

    /** Như {@link #ago} nhưng viết thường chữ đầu để đặt giữa câu: "Hoạt động vừa xong". */
    public static String agoInSentence(@Nullable String iso, long nowMillis, TimeZone zone) {
        String text = ago(iso, nowMillis, zone);
        return text.isEmpty() ? text : text.substring(0, 1).toLowerCase(new Locale("vi")) + text.substring(1);
    }

    public static String agoInSentence(@Nullable String iso) {
        return agoInSentence(iso, System.currentTimeMillis(), TimeZone.getDefault());
    }

    /** Giờ trong ngày cho tin nhắn ("09:41"); khác ngày thì kèm ngày ("12/11 09:41"). */
    public static String clock(@Nullable String iso, long nowMillis, TimeZone zone) {
        Date date = parse(iso);
        if (date == null) {
            return "";
        }
        boolean sameDay = pattern("yyyyMMdd", zone).format(date)
                .equals(pattern("yyyyMMdd", zone).format(new Date(nowMillis)));
        return pattern(sameDay ? "HH:mm" : "dd/MM HH:mm", zone).format(date);
    }

    public static String clock(@Nullable String iso) {
        return clock(iso, System.currentTimeMillis(), TimeZone.getDefault());
    }

    private static boolean isYesterday(long time, long now, TimeZone zone) {
        Calendar day = Calendar.getInstance(zone);
        day.setTimeInMillis(now);
        day.add(Calendar.DAY_OF_YEAR, -1);
        Calendar target = Calendar.getInstance(zone);
        target.setTimeInMillis(time);
        return day.get(Calendar.YEAR) == target.get(Calendar.YEAR)
                && day.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR);
    }

    private static SimpleDateFormat pattern(String pattern, TimeZone zone) {
        SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.ROOT);
        format.setTimeZone(zone);
        return format;
    }
}
