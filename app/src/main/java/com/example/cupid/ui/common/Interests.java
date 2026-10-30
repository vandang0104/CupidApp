package com.example.cupid.ui.common;

import android.content.Context;

import androidx.annotation.DrawableRes;

import com.example.cupid.R;
import com.google.android.material.chip.Chip;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Interest catalog, search and chip creation shared by 4.4, 5.1 and the "Thêm sở thích" sheet. */
public final class Interests {

    public static final int MAX_SELECTED = 5;
    public static final int MAX_TAG_LENGTH = 20;

    private Interests() {
    }

    public static List<String> defaults(Context context) {
        return Arrays.asList(context.getResources().getStringArray(R.array.interests_default));
    }

    public static List<String> catalog(Context context) {
        List<String> all = new ArrayList<>(defaults(context));
        all.addAll(Arrays.asList(context.getResources().getStringArray(R.array.interest_hashtags)));
        return all;
    }

    /** Only "Cà phê", "Âm nhạc" and "Du lịch" have an icon in the design. */
    @DrawableRes
    public static int iconFor(Context context, String label) {
        List<String> defaults = defaults(context);
        int index = defaults.indexOf(label);
        if (index == 0) return R.drawable.ic_coffee;
        if (index == 1) return R.drawable.ic_music;
        if (index == 2) return R.drawable.ic_plane;
        return 0;
    }

    /** Lowercase, accent-free and without '#', so "#Bong" matches "#bóng đá". */
    public static String normalize(String value) {
        String noHash = value.replace("#", "").trim().toLowerCase(Locale.ROOT)
                .replace('đ', 'd');
        return Normalizer.normalize(noHash, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    public static boolean sameTag(String a, String b) {
        return normalize(a).equals(normalize(b));
    }

    /** A typed tag is valid when it has 1–2 words and at most 20 characters. */
    public static boolean isValidTag(String raw) {
        String value = raw.replace("#", "").trim();
        if (value.isEmpty() || value.length() > MAX_TAG_LENGTH) {
            return false;
        }
        return value.split("\\s+").length <= 2;
    }

    public static String asTag(String raw) {
        return "#" + raw.replace("#", "").trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public static Chip chip(Context context, String label, boolean checkable) {
        Chip chip = new Chip(context);
        chip.setText(label);
        chip.setCheckable(checkable);
        int icon = iconFor(context, label);
        if (icon != 0) {
            chip.setChipIconResource(icon);
            chip.setChipIconVisible(true);
        }
        return chip;
    }

    /** A chip that always looks selected but does not toggle (active filters, shared interests). */
    public static Chip badge(Context context, String label) {
        Chip chip = chip(context, label, true);
        chip.setChipIconVisible(false);
        chip.setChecked(true);
        chip.setClickable(false);
        chip.setFocusable(false);
        return chip;
    }
}
