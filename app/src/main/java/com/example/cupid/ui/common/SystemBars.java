package com.example.cupid.ui.common;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Pads a view so its content clears the status bar, navigation bar and keyboard. */
public final class SystemBars {

    private SystemBars() {
    }

    public static void applyPadding(View view, boolean top, boolean bottom) {
        int baseTop = view.getPaddingTop();
        int baseBottom = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(
                    v.getPaddingLeft(),
                    baseTop + (top ? bars.top : 0),
                    v.getPaddingRight(),
                    baseBottom + (bottom ? Math.max(bars.bottom, ime.bottom) : 0));
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(view);
    }
}
