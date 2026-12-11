package com.example.cupid.ui.splash;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SplashGateTest {

    @Test
    public void opensWhenTimeUpWhileVisible() {
        SplashGate gate = new SplashGate();
        assertFalse(gate.onResumed());
        assertTrue(gate.onTimeUp());
    }

    @Test
    public void waitsForUnlockWhenTimeUpWhileHidden() {
        // Mở app lúc màn hình khóa: hết giờ khi đang dừng, mở khóa mới chuyển màn.
        SplashGate gate = new SplashGate();
        assertFalse(gate.onResumed());
        gate.onPaused();
        assertFalse(gate.onTimeUp());
        assertTrue(gate.onResumed());
    }

    @Test
    public void opensOnlyOnce() {
        SplashGate gate = new SplashGate();
        gate.onResumed();
        assertTrue(gate.onTimeUp());
        gate.onPaused();
        assertFalse(gate.onResumed());
        assertFalse(gate.onTimeUp());
    }
}
