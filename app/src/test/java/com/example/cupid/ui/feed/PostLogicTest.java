package com.example.cupid.ui.feed;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.cupid.data.model.Page;
import com.example.cupid.data.model.Post;
import com.example.cupid.data.model.ReactionSummary;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Cảm xúc, ghép trang feed và lọc tab Bạn bè. */
public class PostLogicTest {

    private final Gson gson = new Gson();

    private Post post(String id, String authorId) {
        return gson.fromJson("{\"id\":\"" + id + "\",\"author\":{\"id\":\"" + authorId + "\",\"displayName\":\"A\"},"
                + "\"content\":\"x\",\"images\":[],\"reactionCount\":0,\"commentCount\":0}", Post.class);
    }

    @Test
    public void tapTogglesLikeAndPickerSwitchesOrRemoves() {
        assertEquals("chưa thả, bấm nhanh = LIKE", "LIKE", PostLogic.nextReaction(null, null));
        assertNull("đã thả gì đó, bấm nhanh = bỏ", PostLogic.nextReaction("LOVE", null));
        assertEquals("chọn loại khác = đổi", "HAHA", PostLogic.nextReaction("LOVE", "HAHA"));
        assertNull("chọn lại đúng loại đang có = bỏ", PostLogic.nextReaction("LOVE", "LOVE"));
        assertEquals("WOW", PostLogic.nextReaction(null, "WOW"));
    }

    @Test
    public void topReactionsMostFirstAndSkipZero() {
        Map<String, Integer> counts = new HashMap<>();
        counts.put("LIKE", 3);
        counts.put("LOVE", 5);
        counts.put("HAHA", 0);
        counts.put("WOW", 3);
        counts.put("SAD", 1);
        assertEquals(Arrays.asList("LOVE", "LIKE", "WOW"), PostLogic.topReactions(counts, 3));
        assertTrue(PostLogic.topReactions(null, 3).isEmpty());
    }

    @Test
    public void nextPageSkipsPostsAlreadyShown() {
        List<Post> posts = new ArrayList<>(Arrays.asList(post("p1", "a"), post("p2", "a")));
        assertEquals(1, PostLogic.appendPage(posts, Arrays.asList(post("p2", "a"), post("p3", "b"))));
        assertEquals(3, posts.size());
        assertEquals("p3", posts.get(2).getId());
    }

    @Test
    public void replaceOrRemoveChangedPost() {
        List<Post> posts = new ArrayList<>(Arrays.asList(post("p1", "a"), post("p2", "a")));
        Post updated = post("p2", "a");
        updated.setCommentCount(4);
        assertTrue(PostLogic.replace(posts, "p2", updated));
        assertEquals(4, posts.get(1).getCommentCount());
        assertTrue(PostLogic.replace(posts, "p1", null));
        assertEquals(1, posts.size());
        assertFalse(PostLogic.replace(posts, "missing", null));
    }

    @Test
    public void friendsTabKeepsOnlyFriendsPosts() {
        List<Post> posts = Arrays.asList(post("p1", "me"), post("p2", "friend"), post("p3", "match"));
        List<Post> shown = PostLogic.byAuthors(posts, Collections.singleton("friend"));
        assertEquals(1, shown.size());
        assertEquals("p2", shown.get(0).getId());
    }

    /** Feed và kết quả thả cảm xúc thật từ VPS: áp vào bài đúng như response. */
    @Test
    public void realReactionResponseUpdatesPostInPlace() throws Exception {
        Page<Post> feed;
        ReactionSummary reaction;
        try (Reader f = reader("feed"); Reader r = reader("reaction")) {
            feed = gson.fromJson(f, new TypeToken<Page<Post>>() { }.getType());
            reaction = gson.fromJson(r, ReactionSummary.class);
        }
        Post first = feed.getItems().get(0);
        first.applyReaction(reaction);
        assertEquals(reaction.getReactionCount(), first.getReactionCount());
        assertEquals(reaction.getMyReaction(), first.getMyReaction());
        assertEquals(PostLogic.topReactions(reaction.getReactions(), 3).isEmpty(), reaction.getReactionCount() == 0);
    }

    private Reader reader(String name) {
        return new InputStreamReader(getClass().getResourceAsStream("/api/" + name + ".json"), StandardCharsets.UTF_8);
    }
}
