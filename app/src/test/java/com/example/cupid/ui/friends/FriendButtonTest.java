package com.example.cupid.ui.friends;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** friendStatus của server → nút trên hồ sơ và màn Tìm bạn. */
public class FriendButtonTest {

    @Test
    public void statusToButton() {
        assertEquals(FriendButton.SEND, FriendButton.of("NONE"));
        assertEquals(FriendButton.CANCEL, FriendButton.of("OUTGOING"));
        assertEquals(FriendButton.ACCEPT, FriendButton.of("INCOMING"));
        assertEquals(FriendButton.REMOVE, FriendButton.of("FRIENDS"));
        assertEquals("thiếu trạng thái thì coi như chưa có gì", FriendButton.SEND, FriendButton.of(null));
    }

    @Test
    public void conflictUpdatesButtonInsteadOfError() {
        assertEquals("OUTGOING", FriendButton.statusAfterConflict("REQUEST_ALREADY_SENT"));
        assertEquals("FRIENDS", FriendButton.statusAfterConflict("ALREADY_FRIENDS"));
        assertNull(FriendButton.statusAfterConflict("USER_NOT_FOUND"));
    }
}
