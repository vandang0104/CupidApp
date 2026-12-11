package com.example.cupid.ui.chat;

import androidx.annotation.NonNull;

import com.example.cupid.data.model.ConversationItem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Hội thoại hiện ở mục "Trò chuyện" của tab Ghép đôi. */
public final class ChatList {

    private ChatList() {
    }

    /**
     * Chỉ những hội thoại còn nhắn được. Hủy ghép đôi, xóa bạn, chặn rồi bỏ chặn thì server vẫn trả hội thoại cũ
     * với canChat=false; hiện ra thì người dùng tưởng còn ghép đôi. Match lại hoặc kết bạn lại thì canChat=true
     * và hội thoại hiện lại ở lần tải sau.
     */
    @NonNull
    public static List<ConversationItem> chattable(@NonNull Collection<ConversationItem> conversations) {
        List<ConversationItem> result = new ArrayList<>();
        for (ConversationItem conversation : conversations) {
            if (conversation.isCanChat()) {
                result.add(conversation);
            }
        }
        return result;
    }
}
