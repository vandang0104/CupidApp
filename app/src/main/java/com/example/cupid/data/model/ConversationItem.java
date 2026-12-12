package com.example.cupid.data.model;

import com.google.gson.annotations.SerializedName;

/**
 * Một hội thoại ở GET /conversations. canChat = false thì khóa ô nhập. isMatched = đang ghép đôi với người kia
 * (bạn bè chưa ghép đôi là false dù canChat = true).
 */
public class ConversationItem {

    @SerializedName("id")
    private String id;

    @SerializedName("user")
    private UserCard user;

    @SerializedName("lastMessage")
    private Message lastMessage;

    @SerializedName("unreadCount")
    private int unreadCount;

    @SerializedName("isOnline")
    private boolean isOnline;

    @SerializedName("lastActiveAt")
    private String lastActiveAt;

    @SerializedName("canChat")
    private boolean canChat;

    @SerializedName("isMatched")
    private boolean isMatched;

    @SerializedName("lastMessageAt")
    private String lastMessageAt;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() { return id; }
    public UserCard getUser() { return user; }
    public Message getLastMessage() { return lastMessage; }
    public int getUnreadCount() { return unreadCount; }
    public boolean isOnline() { return isOnline; }
    public String getLastActiveAt() { return lastActiveAt; }
    public boolean isCanChat() { return canChat; }
    public boolean isMatched() { return isMatched; }
    public String getLastMessageAt() { return lastMessageAt; }
    public String getCreatedAt() { return createdAt; }

    public void setLastMessage(Message message) {
        this.lastMessage = message;
        this.lastMessageAt = message.getCreatedAt();
    }

    public void setUnreadCount(int unreadCount) { this.unreadCount = unreadCount; }
    public void setOnline(boolean online) { this.isOnline = online; }
    public void setLastActiveAt(String lastActiveAt) { this.lastActiveAt = lastActiveAt; }
    public void setCanChat(boolean canChat) { this.canChat = canChat; }
}
