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
     * Chỉ những hội thoại đang ghép đôi và còn nhắn được. Bạn bè chưa ghép đôi (kể cả khi mình vừa gửi Ghép đôi mà
     * họ chưa thích lại) nhắn được nhưng nằm ở tab Bạn bè, không hiện ở đây. Hủy ghép đôi, chặn rồi bỏ chặn thì
     * server vẫn trả hội thoại cũ với canChat=false, isMatched=false; ghép đôi lại thì hiện lại ở lần tải sau.
     */
    @NonNull
    public static List<ConversationItem> matched(@NonNull Collection<ConversationItem> conversations) {
        List<ConversationItem> result = new ArrayList<>();
        for (ConversationItem conversation : conversations) {
            if (conversation.isCanChat() && conversation.isMatched()) {
                result.add(conversation);
            }
        }
        return result;
    }
}
