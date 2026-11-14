package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class DiscoverResponse {

    @SerializedName("preferences")
    private Preferences preferences;

    @SerializedName("items")
    private List<UserProfile> items;

    @SerializedName("hasMore")
    private boolean hasMore;

    public Preferences getPreferences() { return preferences; }
    public List<UserProfile> getItems() { return items; }
    public boolean isHasMore() { return hasMore; }

    /** Giá trị cho 2 chip "23–30 tuổi", "Trong 15 km". */
    public static class Preferences {
        @SerializedName("minAge")
        private int minAge;
        @SerializedName("maxAge")
        private int maxAge;
        @SerializedName("maxDistanceKm")
        private int maxDistanceKm;

        public int getMinAge() { return minAge; }
        public int getMaxAge() { return maxAge; }
        public int getMaxDistanceKm() { return maxDistanceKm; }
    }

    /** Thẻ ở Khám phá: UserCard thêm khoảng cách (null khi một bên chưa có vị trí) và điểm tương hợp. */
    public static class UserProfile extends UserCard {
        @SerializedName("distanceKm")
        private Double distanceKm;
        @SerializedName("compatibility")
        private int compatibility;

        public Double getDistanceKm() { return distanceKm; }
        public int getCompatibility() { return compatibility; }
    }
}
