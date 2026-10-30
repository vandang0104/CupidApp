package com.example.cupid.ui.auth;

import android.view.View;
import android.view.animation.OvershootInterpolator;

/** Small pop-in for the green check on the success screens. */
final class SuccessAnimation {

    private SuccessAnimation() {
    }

    static void play(View check) {
        check.setScaleX(0.6f);
        check.setScaleY(0.6f);
        check.setAlpha(0f);
        check.animate()
                .scaleX(1f).scaleY(1f).alpha(0.9f)
                .setStartDelay(150)
                .setDuration(450)
                .setInterpolator(new OvershootInterpolator(1.6f))
                .start();
    }
}
