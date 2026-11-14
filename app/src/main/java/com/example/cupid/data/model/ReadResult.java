package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Kết quả POST /conversations/{id}/read. */
public class ReadResult {

    @SerializedName("markedCount")
    private int markedCount;

    @SerializedName("readAt")
    private String readAt;

    public int getMarkedCount() { return markedCount; }
    public String getReadAt() { return readAt; }
}
