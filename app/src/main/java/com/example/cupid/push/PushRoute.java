package com.example.cupid.push;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Bấm vào push hoặc vào một dòng ở màn Thông báo thì mở màn nào, theo {@code data.type}.
 * Không phụ thuộc Android để test được.
 */
public final class PushRoute {

    public enum Target { CHAT, MATCHES, LIKES, FRIENDS, USER_PROFILE, POST, NONE }

    public static final String TYPE_NEW_MATCH = "NEW_MATCH";
    /** Có người Thích mình: mở màn "Đã thích bạn". */
    public static final String TYPE_NEW_LIKE = "NEW_LIKE";
    public static final String TYPE_NEW_MESSAGE = "NEW_MESSAGE";
    public static final String TYPE_FRIEND_REQUEST = "FRIEND_REQUEST";
    public static final String TYPE_FRIEND_ACCEPTED = "FRIEND_ACCEPTED";
    public static final String TYPE_POST_COMMENT = "POST_COMMENT";
    public static final String TYPE_POST_REACTION = "POST_REACTION";
    /** Có người gọi khi app không mở: chạm vào thì mở màn Cuộc gọi đến (không đi qua {@link #of}). */
    public static final String TYPE_INCOMING_CALL = "INCOMING_CALL";
    /** Cuộc gọi nhỡ: chỉ là thông báo, chạm vào mở app. */
    public static final String TYPE_MISSED_CALL = "MISSED_CALL";
    /** Người gọi hủy khi còn đổ chuông: tắt chuông, báo như cuộc gọi nhỡ. */
    public static final String TYPE_CALL_CANCELLED = "CALL_CANCELLED";

    /** Các khóa của {@code data} mà server gửi; khi bấm push ở nền chúng nằm trong extras của Intent. */
    public static final List<String> DATA_KEYS = Collections.unmodifiableList(Arrays.asList(
            "type", "conversationId", "senderId", "matchId", "userId", "actorId", "friendshipId",
            "postId", "commentId", "reaction"));

    public static final PushRoute NONE = new PushRoute(Target.NONE, null);

    @NonNull
    private final Target target;
    @Nullable
    private final String id;

    private PushRoute(@NonNull Target target, @Nullable String id) {
        this.target = target;
        this.id = id;
    }

    @NonNull
    public static PushRoute of(@Nullable String type, @NonNull Map<String, String> data) {
        if (type == null) {
            return NONE;
        }
        switch (type) {
            case TYPE_NEW_MESSAGE:
                String conversationId = data.get("conversationId");
                return conversationId != null ? new PushRoute(Target.CHAT, conversationId)
                        : new PushRoute(Target.MATCHES, null);
            case TYPE_NEW_MATCH:
                return new PushRoute(Target.MATCHES, data.get("matchId"));
            case TYPE_NEW_LIKE:
                return new PushRoute(Target.LIKES, data.get("userId"));
            case TYPE_FRIEND_REQUEST:
                return new PushRoute(Target.FRIENDS, data.get("friendshipId"));
            case TYPE_FRIEND_ACCEPTED:
                String actorId = data.get("actorId");
                return actorId != null ? new PushRoute(Target.USER_PROFILE, actorId)
                        : new PushRoute(Target.FRIENDS, null);
            case TYPE_POST_COMMENT:
            case TYPE_POST_REACTION:
                String postId = data.get("postId");
                return postId != null ? new PushRoute(Target.POST, postId) : NONE;
            default:
                return NONE;
        }
    }

    @NonNull
    public static PushRoute of(@NonNull Map<String, String> data) {
        return of(data.get("type"), data);
    }

    /**
     * App đang mở thì FCM không tự hiện push. Tin mới của đúng hội thoại đang mở thì bỏ qua vì socket đã
     * hiện tin, còn lại vẫn hiện.
     */
    public static boolean shouldShowWhileOpen(@NonNull Map<String, String> data, @Nullable String openConversationId) {
        return !(TYPE_NEW_MESSAGE.equals(data.get("type"))
                && openConversationId != null
                && openConversationId.equals(data.get("conversationId")));
    }

    @NonNull
    public Target getTarget() {
        return target;
    }

    @Nullable
    public String getId() {
        return id;
    }
}
