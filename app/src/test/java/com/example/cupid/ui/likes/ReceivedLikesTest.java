package com.example.cupid.ui.likes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.cupid.data.api.KeepNullsFactory;
import com.example.cupid.data.model.LikeItem;
import com.example.cupid.data.model.Page;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.lang.reflect.Type;

/** Danh sách "Đã thích bạn" theo hợp đồng GET /likes/received. */
public class ReceivedLikesTest {

    private static final Type PAGE = new TypeToken<Page<LikeItem>>() { }.getType();
    private final Gson gson = new GsonBuilder().registerTypeAdapterFactory(new KeepNullsFactory()).create();

    private static String like(String id, String name) {
        return "{\"likedAt\":\"2026-12-11T13:00:00.000Z\",\"user\":{\"id\":\"" + id + "\",\"displayName\":\""
                + name + "\",\"age\":22,\"distanceKm\":3.5,\"photos\":[{\"id\":\"p\",\"url\":\"https://x/" + id
                + ".jpg\",\"position\":0,\"isMain\":true}],\"interests\":[]}}";
    }

    private Page<LikeItem> page(boolean hasMore, Integer total, String... likes) {
        return gson.fromJson("{\"items\":[" + String.join(",", likes) + "],\"hasMore\":" + hasMore
                + (total == null ? "" : ",\"total\":" + total) + "}", PAGE);
    }

    @Test
    public void parsesContract() {
        Page<LikeItem> page = page(true, 3, like("u1", "Quang Huy"));
        LikeItem item = page.getItems().get(0);
        assertEquals("2026-12-11T13:00:00.000Z", item.getLikedAt());
        assertEquals("u1", item.getUser().getId());
        assertEquals("Quang Huy", item.getUser().getDisplayName());
        assertEquals(Integer.valueOf(22), item.getUser().getAge());
        assertEquals(3.5, item.getUser().getDistanceKm(), 0.001);
        assertEquals("https://x/u1.jpg", item.getUser().getMainPhotoUrl());
        assertEquals(Integer.valueOf(3), page.getTotal());
        assertTrue(page.isHasMore());
    }

    @Test
    public void pagesAppendWithoutDuplicates() {
        ReceivedLikes likes = new ReceivedLikes();
        likes.replace(page(true, 3, like("u1", "A"), like("u2", "B")));
        assertEquals(2, likes.nextOffset());
        likes.append(page(false, 3, like("u2", "B"), like("u3", "C")));
        assertEquals(3, likes.getItems().size());
        assertFalse(likes.hasMore());
        assertEquals(3, likes.getTotal());
    }

    @Test
    public void removingLowersCountAndOffset() {
        ReceivedLikes likes = new ReceivedLikes();
        likes.replace(page(true, 5, like("u1", "A"), like("u2", "B")));
        assertTrue(likes.remove("u1"));
        assertEquals(1, likes.getItems().size());
        assertEquals(4, likes.getTotal());
        assertEquals(1, likes.nextOffset());
        assertFalse(likes.remove("u1"));
        assertEquals(4, likes.getTotal());
    }

    @Test
    public void totalNeverBelowShownCount() {
        ReceivedLikes likes = new ReceivedLikes();
        likes.replace(page(false, null, like("u1", "A"), like("u2", "B")));
        assertEquals(2, likes.getTotal());
        likes.remove("u2");
        likes.remove("u1");
        assertEquals(0, likes.getTotal());
        assertTrue(likes.isEmpty());
    }

    @Test
    public void replaceClearsOldList() {
        ReceivedLikes likes = new ReceivedLikes();
        likes.replace(page(true, 9, like("u1", "A")));
        likes.replace(page(false, 0));
        assertTrue(likes.isEmpty());
        assertEquals(0, likes.getTotal());
        assertFalse(likes.hasMore());
    }

    @Test
    public void staleCardsAreDropped() {
        assertTrue(ReceivedLikes.dropsCard(409, "ALREADY_SWIPED"));
        assertTrue(ReceivedLikes.dropsCard(404, "USER_NOT_FOUND"));
        assertTrue(ReceivedLikes.dropsCard(404, null));
        assertFalse(ReceivedLikes.dropsCard(409, "PROFILE_INCOMPLETE"));
        assertFalse(ReceivedLikes.dropsCard(0, "NETWORK_ERROR"));
    }
}
