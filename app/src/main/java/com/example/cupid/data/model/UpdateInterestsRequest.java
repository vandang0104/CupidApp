package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class UpdateInterestsRequest {

    @SerializedName("interestIds")
    private List<Integer> interestIds;

    public UpdateInterestsRequest() {}

    public UpdateInterestsRequest(List<Integer> interestIds) {
        this.interestIds = interestIds;
    }

    public List<Integer> getInterestIds() {
        return interestIds;
    }

    public void setInterestIds(List<Integer> interestIds) {
        this.interestIds = interestIds;
    }
}