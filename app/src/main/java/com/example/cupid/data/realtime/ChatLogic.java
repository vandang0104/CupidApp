package com.example.cupid.data.realtime;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.Message;

import java.util.List;

/** Cập nhật danh sách chat và danh sách tin nhắn theo sự kiện socket. Không phụ thuộc Android để test được. */
public final class ChatLogic {

    private ChatLogic() {
    }

    /**
     * message:new ở danh sách chat: đổi tin cuối, đưa hội thoại lên đầu, tăng số chưa đọc nếu tin của
     * người kia và hội thoại đó không đang mở. Trả về false nếu chưa có hội thoại này (cần tải lại).
     */
    public static boolean applyToConversations(@NonNull List<ConversationItem> conversations,
                                               @NonNull Message message, @Nullable String myId,
                                               @Nullable String openConversationId) {
        for (int i = 0; i < conversations.size(); i++) {
            ConversationItem item = conversations.get(i);
            if (!item.getId().equals(message.getConversationId())) {
                continue;
            }
            boolean mine = message.getSenderId().equals(myId);
            boolean open = item.getId().equals(openConversationId);
            item.setLastMessage(message);
            if (!mine && !open) {
                item.setUnreadCount(item.getUnreadCount() + 1);
            }
            conversations.remove(i);
            conversations.add(0, item);
            return true;
        }
        return false;
    }

    /** presence: đổi chấm online của người đó. */
    public static boolean applyPresence(@NonNull List<ConversationItem> conversations, @NonNull String userId,
                                        boolean online, @Nullable String lastActiveAt) {
        boolean changed = false;
        for (ConversationItem item : conversations) {
            if (item.getUser().getId().equals(userId)) {
                item.setOnline(online);
                if (lastActiveAt != null) {
                    item.setLastActiveAt(lastActiveAt);
                }
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Thêm tin vào cuối màn chat (cũ trước, mới sau). Tin tôi gửi về cả qua REST lẫn socket, nên so id
     * để không hiện 2 lần. Trả về true nếu đã thêm.
     */
    public static boolean addIfAbsent(@NonNull List<Message> messages, @NonNull Message message) {
        for (Message existing : messages) {
            if (existing.getId().equals(message.getId())) {
                return false;
            }
        }
        messages.add(message);
        return true;
    }

    /** message:read: mọi tin của tôi chưa có readAt thì đặt readAt. Trả về số tin vừa đổi. */
    public static int markMineRead(@NonNull List<Message> messages, @Nullable String myId, @NonNull String readAt) {
        int changed = 0;
        for (Message message : messages) {
            if (message.getSenderId().equals(myId) && message.getReadAt() == null) {
                message.setReadAt(readAt);
                changed++;
            }
        }
        return changed;
    }

    /** Vị trí tin cuối cùng của tôi (để hiện "Đã xem" dưới nó), -1 nếu không có. */
    public static int lastMineIndex(@NonNull List<Message> messages, @Nullable String myId) {
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).getSenderId().equals(myId)) {
                return i;
            }
        }
        return -1;
    }
}
