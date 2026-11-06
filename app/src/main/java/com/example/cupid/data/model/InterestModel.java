package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;
public class InterestModel {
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
