package com.example.cupid.ui.profile;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.example.cupid.R;
import com.example.cupid.ui.common.Interests;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** In-memory profile shown on 10 and edited on 10.1. Sample values come from the design. */
public final class ProfileState {

    static final int MAX_PHOTOS = 6;

    private static ProfileState instance;

    String name;
    int birthYear;
    int birthMonth;
    int birthDay;
    String gender;
    String city;
    String about;
    final List<String> interests = new ArrayList<>();
    final List<Photo> photos = new ArrayList<>();

    private ProfileState() {
    }

    static ProfileState get(Context context) {
        if (instance == null) {
            ProfileState state = new ProfileState();
            state.name = context.getString(R.string.sample_my_name);
            state.birthYear = 1999;
            state.birthMonth = 6;
            state.birthDay = 12;
            state.gender = context.getString(R.string.gender_male);
            state.city = context.getString(R.string.sample_my_city);
            state.about = context.getString(R.string.sample_my_about);
            state.interests.addAll(Interests.defaults(context).subList(0, 3));
            state.photos.add(Photo.of(R.drawable.img_my_profile));
            state.photos.add(Photo.of(R.drawable.img_my_profile));
            state.photos.add(Photo.of(R.drawable.img_my_hobby));
            instance = state;
        }
        return instance;
    }

    public static String displayName(Context context) {
        return get(context).name;
    }

    static ProfileState copyOf(ProfileState source) {
        ProfileState copy = new ProfileState();
        copy.copyFrom(source);
        return copy;
    }

    void writeTo(Bundle bundle) {
        bundle.putString("name", name);
        bundle.putInt("birthYear", birthYear);
        bundle.putInt("birthMonth", birthMonth);
        bundle.putInt("birthDay", birthDay);
        bundle.putString("gender", gender);
        bundle.putString("city", city);
        bundle.putString("about", about);
        bundle.putStringArrayList("interests", new ArrayList<>(interests));
        int[] resIds = new int[photos.size()];
        String[] uris = new String[photos.size()];
        for (int i = 0; i < photos.size(); i++) {
            resIds[i] = photos.get(i).resId;
            uris[i] = photos.get(i).uri == null ? null : photos.get(i).uri.toString();
        }
        bundle.putIntArray("photoResIds", resIds);
        bundle.putStringArray("photoUris", uris);
    }

    static ProfileState readFrom(Bundle bundle) {
        ProfileState state = new ProfileState();
        state.name = bundle.getString("name");
        state.birthYear = bundle.getInt("birthYear");
        state.birthMonth = bundle.getInt("birthMonth");
        state.birthDay = bundle.getInt("birthDay");
        state.gender = bundle.getString("gender");
        state.city = bundle.getString("city");
        state.about = bundle.getString("about");
        ArrayList<String> savedInterests = bundle.getStringArrayList("interests");
        if (savedInterests != null) {
            state.interests.addAll(savedInterests);
        }
        int[] resIds = bundle.getIntArray("photoResIds");
        String[] uris = bundle.getStringArray("photoUris");
        for (int i = 0; resIds != null && uris != null && i < resIds.length; i++) {
            state.photos.add(uris[i] != null ? Photo.of(Uri.parse(uris[i])) : Photo.of(resIds[i]));
        }
        return state;
    }

    void copyFrom(ProfileState other) {
        name = other.name;
        birthYear = other.birthYear;
        birthMonth = other.birthMonth;
        birthDay = other.birthDay;
        gender = other.gender;
        city = other.city;
        about = other.about;
        interests.clear();
        interests.addAll(other.interests);
        photos.clear();
        photos.addAll(other.photos);
    }

    int age() {
        Calendar today = Calendar.getInstance();
        int age = today.get(Calendar.YEAR) - birthYear;
        int month = today.get(Calendar.MONTH) + 1;
        if (month < birthMonth || (month == birthMonth && today.get(Calendar.DAY_OF_MONTH) < birthDay)) {
            age--;
        }
        return age;
    }

    /** A profile picture: either a bundled sample or one picked from the gallery. */
    static final class Photo {
        @DrawableRes
        final int resId;
        @Nullable
        final Uri uri;

        private Photo(int resId, @Nullable Uri uri) {
            this.resId = resId;
            this.uri = uri;
        }

        static Photo of(@DrawableRes int resId) {
            return new Photo(resId, null);
        }

        static Photo of(Uri uri) {
            return new Photo(0, uri);
        }

        void into(ImageView view) {
            if (uri != null) {
                view.setImageURI(uri);
            } else {
                view.setImageResource(resId);
            }
        }
    }
}
