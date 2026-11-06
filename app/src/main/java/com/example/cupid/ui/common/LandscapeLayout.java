package com.example.cupid.ui.common;

import android.content.res.Configuration;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

/** Small layout tweaks for landscape that do not justify a second copy of a long layout. */
public final class LandscapeLayout {

    private LandscapeLayout() {
    }

    /**
     * A fixed footer eats too much of the short landscape screen, so there it scrolls with the
     * content instead. In portrait this does nothing.
     */
    public static void moveFooterIntoScroll(View footer, ViewGroup scrollContent) {
        int orientation = footer.getResources().getConfiguration().orientation;
        if (orientation != Configuration.ORIENTATION_LANDSCAPE) {
            return;
        }
        ((ViewGroup) footer.getParent()).removeView(footer);
        // The scroll content already has the side padding.
        footer.setPadding(0, footer.getPaddingTop(), 0, footer.getPaddingBottom());
        scrollContent.addView(footer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
}
