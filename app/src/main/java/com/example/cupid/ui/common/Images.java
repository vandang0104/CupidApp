package com.example.cupid.ui.common;

import android.widget.ImageView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.example.cupid.R;

/** Tải ảnh từ URL của server vào ImageView. */
public final class Images {

    private Images() {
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
