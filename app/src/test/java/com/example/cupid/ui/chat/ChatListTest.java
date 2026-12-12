package com.example.cupid.ui.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.cupid.data.model.ConversationItem;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ChatListTest {

    private static final Gson GSON = new Gson();

    private static ConversationItem conversation(String id, boolean canChat, boolean isMatched) {
        return GSON.fromJson("{\"id\":\"" + id + "\",\"user\":{\"id\":\"u-" + id + "\",\"displayName\":\"x\"},"
                + "\"unreadCount\":0,\"canChat\":" + canChat + ",\"isMatched\":" + isMatched + "}",
                ConversationItem.class);
    }

    @Test
    public void listsOnlyMatchedConversations() {
        // Hủy ghép đôi / bỏ chặn: canChat=false. Bạn bè (kể cả vừa gửi Ghép đôi, chưa được thích lại): isMatched=false.
        List<ConversationItem> visible = ChatList.matched(Arrays.asList(conversation("match", true, true),
                conversation("unmatched", false, false), conversation("friend", true, false),
                conversation("friendAndMatch", true, true)));
        assertEquals(2, visible.size());
        assertEquals("match", visible.get(0).getId());
        assertEquals("friendAndMatch", visible.get(1).getId());
    }

    @Test
    public void missingIsMatchedCountsAsNotMatched() {
        // Server cũ chưa có trường isMatched: Gson để false.
        ConversationItem old = GSON.fromJson("{\"id\":\"c\",\"user\":{\"id\":\"u\",\"displayName\":\"x\"},"
                + "\"canChat\":true}", ConversationItem.class);
        assertTrue(ChatList.matched(Collections.singletonList(old)).isEmpty());
    }

    @Test
    public void emptyWhenNothingMatched() {
        assertTrue(ChatList.matched(Collections.singletonList(conversation("blocked", false, false))).isEmpty());
        assertTrue(ChatList.matched(Collections.singletonList(conversation("friend", true, false))).isEmpty());
        assertTrue(ChatList.matched(Collections.emptyList()).isEmpty());
    }
}
