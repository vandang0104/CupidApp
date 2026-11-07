package com.example.cupid.ui.common;

import android.content.Context;

import androidx.annotation.DrawableRes;

import com.example.cupid.R;
import com.example.cupid.data.repo.InterestCatalog;
import com.google.android.material.chip.Chip;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Interest catalog, search and chip creation shared by 4.4, 5.1 and the "Thêm sở thích" sheet. */
public final class Interests {

    public static final int MAX_SELECTED = 5;
    private static final int DEFAULT_COUNT = 15;

    private Interests() {
    }

    /** Nhóm gợi ý đầu tiên ở 4.4: 15 mục đầu của server, chưa tải được thì dùng danh sách có sẵn. */
    public static List<String> defaults(Context context) {
        if (InterestCatalog.isLoaded()) {
            List<String> names = InterestCatalog.names();
            return names.subList(0, Math.min(DEFAULT_COUNT, names.size()));
        }
        return localDefaults(context);
    }

    private static List<String> localDefaults(Context context) {
        return Arrays.asList(context.getResources().getStringArray(R.array.interests_default));
    }

    public static List<String> catalog(Context context) {
        if (InterestCatalog.isLoaded()) {
            return InterestCatalog.names();
        }
        List<String> all = new ArrayList<>(localDefaults(context));
        all.addAll(Arrays.asList(context.getResources().getStringArray(R.array.interests_more)));
        return all;
    }

    /** Only "Cà phê", "Âm nhạc" and "Du lịch" have an icon in the design. */
    @DrawableRes
    public static int iconFor(Context context, String label) {
        int index = localDefaults(context).indexOf(label);
        if (index == 0) return R.drawable.ic_coffee;
        if (index == 1) return R.drawable.ic_music;
        if (index == 2) return R.drawable.ic_plane;
        return 0;
    }

    /** Lowercase, accent-free and without '#', so "#bóng" and "BONG" both match "Bóng đá". */
    public static String normalize(String value) {
        String noHash = value.replace("#", "").trim().toLowerCase(Locale.ROOT)
                .replace('đ', 'd');
        return Normalizer.normalize(noHash, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    public static boolean sameTag(String a, String b) {
        return normalize(a).equals(normalize(b));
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
