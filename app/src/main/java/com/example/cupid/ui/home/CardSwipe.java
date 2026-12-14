package com.example.cupid.ui.home;

/**
 * Tính toán khi kéo thẻ ở Khám phá (không phụ thuộc Android để test được): thả tay thì thẻ bay đi hay bật về,
 * thẻ nghiêng bao nhiêu, nhãn "Thích" / "Bỏ qua" hiện rõ đến đâu.
 */
final class CardSwipe {

    /** Kéo quá phần này của chiều rộng thẻ thì thả tay là thẻ bay đi. */
    static final float DISMISS_FRACTION = 0.3f;
    /** Góc nghiêng (độ) khi kéo hết một chiều rộng thẻ. */
    static final float MAX_ROTATION = 12f;

    private CardSwipe() {
    }

    /**
     * Hướng thẻ bay đi lúc thả tay: 1 = phải (thích), -1 = trái (bỏ qua), 0 = bật về giữa.
     * Kéo đủ xa thì bay; kéo ngắn nhưng hất nhanh cùng chiều (vận tốc ít nhất {@code flingVelocity}) cũng bay.
     */
    static int direction(float dx, float width, float velocityX, float flingVelocity) {
        if (width <= 0f || dx == 0f) {
            return 0;
        }
        int sign = dx > 0f ? 1 : -1;
        if (Math.abs(dx) >= width * DISMISS_FRACTION) {
            return sign;
        }
        if (flingVelocity > 0f && Math.abs(velocityX) >= flingVelocity && Math.signum(velocityX) == sign) {
            return sign;
        }
        return 0;
    }

    /** Thẻ nghiêng theo ngón tay, tối đa {@link #MAX_ROTATION} độ mỗi bên. */
    static float rotation(float dx, float width) {
        if (width <= 0f) {
            return 0f;
        }
        return clamp(dx / width, -1f, 1f) * MAX_ROTATION;
    }

    /** Độ rõ của nhãn (0 đến 1): rõ hẳn khi vừa kéo tới ngưỡng bay đi. */
    static float stampAlpha(float dx, float width) {
        if (width <= 0f) {
            return 0f;
        }
        return clamp(Math.abs(dx) / (width * DISMISS_FRACTION), 0f, 1f);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
