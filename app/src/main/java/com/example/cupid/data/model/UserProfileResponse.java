package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class UserProfileResponse {
    @SerializedName("id")
    private String id;

    @SerializedName("email")
    private String email;

    @SerializedName("username")
    private String username;

    @SerializedName("displayName")
    private String displayName;

    @SerializedName("birthDate")
    private String birthDate;

    @SerializedName("age")
    private Integer age;

    @SerializedName("gender")
    private String gender;

    @SerializedName("bio")
    private String bio;

    @SerializedName("heightCm")
    private Integer heightCm;

    @SerializedName("city")
    private CityDto city;

    @SerializedName("location")
    private LocationDto location;

    @SerializedName("photos")
    private List<UserPhotoDto> photos;

    @SerializedName("interests")
    private List<InterestDto> interests;

    @SerializedName("onboardingCompleted")
    private Boolean onboardingCompleted;

    // Getters
    public String getId() { return id; }
    public String getEmail() { return email; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getBirthDate() { return birthDate; }
    public Integer getAge() { return age; }
    public String getGender() { return gender; }
    public String getBio() { return bio; }
    public Integer getHeightCm() { return heightCm; }
    public CityDto getCity() { return city; }
    public LocationDto getLocation() { return location; }
    public List<UserPhotoDto> getPhotos() { return photos; }
    public List<InterestDto> getInterests() { return interests; }
    public Boolean getOnboardingCompleted() { return onboardingCompleted; }

    /** Ảnh đại diện: ảnh chính, không có thì ảnh đầu tiên. */
    @androidx.annotation.Nullable
    public String getMainPhotoUrl() {
        if (photos == null || photos.isEmpty()) {
            return null;
        }
        for (UserPhotoDto photo : photos) {
            if (photo.isMain()) {
                return photo.getUrl();
            }
        }
        return photos.get(0).getUrl();
    }

    public static class CityDto {
        @SerializedName("id")
        private int id;

        @SerializedName("name")
        private String name;

        public int getId() { return id; }
        public String getName() { return name; }
    }

    public static class LocationDto {
        @SerializedName("latitude")
        private double latitude;

        @SerializedName("longitude")
        private double longitude;

        public double getLatitude() { return latitude; }
        public double getLongitude() { return longitude; }
    }

    public static class UserPhotoDto {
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

    public static class InterestDto {
        @SerializedName("id")
        private int id;

        @SerializedName("name")
        private String name;

        @SerializedName("icon")
        private String icon;

        public int getId() { return id; }
        public String getName() { return name; }
        public String getIcon() { return icon; }
    }
}