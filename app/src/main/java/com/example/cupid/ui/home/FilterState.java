package com.example.cupid.ui.home;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.model.InterestModel;
import com.example.cupid.data.model.PreferencesModel;

import java.util.ArrayList;
import java.util.List;

/** Bộ lọc đang chỉnh ở 5.1 Bộ lọc. Khoảng giá trị theo thiết kế; API cho phép rộng hơn nên phải kẹp lại. */
public final class FilterState {

    static final int AGE_FROM = 18;
    static final int AGE_TO = 60;
    static final int HEIGHT_FROM = 140;
    static final int HEIGHT_TO = 200;
    static final int DISTANCE_FROM = 1;
    static final int DISTANCE_TO = 50;

    private static final int DEFAULT_AGE_MIN = 23;
    private static final int DEFAULT_AGE_MAX = 30;
    private static final int DEFAULT_AGE_SPREAD = 5;
    private static final int DEFAULT_DISTANCE_KM = 15;

    /** Tăng mỗi lần lưu bộ lọc, để Khám phá biết phải tải lại từ đầu. */
    private static int version;

    int ageMin = DEFAULT_AGE_MIN;
    int ageMax = DEFAULT_AGE_MAX;
    /**
     * Cả khoảng 140–200 nghĩa là không lọc chiều cao: phải gửi null lên API, vì gửi 140 và 200 sẽ
     * ẩn những người chưa nhập chiều cao.
     */
    int heightMin = HEIGHT_FROM;
    int heightMax = HEIGHT_TO;
    int distanceKm = DEFAULT_DISTANCE_KM;
    final List<String> interests = new ArrayList<>();
    /** Màn hình không có ô này, nhưng PUT bắt buộc gửi lại giá trị đang lưu. */
    final ArrayList<String> interestedIn = new ArrayList<>();
    /** Đã đọc được bộ lọc từ server; chưa đọc được thì không có gì an toàn để lưu đè. */
    boolean loaded;

    static int version() {
        return version;
    }

    /** Gọi khi bộ lọc hoặc hồ sơ đổi, vì cả hai đều quyết định ai hiện ra ở Khám phá và theo thứ tự nào. */
    public static void markChanged() {
        version++;
    }

    public static void clear() {
        version++;
    }

    /** Về mặc định của backend: quanh tuổi của tôi ±5, 15 km, không lọc chiều cao và sở thích. */
    void resetToDefaults(@Nullable Integer myAge) {
        ageMin = myAge == null ? DEFAULT_AGE_MIN : clamp(myAge - DEFAULT_AGE_SPREAD, AGE_FROM, AGE_TO);
        ageMax = myAge == null ? DEFAULT_AGE_MAX : clamp(myAge + DEFAULT_AGE_SPREAD, AGE_FROM, AGE_TO);
        heightMin = HEIGHT_FROM;
        heightMax = HEIGHT_TO;
        distanceKm = DEFAULT_DISTANCE_KM;
        interests.clear();
    }

    void applyServer(@NonNull PreferencesModel server) {
        ageMin = clamp(server.getMinAge(), AGE_FROM, AGE_TO);
        ageMax = clamp(server.getMaxAge(), ageMin, AGE_TO);
        heightMin = server.getMinHeightCm() == null ? HEIGHT_FROM
                : clamp(server.getMinHeightCm(), HEIGHT_FROM, HEIGHT_TO);
        heightMax = server.getMaxHeightCm() == null ? HEIGHT_TO
                : clamp(server.getMaxHeightCm(), heightMin, HEIGHT_TO);
        distanceKm = clamp(server.getMaxDistanceKm(), DISTANCE_FROM, DISTANCE_TO);
        interests.clear();
        if (server.getInterests() != null) {
            for (InterestModel interest : server.getInterests()) {
                interests.add(interest.getName());
            }
        }
        interestedIn.clear();
        if (server.getInterestedIn() != null) {
            interestedIn.addAll(server.getInterestedIn());
        }
        loaded = true;
    }

    @Nullable
    Integer minHeightForApi() {
        return heightMin == HEIGHT_FROM && heightMax == HEIGHT_TO ? null : Integer.valueOf(heightMin);
    }

    @Nullable
    Integer maxHeightForApi() {
        return heightMin == HEIGHT_FROM && heightMax == HEIGHT_TO ? null : Integer.valueOf(heightMax);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    void writeTo(Bundle bundle) {
        bundle.putInt("ageMin", ageMin);
        bundle.putInt("ageMax", ageMax);
        bundle.putInt("heightMin", heightMin);
        bundle.putInt("heightMax", heightMax);
        bundle.putInt("distanceKm", distanceKm);
        bundle.putStringArrayList("interests", new ArrayList<>(interests));
        bundle.putStringArrayList("interestedIn", interestedIn);
        bundle.putBoolean("loaded", loaded);
    }

    static FilterState readFrom(Bundle bundle) {
        FilterState state = new FilterState();
        state.ageMin = bundle.getInt("ageMin");
        state.ageMax = bundle.getInt("ageMax");
        state.heightMin = bundle.getInt("heightMin");
        state.heightMax = bundle.getInt("heightMax");
        state.distanceKm = bundle.getInt("distanceKm");
        ArrayList<String> savedInterests = bundle.getStringArrayList("interests");
        if (savedInterests != null) {
            state.interests.addAll(savedInterests);
        }
        ArrayList<String> savedInterestedIn = bundle.getStringArrayList("interestedIn");
        if (savedInterestedIn != null) {
            state.interestedIn.addAll(savedInterestedIn);
        }
        state.loaded = bundle.getBoolean("loaded");
        return state;
    }
}
