package com.example.cupid.ui.user;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class MatchButtonTest {

    @Test
    public void hiddenWhenAlreadyMatched() {
        assertEquals(MatchButton.HIDDEN, MatchButton.of("match-1", null));
        assertEquals(MatchButton.HIDDEN, MatchButton.of("match-1", "LIKE"));
    }

    @Test
    public void followsMySwipe() {
        assertEquals(MatchButton.LIKE, MatchButton.of(null, null));
        assertEquals(MatchButton.SENT, MatchButton.of(null, "LIKE"));
        assertEquals(MatchButton.SENT, MatchButton.of(null, "SUPER_LIKE"));
        // Đã bỏ qua thì server trả 409 ALREADY_SWIPED nên không hiện nút.
        assertEquals(MatchButton.HIDDEN, MatchButton.of(null, "PASS"));
    }
}
