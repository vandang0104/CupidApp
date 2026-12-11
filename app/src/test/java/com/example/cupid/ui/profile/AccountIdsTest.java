package com.example.cupid.ui.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** Tên tài khoản và UID hiện ở hồ sơ của mình. */
public class AccountIdsTest {

    @Test
    public void handleAddsAtSign() {
        assertEquals("@cupid_83920417", AccountIds.handle("cupid_83920417"));
        assertEquals("@cupid_83920417", AccountIds.handle("@cupid_83920417"));
        assertEquals("@ngoctram", AccountIds.handle("  ngoctram "));
        assertNull(AccountIds.handle(null));
        assertNull(AccountIds.handle("  "));
    }

    @Test
    public void uidShortenedForDisplay() {
        assertEquals("6357c39c…3f3f", AccountIds.shortUid("6357c39c-ca90-482b-a5f4-a90d74b33f3f"));
        assertEquals("abc", AccountIds.shortUid("abc"));
        assertEquals("1234567890123", AccountIds.shortUid("1234567890123"));
    }
}
