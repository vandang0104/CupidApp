package com.example.cupid.data.realtime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.Message;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Xử lý sự kiện socket: message:new, message:read, presence, connect_error. */
public class ChatLogicTest {

    private static final String ME = "me";
    private static final String OTHER = "other";
    private final Gson gson = new Gson();

    private Message message(String id, String conversationId, String sender) {
        return gson.fromJson("{\"id\":\"" + id + "\",\"conversationId\":\"" + conversationId
                + "\",\"senderId\":\"" + sender + "\",\"type\":\"TEXT\",\"content\":\"hi\","
                + "\"createdAt\":\"2026-11-16T09:12:00.000Z\",\"readAt\":null}", Message.class);
    }

    private ConversationItem conversation(String id, String userId, int unread) {
        return gson.fromJson("{\"id\":\"" + id + "\",\"user\":{\"id\":\"" + userId + "\",\"displayName\":\"X\"},"
                + "\"lastMessage\":null,\"unreadCount\":" + unread + ",\"isOnline\":false,\"canChat\":true}",
                ConversationItem.class);
    }

    @Test
    public void newMessageFromOtherMovesToTopAndIncreasesUnread() {
        List<ConversationItem> list = new ArrayList<>(Arrays.asList(
                conversation("c1", "u1", 0), conversation("c2", OTHER, 1)));
        assertTrue(ChatLogic.applyToConversations(list, message("m1", "c2", OTHER), ME, null));
        assertEquals("c2", list.get(0).getId());
        assertEquals(2, list.get(0).getUnreadCount());
        assertEquals("m1", list.get(0).getLastMessage().getId());
    }

    @Test
    public void myOwnMessageOrOpenConversationDoesNotIncreaseUnread() {
        List<ConversationItem> list = new ArrayList<>(Arrays.asList(conversation("c1", OTHER, 0)));
        ChatLogic.applyToConversations(list, message("m1", "c1", ME), ME, null);
        assertEquals("tin của chính tôi", 0, list.get(0).getUnreadCount());
        ChatLogic.applyToConversations(list, message("m2", "c1", OTHER), ME, "c1");
        assertEquals("đang mở đúng hội thoại", 0, list.get(0).getUnreadCount());
    }

    @Test
    public void unknownConversationAsksForReload() {
        List<ConversationItem> list = new ArrayList<>(Arrays.asList(conversation("c1", OTHER, 0)));
        assertFalse(ChatLogic.applyToConversations(list, message("m1", "new", OTHER), ME, null));
    }

    @Test
    public void sameMessageFromRestAndSocketShowsOnce() {
        List<Message> messages = new ArrayList<>();
        assertTrue(ChatLogic.addIfAbsent(messages, message("m1", "c1", ME)));
        assertFalse(ChatLogic.addIfAbsent(messages, message("m1", "c1", ME)));
        assertEquals(1, messages.size());
    }

    @Test
    public void readEventMarksOnlyMyUnreadMessages() {
        List<Message> messages = new ArrayList<>(Arrays.asList(
                message("m1", "c1", ME), message("m2", "c1", OTHER), message("m3", "c1", ME)));
        assertEquals(2, ChatLogic.markMineRead(messages, ME, "2026-11-16T09:13:00.000Z"));
        assertNull(messages.get(1).getReadAt());
        assertEquals(2, ChatLogic.lastMineIndex(messages, ME));
        assertEquals(-1, ChatLogic.lastMineIndex(new ArrayList<>(), ME));
    }

    @Test
    public void presenceUpdatesOnlineDot() {
        List<ConversationItem> list = new ArrayList<>(Arrays.asList(conversation("c1", OTHER, 0)));
        assertTrue(ChatLogic.applyPresence(list, OTHER, true, null));
        assertTrue(list.get(0).isOnline());
        assertFalse(ChatLogic.applyPresence(list, "someone", true, null));
    }

    @Test
    public void connectErrorPolicy() {
        assertEquals(ConnectErrorPolicy.REFRESH_THEN_RECONNECT, ConnectErrorPolicy.of("TOKEN_EXPIRED", false));
        assertEquals("đã làm mới mà vẫn hết hạn thì dừng, không lặp vô hạn",
                ConnectErrorPolicy.STOP, ConnectErrorPolicy.of("TOKEN_EXPIRED", true));
        assertEquals(ConnectErrorPolicy.STOP, ConnectErrorPolicy.of("INVALID_TOKEN", false));
        assertEquals(ConnectErrorPolicy.STOP, ConnectErrorPolicy.of("UNAUTHORIZED", false));
        assertEquals(ConnectErrorPolicy.RETRY, ConnectErrorPolicy.of("websocket error", false));
        assertEquals(ConnectErrorPolicy.RETRY, ConnectErrorPolicy.of(null, false));
    }
}
