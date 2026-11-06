package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class DiscoverResponse {

    @SerializedName("items")
    private List<UserProfile> items;

    @SerializedName("hasMore")
    private boolean hasMore;

    public List<UserProfile> getItems() {
        return items;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public static class UserProfile {
        @SerializedName("id")
        private String id;

        @SerializedName("displayName")
        private String displayName;

        @SerializedName("age")
        private int age;

        @SerializedName("bio")
        private String bio;

        @SerializedName("distanceKm")
        private double distanceKm;

        @SerializedName("compatibility")
        private int compatibility;

        @SerializedName("photos")
        private List<Photo> photos;

        @SerializedName("interests")
        private List<InterestModel> interests;

        public String getId() {
            return id;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getAge() {
            return age;
        }

        public String getBio() {
            return bio;
        }

        public double getDistanceKm() {
            return distanceKm;
        }

        public int getCompatibility() {
            return compatibility;
        }

        public List<Photo> getPhotos() {
            return photos;
        }

        public List<InterestModel> getInterests() {
            return interests;
        }

        public static class Photo {
            @SerializedName("url")
            private String url;

            @SerializedName("isMain")
            private boolean isMain;

            public String getUrl() {
                return url;
            }

            public boolean isMain() {
                return isMain;
            }
        }
    }
}