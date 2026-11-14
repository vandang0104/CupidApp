package com.example.cupid.data.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.cupid.data.model.BlockItem;
import com.example.cupid.data.model.ChatImage;
import com.example.cupid.data.model.Comment;
import com.example.cupid.data.model.ConversationItem;
import com.example.cupid.data.model.FriendItem;
import com.example.cupid.data.model.FriendRequestItem;
import com.example.cupid.data.model.FriendshipItem;
import com.example.cupid.data.model.MatchItem;
import com.example.cupid.data.model.Message;
import com.example.cupid.data.model.NotificationItem;
import com.example.cupid.data.model.OtherUserProfile;
import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.Post;
import com.example.cupid.data.model.ReactionSummary;
import com.example.cupid.data.model.ReadResult;
import com.example.cupid.data.model.SwipeResponse;
import com.example.cupid.data.model.UnreadCount;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/** Đọc JSON thật lấy từ VPS bằng tài khoản tạm (app/src/test/resources/api) vào các model. */
public class RealApiJsonTest {

    private final Gson gson = new Gson();

    private static String json(String name) throws IOException {
        try (InputStream in = RealApiJsonTest.class.getResourceAsStream("/api/" + name + ".json")) {
            assertNotNull("thiếu file mẫu " + name, in);
            return new Scanner(in, StandardCharsets.UTF_8.name()).useDelimiter("\\A").next();
        }
    }

    private <T> Page<T> page(String name, Class<T> item) throws IOException {
        Type type = TypeToken.getParameterized(Page.class, item).getType();
        return gson.fromJson(json(name), type);
    }

    @Test
    public void swipe() throws IOException {
        SwipeResponse noMatch = gson.fromJson(json("swipe_no_match"), SwipeResponse.class);
        assertFalse(noMatch.isMatched());
        assertNull(noMatch.getMatch());
        SwipeResponse matched = gson.fromJson(json("swipe_matched"), SwipeResponse.class);
        assertTrue(matched.isMatched());
        assertEquals("Test Android A", matched.getMatch().getUser().getDisplayName());
        assertEquals("ALREADY_SWIPED", ApiError.parse(409, json("swipe_already")).getCode());
    }

    @Test
    public void matchesBlocksAndProfile() throws IOException {
        Page<MatchItem> matches = page("matches", MatchItem.class);
        assertEquals(1, matches.getItems().size());
        assertFalse(matches.isHasMore());
        assertNotNull(matches.getItems().get(0).getUser().getId());

        Page<BlockItem> blocks = page("blocks", BlockItem.class);
        assertEquals("Test Android C", blocks.getItems().get(0).getUser().getDisplayName());

        OtherUserProfile profile = gson.fromJson(json("user_profile"), OtherUserProfile.class);
        assertNotNull(profile.getMatchId());
        assertEquals("LIKE", profile.getMySwipe());
        assertEquals(OtherUserProfile.FRIEND_NONE, profile.getFriendStatus());
        assertTrue("đang match thì được nhắn tin", profile.canChat());
        assertEquals("USER_NOT_FOUND", ApiError.parse(404, json("user_blocked")).getCode());
    }

    @Test
    public void chat() throws IOException {
        ConversationItem created = gson.fromJson(json("conversation_created"), ConversationItem.class);
        assertTrue(created.isCanChat());
        assertNull(created.getLastMessage());

        Page<ConversationItem> conversations = page("conversations", ConversationItem.class);
        ConversationItem item = conversations.getItems().get(0);
        assertEquals(2, item.getUnreadCount());
        assertTrue(item.getLastMessage().isImage());
        assertNotNull(item.getLastMessage().getMediaUrl());

        Page<Message> messages = page("messages", Message.class);
        assertTrue(messages.isHasMore());
        assertNotNull("tin nhắn phân trang bằng con trỏ", messages.getNextCursor());

        Message sent = gson.fromJson(json("message_sent"), Message.class);
        assertEquals("Chào B 👋", sent.getContent());
        assertNull(sent.getReadAt());

        assertEquals(2, gson.fromJson(json("read"), ReadResult.class).getMarkedCount());
        assertTrue(gson.fromJson(json("chat_image"), ChatImage.class).getUrl().startsWith("https://"));
        assertEquals("CHAT_NOT_ALLOWED", ApiError.parse(403, json("chat_not_allowed")).getCode());
    }

    @Test
    public void notifications() throws IOException {
        Page<NotificationItem> page = page("notifications", NotificationItem.class);
        assertEquals(Integer.valueOf(4), page.getUnreadCount());
        NotificationItem reaction = page.getItems().get(0);
        assertEquals("POST_REACTION", reaction.getType());
        assertNotNull(reaction.getData().get("postId"));
        assertEquals("LOVE", reaction.getData().get("reaction"));
        assertNotNull(reaction.getActor());
        assertEquals(0, gson.fromJson(json("notifications_read"), UnreadCount.class).getUnreadCount());
    }

    @Test
    public void friends() throws IOException {
        Page<OtherUserProfile> search = page("search", OtherUserProfile.class);
        assertEquals(2, search.getItems().size());
        assertNotNull(search.getItems().get(0).getUsername());

        FriendshipItem sent = gson.fromJson(json("friend_request_sent"), FriendshipItem.class);
        assertEquals("PENDING", sent.getStatus());
        FriendRequestItem incoming = page("friend_requests_incoming", FriendRequestItem.class).getItems().get(0);
        assertEquals(sent.getId(), incoming.getId());
        assertEquals("ACCEPTED", gson.fromJson(json("friend_accepted"), FriendshipItem.class).getStatus());
        FriendItem friend = page("friends", FriendItem.class).getItems().get(0);
        assertEquals(sent.getId(), friend.getFriendshipId());
    }

    @Test
    public void posts() throws IOException {
        Post created = gson.fromJson(json("post_created"), Post.class);
        assertEquals(1, created.getImages().size());
        assertNull(created.getMyReaction());

        Page<Post> feed = page("feed", Post.class);
        Post post = feed.getItems().get(0);
        assertEquals(1, post.getReactionCount());
        assertEquals(Integer.valueOf(1), post.getReactions().get("LOVE"));
        assertEquals(1, post.getCommentCount());
        assertNull("hết bài thì không còn con trỏ", feed.getNextCursor());

        ReactionSummary summary = gson.fromJson(json("reaction"), ReactionSummary.class);
        assertEquals("LOVE", summary.getMyReaction());
        post.applyReaction(summary);
        assertEquals("LOVE", post.getMyReaction());

        Comment comment = page("comments", Comment.class).getItems().get(0);
        assertEquals("Đẹp quá!", comment.getContent());
        assertEquals(post.getId(), comment.getPostId());
    }
}
