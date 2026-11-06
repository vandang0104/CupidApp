package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;
public class CityModel {
    @SerializedName("id")
    private int id;

    @SerializedName("name")
    private String name;

    @SerializedName("isPopular")
    private boolean isPopular;

    public int getId() { return id; }
    public String getName() { return name; }
    public boolean isPopular() { return isPopular;}
}
