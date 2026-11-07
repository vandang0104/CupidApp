package com.example.cupid.ui.profile;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.cupid.R;
import com.example.cupid.data.model.UserProfileResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Bản nháp của 10.1 Chỉnh sửa hồ sơ, dựng từ GET /me và chỉ gửi đi khi bấm "Lưu thay đổi". */
final class ProfileState {

    static final int MAX_PHOTOS = 6;

    static final String GENDER_FEMALE = "FEMALE";
    static final String GENDER_MALE = "MALE";
    static final String GENDER_OTHER = "OTHER";

    String name = "";
    String username = "";
    int birthYear;
    int birthMonth;
    int birthDay;
    @Nullable
    String gender;
    @Nullable
    Integer cityId;
    @Nullable
    String cityName;
    @Nullable
    Integer heightCm;
    String about = "";
    final ArrayList<String> interests = new ArrayList<>();
    final List<Photo> photos = new ArrayList<>();

    private ProfileState() {
    }

    @NonNull
    static ProfileState from(@NonNull UserProfileResponse me) {
        ProfileState state = new ProfileState();
        state.name = orEmpty(me.getDisplayName());
        state.username = orEmpty(me.getUsername());
        String birthDate = me.getBirthDate();
        if (birthDate != null && birthDate.length() >= 10) {
            state.birthYear = Integer.parseInt(birthDate.substring(0, 4));
            state.birthMonth = Integer.parseInt(birthDate.substring(5, 7));
            state.birthDay = Integer.parseInt(birthDate.substring(8, 10));
        }
        state.gender = me.getGender();
        if (me.getCity() != null) {
            state.cityId = me.getCity().getId();
            state.cityName = me.getCity().getName();
        }
        state.heightCm = me.getHeightCm();
        state.about = orEmpty(me.getBio());
        if (me.getInterests() != null) {
            for (UserProfileResponse.InterestDto interest : me.getInterests()) {
                state.interests.add(interest.getName());
            }
        }
        state.setPhotos(me);
        return state;
    }

    /** Ảnh được lưu ngay từng thao tác, nên luôn lấy theo danh sách server vừa trả về. */
    void setPhotos(@NonNull UserProfileResponse me) {
        photos.clear();
        if (me.getPhotos() != null) {
            for (UserProfileResponse.UserPhotoDto photo : me.getPhotos()) {
                photos.add(new Photo(photo.getId(), photo.getUrl()));
            }
        }
    }

    boolean hasBirthDate() {
        return birthYear > 0;
    }

    @Nullable
    String birthDateForApi() {
        return hasBirthDate()
                ? String.format(Locale.ROOT, "%04d-%02d-%02d", birthYear, birthMonth, birthDay) : null;
    }

    @StringRes
    static int genderLabel(@Nullable String gender) {
        if (GENDER_FEMALE.equals(gender)) return R.string.gender_female;
        if (GENDER_MALE.equals(gender)) return R.string.gender_male;
        return R.string.gender_other;
    }

    private static String orEmpty(@Nullable String value) {
        return value == null ? "" : value;
    }

    void writeTo(Bundle bundle) {
        bundle.putString("name", name);
        bundle.putString("username", username);
        bundle.putInt("birthYear", birthYear);
        bundle.putInt("birthMonth", birthMonth);
        bundle.putInt("birthDay", birthDay);
        bundle.putString("gender", gender);
        bundle.putInt("cityId", cityId == null ? -1 : cityId);
        bundle.putString("cityName", cityName);
        bundle.putInt("heightCm", heightCm == null ? -1 : heightCm);
        bundle.putString("about", about);
        bundle.putStringArrayList("interests", interests);
        ArrayList<String> photoIds = new ArrayList<>();
        ArrayList<String> photoUrls = new ArrayList<>();
        for (Photo photo : photos) {
            photoIds.add(photo.id);
            photoUrls.add(photo.url);
        }
        bundle.putStringArrayList("photoIds", photoIds);
        bundle.putStringArrayList("photoUrls", photoUrls);
    }

    static ProfileState readFrom(Bundle bundle) {
        ProfileState state = new ProfileState();
        state.name = orEmpty(bundle.getString("name"));
        state.username = orEmpty(bundle.getString("username"));
        state.birthYear = bundle.getInt("birthYear");
        state.birthMonth = bundle.getInt("birthMonth");
        state.birthDay = bundle.getInt("birthDay");
        state.gender = bundle.getString("gender");
        int cityId = bundle.getInt("cityId", -1);
        state.cityId = cityId < 0 ? null : Integer.valueOf(cityId);
        state.cityName = bundle.getString("cityName");
        int height = bundle.getInt("heightCm", -1);
        state.heightCm = height < 0 ? null : Integer.valueOf(height);
        state.about = orEmpty(bundle.getString("about"));
        ArrayList<String> savedInterests = bundle.getStringArrayList("interests");
        if (savedInterests != null) {
            state.interests.addAll(savedInterests);
        }
        ArrayList<String> photoIds = bundle.getStringArrayList("photoIds");
        ArrayList<String> photoUrls = bundle.getStringArrayList("photoUrls");
        if (photoIds != null && photoUrls != null) {
            for (int i = 0; i < photoIds.size(); i++) {
                state.photos.add(new Photo(photoIds.get(i), photoUrls.get(i)));
            }
        }
        return state;
    }

    static final class Photo {
        final String id;
        final String url;

        Photo(String id, String url) {
            this.id = id;
            this.url = url;
        }
    }
}
