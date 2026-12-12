package com.example.cupid.ui.home;

import androidx.annotation.NonNull;

import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.ui.chat.ChatList;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Số trên thanh điều hướng: tab Bạn bè và tab Ghép đôi đếm riêng, không lẫn tin của nhau. */
public final class UnreadBadges {

    private UnreadBadges() {
    }

    /** Lời mời kết bạn đang chờ + tin chưa đọc của những hội thoại mà người kia là bạn bè. */
    public static int friends(int incomingRequests, @NonNull List<ConversationItem> conversations,
                              @NonNull Set<String> friendIds) {
        int total = Math.max(incomingRequests, 0);
        for (ConversationItem conversation : conversations) {
            if (conversation.getUser() != null && friendIds.contains(conversation.getUser().getId())) {
                total += Math.max(conversation.getUnreadCount(), 0);
            }
        }
        return total;
    }

    /** Tin chưa đọc của các hội thoại mà tab Ghép đôi đang liệt kê (đang ghép đôi; bạn bè chưa ghép đôi không tính). */
    public static int matches(@NonNull Collection<ConversationItem> conversations) {
        int total = 0;
        for (ConversationItem conversation : ChatList.matched(conversations)) {
            total += Math.max(conversation.getUnreadCount(), 0);
        }
        return total;
    }
}
