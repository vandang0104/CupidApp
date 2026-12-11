package com.example.cupid.ui.home;

import static org.junit.Assert.assertEquals;

import com.example.cupid.data.model.ConversationItem;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UnreadBadgesTest {

    private static final Gson GSON = new Gson();

    private static ConversationItem conversation(String userId, int unread) {
        return conversation(userId, unread, true);
    }

    static ConversationItem conversation(String userId, int unread, boolean canChat) {
        return GSON.fromJson("{\"id\":\"c-" + userId + "\",\"user\":{\"id\":\"" + userId
                + "\",\"displayName\":\"x\"},\"unreadCount\":" + unread + ",\"canChat\":" + canChat + "}",
                ConversationItem.class);
    }

    @Test
    public void friendsBadgeSkipsMatchOnlyConversations() {
        // Thu Nguyen chỉ match, không phải bạn: tin của chị ấy không được tính vào tab Bạn bè.
        List<ConversationItem> conversations = Arrays.asList(conversation("thu", 1), conversation("huong", 2));
        Set<String> friends = new HashSet<>(Collections.singletonList("huong"));
        assertEquals(0, UnreadBadges.friends(0, conversations.subList(0, 1), friends));
        assertEquals(2, UnreadBadges.friends(0, conversations, friends));
    }

    @Test
    public void friendsBadgeAddsIncomingRequests() {
        Set<String> friends = new HashSet<>(Collections.singletonList("huong"));
        assertEquals(5, UnreadBadges.friends(3, Collections.singletonList(conversation("huong", 2)), friends));
        assertEquals(3, UnreadBadges.friends(3, Collections.emptyList(), Collections.emptySet()));
    }

    @Test
    public void matchesBadgeSumsListedConversations() {
        assertEquals(3, UnreadBadges.matches(Arrays.asList(conversation("thu", 1), conversation("huong", 2),
                conversation("long", 0))));
        assertEquals(0, UnreadBadges.matches(Collections.emptyList()));
    }

    @Test
    public void matchesBadgeSkipsConversationsThatCannotChat() {
        // Đã hủy ghép đôi / bỏ chặn: hội thoại bị ẩn khỏi tab nên tin chưa đọc cũ không được tính.
        assertEquals(2, UnreadBadges.matches(Arrays.asList(conversation("huong", 2, true),
                conversation("thu", 4, false))));
    }
}
