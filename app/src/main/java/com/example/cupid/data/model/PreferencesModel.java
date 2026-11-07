package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** Bộ lọc nhận từ GET/PUT /me/preferences. Chiều cao null nghĩa là không lọc theo chiều cao. */
public class PreferencesModel {

    @SerializedName("minAge")
    private int minAge;

    @SerializedName("maxAge")
    private int maxAge;

    @SerializedName("minHeightCm")
    private Integer minHeightCm;

    @SerializedName("maxHeightCm")
    private Integer maxHeightCm;

    @SerializedName("maxDistanceKm")
    private int maxDistanceKm;

    @SerializedName("interestedIn")
    private List<String> interestedIn;

    @SerializedName("interests")
    private List<InterestModel> interests;

    public int getMinAge() { return minAge; }
    public int getMaxAge() { return maxAge; }
    public Integer getMinHeightCm() { return minHeightCm; }
    public Integer getMaxHeightCm() { return maxHeightCm; }
    public int getMaxDistanceKm() { return maxDistanceKm; }
    public List<String> getInterestedIn() { return interestedIn; }
    public List<InterestModel> getInterests() { return interests; }
}
