package com.example.cupid.ui.common;

import android.widget.ImageView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.example.cupid.R;

/** Tải ảnh từ URL của server vào ImageView. */
public final class Images {

    private Images() {
    }

    /** Tải sẵn vào bộ nhớ đệm để ảnh hiện ngay khi tới lượt. */
    public static void preload(ImageView view, @Nullable String url) {
        if (url != null && view.getWidth() > 0 && view.getHeight() > 0) {
            Glide.with(view).load(url).centerCrop().preload(view.getWidth(), view.getHeight());
        }
    }

    public static void load(ImageView view, @Nullable String url) {
        Glide.with(view)
                .load(url)
                .placeholder(R.color.cupid_blush)
                .error(R.color.cupid_blush)
                .fallback(R.color.cupid_blush)
                .centerCrop()
                .into(view);
    }
}
