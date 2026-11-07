package com.example.cupid.data.model;

import androidx.annotation.Nullable;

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

    public static class UserProfile {
        @SerializedName("id")
        private String id;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("age")
        private int age;
        @SerializedName("gender")
        private String gender;
        @SerializedName("bio")
        private String bio;
        @SerializedName("heightCm")
        private Integer heightCm;
        @SerializedName("city")
        private City city;
        // null khi một trong hai người chưa có vị trí.
        @SerializedName("distanceKm")
        private Double distanceKm;
        @SerializedName("compatibility")
        private int compatibility;
        @SerializedName("photos")
        private List<Photo> photos;
        @SerializedName("interests")
        private List<InterestModel> interests;

        public String getId() { return id; }
        public String getDisplayName() { return displayName; }
        public int getAge() { return age; }
        public String getGender() { return gender; }
        public String getBio() { return bio; }
        public Integer getHeightCm() { return heightCm; }
        public City getCity() { return city; }
        public Double getDistanceKm() { return distanceKm; }
        public int getCompatibility() { return compatibility; }
        public List<Photo> getPhotos() { return photos; }
        public List<InterestModel> getInterests() { return interests; }

        /** URL ảnh chính, nếu người này có ảnh. */
        @Nullable
        public String getMainPhotoUrl() {
            if (photos == null || photos.isEmpty()) {
                return null;
            }
            for (Photo photo : photos) {
                if (photo.isMain()) {
                    return photo.getUrl();
                }
            }
            return photos.get(0).getUrl();
        }

        public static class City {
            @SerializedName("id")
            private int id;
            @SerializedName("name")
            private String name;

            public int getId() { return id; }
            public String getName() { return name; }
        }

        public static class Photo {
            @SerializedName("id")
            private String id;
            @SerializedName("url")
            private String url;
            @SerializedName("position")
            private int position;
            @SerializedName("isMain")
            private boolean isMain;

            public String getId() { return id; }
            public String getUrl() { return url; }
            public int getPosition() { return position; }
            public boolean isMain() { return isMain; }
        }
    }
}
