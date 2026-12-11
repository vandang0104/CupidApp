package com.example.cupid.push;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.cupid.data.model.NotificationItem;
import com.example.cupid.data.model.Page;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Bấm push / dòng thông báo mở đúng màn theo data.type (bảng trong android-chat-push.md). */
public class PushRouteTest {

    private static Map<String, String> data(String... pairs) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    private static void assertRoute(PushRoute route, PushRoute.Target target, String id) {
        assertEquals(target, route.getTarget());
        assertEquals(id, route.getId());
    }

    @Test
    public void newMessageOpensThatConversation() {
        assertRoute(PushRoute.of(data("type", "NEW_MESSAGE", "conversationId", "c1", "senderId", "u2")),
                PushRoute.Target.CHAT, "c1");
        assertEquals("thiếu conversationId thì mở danh sách chat",
                PushRoute.Target.MATCHES, PushRoute.of(data("type", "NEW_MESSAGE")).getTarget());
    }

    @Test
    public void newLikeOpensReceivedLikes() {
        assertRoute(PushRoute.of(data("type", "NEW_LIKE", "userId", "u2")), PushRoute.Target.LIKES, "u2");
    }

    @Test
    public void matchAndFriendTypes() {
        assertRoute(PushRoute.of(data("type", "NEW_MATCH", "matchId", "m1", "userId", "u2")),
                PushRoute.Target.MATCHES, "m1");
        assertRoute(PushRoute.of(data("type", "FRIEND_REQUEST", "actorId", "u2", "friendshipId", "f1")),
                PushRoute.Target.FRIENDS, "f1");
        assertRoute(PushRoute.of(data("type", "FRIEND_ACCEPTED", "actorId", "u2", "friendshipId", "f1")),
                PushRoute.Target.USER_PROFILE, "u2");
    }

    @Test
    public void postTypesOpenThePost() {
        assertRoute(PushRoute.of(data("type", "POST_COMMENT", "actorId", "u2", "postId", "p1")),
                PushRoute.Target.POST, "p1");
        assertRoute(PushRoute.of(data("type", "POST_REACTION", "actorId", "u2", "postId", "p1")),
                PushRoute.Target.POST, "p1");
    }

    @Test
    public void unknownOrMissingTypeOpensNothing() {
        assertEquals(PushRoute.Target.NONE, PushRoute.of(data()).getTarget());
        assertEquals(PushRoute.Target.NONE, PushRoute.of(data("type", "SOMETHING_NEW")).getTarget());
        assertNull(PushRoute.NONE.getId());
    }

    @Test
    public void messageOfOpenConversationIsNotShownAgain() {
        Map<String, String> message = data("type", "NEW_MESSAGE", "conversationId", "c1");
        assertFalse(PushRoute.shouldShowWhileOpen(message, "c1"));
        assertTrue(PushRoute.shouldShowWhileOpen(message, "c2"));
        assertTrue(PushRoute.shouldShowWhileOpen(message, null));
        assertTrue(PushRoute.shouldShowWhileOpen(data("type", "NEW_MATCH"), "c1"));
    }

    /** Danh sách thông báo thật: data không có actorId, lấy từ actor để mở hồ sơ như push. */
    @Test
    public void realNotificationListRoutesLikePush() throws Exception {
        Page<NotificationItem> page;
        try (Reader reader = new InputStreamReader(
                getClass().getResourceAsStream("/api/notifications.json"), StandardCharsets.UTF_8)) {
            page = new Gson().fromJson(reader, new TypeToken<Page<NotificationItem>>() { }.getType());
        }
        boolean sawAccepted = false;
        for (NotificationItem item : page.getItems()) {
            PushRoute route = PushRoute.of(item.routeData());
            assertTrue("loại " + item.getType() + " phải mở được một màn",
                    route.getTarget() != PushRoute.Target.NONE);
            if ("FRIEND_ACCEPTED".equals(item.getType())) {
                sawAccepted = true;
                assertRoute(route, PushRoute.Target.USER_PROFILE, item.getActor().getId());
            }
        }
        assertTrue(sawAccepted);
    }
}
