package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/** Tin nhắn, dùng cho cả REST và socket message:new. readAt khác null là người nhận đã xem. */
public class Message {

    @SerializedName("id")
    private String id;

    @SerializedName("conversationId")
    private String conversationId;

    @SerializedName("senderId")
    private String senderId;

    @SerializedName("type")
    private String type;

    @SerializedName("content")
    private String content;

    @SerializedName("mediaUrl")
    private String mediaUrl;

    @SerializedName("createdAt")
    private String createdAt;

    @SerializedName("readAt")
    private String readAt;

    public String getId() { return id; }
    public String getConversationId() { return conversationId; }
    public String getSenderId() { return senderId; }
    public String getType() { return type; }
    public String getContent() { return content; }
    public String getMediaUrl() { return mediaUrl; }
    public String getCreatedAt() { return createdAt; }
    public String getReadAt() { return readAt; }

    public void setReadAt(String readAt) { this.readAt = readAt; }

    public boolean isImage() { return "IMAGE".equals(type); }
}
