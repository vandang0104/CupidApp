package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Thân POST /conversations/{id}/messages: TEXT có content, IMAGE có mediaUrl. */
public class SendMessageRequest {

    public static final String TEXT = "TEXT";
    public static final String IMAGE = "IMAGE";

    @SerializedName("type")
    private final String type;
    @SerializedName("content")
    private final String content;
    @SerializedName("mediaUrl")
    private final String mediaUrl;

    private SendMessageRequest(String type, String content, String mediaUrl) {
        this.type = type;
        this.content = content;
        this.mediaUrl = mediaUrl;
    }

    public static SendMessageRequest text(String content) {
        return new SendMessageRequest(TEXT, content, null);
    }

    public static SendMessageRequest image(String mediaUrl) {
        return new SendMessageRequest(IMAGE, null, mediaUrl);
    }
}
