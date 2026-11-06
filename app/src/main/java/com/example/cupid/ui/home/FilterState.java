package com.example.cupid.ui.home;

import android.content.Context;
import android.os.Bundle;

import com.example.cupid.ui.common.Interests;

import java.util.ArrayList;
import java.util.List;

/** In-memory discovery filter shared by 5. Khám phá and 5.1 Bộ lọc. Defaults match the design. */
public final class FilterState {

    static final int DEFAULT_AGE_MIN = 23;
    static final int DEFAULT_AGE_MAX = 30;
    static final int DEFAULT_HEIGHT_MIN = 155;
    static final int DEFAULT_HEIGHT_MAX = 180;
    static final int DEFAULT_DISTANCE_KM = 15;

    private static FilterState instance;

    int ageMin;
    int ageMax;
    int heightMin;
    int heightMax;
    int distanceKm;
    final List<String> interests = new ArrayList<>();

    private FilterState() {
    }

    static FilterState get(Context context) {
        if (instance == null) {
            instance = defaults(context);
        }
        return instance;
    }

    static FilterState defaults(Context context) {
        FilterState state = new FilterState();
        state.ageMin = DEFAULT_AGE_MIN;
        state.ageMax = DEFAULT_AGE_MAX;
        state.heightMin = DEFAULT_HEIGHT_MIN;
        state.heightMax = DEFAULT_HEIGHT_MAX;
        state.distanceKm = DEFAULT_DISTANCE_KM;
        state.interests.addAll(Interests.defaults(context).subList(0, 3));
        return state;
    }

    void writeTo(Bundle bundle) {
        bundle.putInt("ageMin", ageMin);
        bundle.putInt("ageMax", ageMax);
        bundle.putInt("heightMin", heightMin);
        bundle.putInt("heightMax", heightMax);
        bundle.putInt("distanceKm", distanceKm);
        bundle.putStringArrayList("interests", new ArrayList<>(interests));
    }

    static FilterState readFrom(Bundle bundle) {
        FilterState state = new FilterState();
        state.ageMin = bundle.getInt("ageMin");
        state.ageMax = bundle.getInt("ageMax");
        state.heightMin = bundle.getInt("heightMin");
        state.heightMax = bundle.getInt("heightMax");
        state.distanceKm = bundle.getInt("distanceKm");
        ArrayList<String> saved = bundle.getStringArrayList("interests");
        if (saved != null) {
            state.interests.addAll(saved);
        }
        return state;
    }

    void copyFrom(FilterState other) {
        ageMin = other.ageMin;
        ageMax = other.ageMax;
        heightMin = other.heightMin;
        heightMax = other.heightMax;
        distanceKm = other.distanceKm;
        interests.clear();
        interests.addAll(other.interests);
    }
}
