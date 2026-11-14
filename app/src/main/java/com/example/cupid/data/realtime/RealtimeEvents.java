package com.example.cupid.data.realtime;

import com.google.gson.annotations.SerializedName;

/** Payload các sự kiện socket server đẩy xuống (android-chat-push.md). */
public final class RealtimeEvents {

    private RealtimeEvents() {
    }

    /** message:read: người kia vừa xem tin của tôi. */
    public static class Read {
        @SerializedName("conversationId")
        private String conversationId;
        @SerializedName("readerId")
        private String readerId;
        @SerializedName("readAt")
        private String readAt;
        @SerializedName("count")
        private int count;

        public String getConversationId() { return conversationId; }
        public String getReaderId() { return readerId; }
        public String getReadAt() { return readAt; }
        public int getCount() { return count; }
    }

    /** typing: người kia đang gõ / ngừng gõ. */
    public static class Typing {
        @SerializedName("conversationId")
        private String conversationId;
        @SerializedName("userId")
        private String userId;
        @SerializedName("isTyping")
        private boolean isTyping;

        public String getConversationId() { return conversationId; }
        public String getUserId() { return userId; }
        public boolean isTyping() { return isTyping; }
    }

    /** presence: người đang match / bạn bè với tôi vừa online hoặc offline. */
    public static class Presence {
        @SerializedName("userId")
        private String userId;
        @SerializedName("online")
        private boolean online;
        @SerializedName("lastActiveAt")
        private String lastActiveAt;

        public String getUserId() { return userId; }
        public boolean isOnline() { return online; }
        public String getLastActiveAt() { return lastActiveAt; }
    }
}
