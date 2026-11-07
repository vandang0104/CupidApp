package com.example.cupid.data.model;

import com.example.cupid.data.api.KeepNullsFactory.KeepNulls;
import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Thân PUT /me/preferences: thay toàn bộ bộ lọc nên phải gửi đủ trường, kể cả chiều cao null. */
@KeepNulls
public class PreferencesRequest {

    @SerializedName("minAge")
    private final int minAge;

    @SerializedName("maxAge")
    private final int maxAge;

    @SerializedName("minHeightCm")
    private final Integer minHeightCm;

    @SerializedName("maxHeightCm")
    private final Integer maxHeightCm;

    @SerializedName("maxDistanceKm")
    private final int maxDistanceKm;

    @SerializedName("interestedIn")
    private final List<String> interestedIn;

    @SerializedName("interestIds")
    private final List<Integer> interestIds;

    public PreferencesRequest(int minAge, int maxAge, Integer minHeightCm, Integer maxHeightCm,
                              int maxDistanceKm, List<String> interestedIn, List<Integer> interestIds) {
        this.minAge = minAge;
        this.maxAge = maxAge;
        this.minHeightCm = minHeightCm;
        this.maxHeightCm = maxHeightCm;
        this.maxDistanceKm = maxDistanceKm;
        this.interestedIn = interestedIn;
        this.interestIds = interestIds;
    }
}
