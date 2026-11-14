package com.example.cupid.data.model;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Thẻ một người, dùng chung cho match, chat, chặn, bạn bè, bài viết. age và gender có thể null ở
 * GET /users/{id} khi người đó chưa xong hồ sơ.
 */
public class UserCard {

    @SerializedName("id")
    private String id;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("age")
    private Integer age;
    @SerializedName("gender")
    private String gender;
    @SerializedName("bio")
    private String bio;
    @SerializedName("heightCm")
    private Integer heightCm;
    @SerializedName("city")
    private City city;
    @SerializedName("photos")
    private List<Photo> photos;
    @SerializedName("interests")
    private List<InterestModel> interests;

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    @Nullable public Integer getAge() { return age; }
    public String getGender() { return gender; }
    public String getBio() { return bio; }
    public Integer getHeightCm() { return heightCm; }
    public City getCity() { return city; }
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

    @Nullable
    public String getCityName() {
        return city == null ? null : city.getName();
    }

    /** Tên sở thích trùng với của tôi (isCommon). */
    public List<String> getCommonInterestNames() {
        List<String> names = new ArrayList<>();
        if (interests != null) {
            for (InterestModel interest : interests) {
                if (interest.isCommon()) {
                    names.add(interest.getName());
                }
            }
        }
        return names;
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
