package com.example.cupid.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Tìm thành phố và sở thích không cần gõ dấu. */
public class InterestsTest {

    @Test
    public void normalize_ignoresAccentsCaseAndHash() {
        assertEquals("da nang", Interests.normalize("Đà Nẵng"));
        assertEquals("da nang", Interests.normalize("DA NANG"));
        assertEquals("bong da", Interests.normalize("#Bóng đá"));
        assertTrue(Interests.normalize("TP. Hồ Chí Minh").contains(Interests.normalize("ho chi minh")));
    }
}
