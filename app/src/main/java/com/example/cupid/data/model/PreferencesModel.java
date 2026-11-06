package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class PreferencesModel {

    @SerializedName("minAge")
    private int minAge;

    @SerializedName("maxAge")
    private int maxAge;

    @SerializedName("minHeightCm")
    private int minHeightCm;

    @SerializedName("maxHeightCm")
    private int maxHeightCm;

    @SerializedName("maxDistanceKm")
    private int maxDistanceKm;

    @SerializedName("interestedIn")
    private List<String> interestedIn;

    @SerializedName("interestIds")
    private List<Integer> interestIds;

    @SerializedName("interests")
    private List<InterestModel> interests;

    public int getMinAge() {
        return minAge;
    }

    public void setMinAge(int minAge) {
        this.minAge = minAge;
    }

    public int getMaxAge() {
        return maxAge;
    }

    public void setMaxAge(int maxAge) {
        this.maxAge = maxAge;
    }

    public int getMinHeightCm() {
        return minHeightCm;
    }

    public void setMinHeightCm(int minHeightCm) {
        this.minHeightCm = minHeightCm;
    }

    public int getMaxHeightCm() {
        return maxHeightCm;
    }

    public void setMaxHeightCm(int maxHeightCm) {
        this.maxHeightCm = maxHeightCm;
    }

    public int getMaxDistanceKm() {
        return maxDistanceKm;
    }

    public void setMaxDistanceKm(int maxDistanceKm) {
        this.maxDistanceKm = maxDistanceKm;
    }

    public List<String> getInterestedIn() {
        return interestedIn;
    }

    public void setInterestedIn(List<String> interestedIn) {
        this.interestedIn = interestedIn;
    }

    public List<Integer> getInterestIds() {
        return interestIds;
    }

    public void setInterestIds(List<Integer> interestIds) {
        this.interestIds = interestIds;
    }

    public List<InterestModel> getInterests() {
        return interests;
    }

    public void setInterests(List<InterestModel> interests) {
        this.interests = interests;
    }
}