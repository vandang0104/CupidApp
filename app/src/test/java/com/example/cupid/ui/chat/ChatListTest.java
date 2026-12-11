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

    private static ConversationItem conversation(String id, boolean canChat) {
        return GSON.fromJson("{\"id\":\"" + id + "\",\"user\":{\"id\":\"u-" + id + "\",\"displayName\":\"x\"},"
                + "\"unreadCount\":0,\"canChat\":" + canChat + "}", ConversationItem.class);
    }

    @Test
    public void hidesConversationsThatCannotChat() {
        // Hủy ghép đôi, xóa bạn, chặn rồi bỏ chặn: server vẫn trả hội thoại với canChat=false.
        List<ConversationItem> visible = ChatList.chattable(Arrays.asList(conversation("match", true),
                conversation("unmatched", false), conversation("friend", true)));
        assertEquals(2, visible.size());
        assertEquals("match", visible.get(0).getId());
        assertEquals("friend", visible.get(1).getId());
    }

    @Test
    public void emptyWhenNothingChattable() {
        assertTrue(ChatList.chattable(Collections.singletonList(conversation("blocked", false))).isEmpty());
        assertTrue(ChatList.chattable(Collections.emptyList()).isEmpty());
    }
}
