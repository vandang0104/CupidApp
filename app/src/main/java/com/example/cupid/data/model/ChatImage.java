package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Ảnh chat vừa tải lên POST /chat/images. */
public class ChatImage {

    @SerializedName("url")
    private String url;

    @SerializedName("width")
    private int width;

    @SerializedName("height")
    private int height;

    public String getUrl() { return url; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}
