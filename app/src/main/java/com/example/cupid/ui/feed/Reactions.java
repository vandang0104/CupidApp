package com.example.cupid.ui.feed;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Biểu tượng của 6 loại cảm xúc server hỗ trợ. */
public final class Reactions {

    private Reactions() {
    }

    @NonNull
    public static String emoji(@Nullable String type) {
        if (type == null) {
            return "❤️";
        }
        switch (type) {
            case "LIKE":
                return "👍";
            case "HAHA":
                return "😆";
            case "WOW":
                return "😮";
            case "SAD":
                return "😢";
            case "ANGRY":
                return "😡";
            case "LOVE":
            default:
                return "❤️";
        }
    }
}
