package com.example.cupid.ui.common;

import android.content.Context;

import com.example.cupid.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/**
 * Selectable interest chips (max 5) followed by a "Thêm" chip, used by 4.4 and 5.1.
 * The caller owns {@code selected}; this class edits it in place.
 */
public final class InterestPicker {

    private final ChipGroup group;
    private final List<String> selected;
    private final String moreLabel;
    private final int catalogLimit;
    private final Runnable onChanged;
    private final Runnable onMore;
    private List<String> customCatalog = null;

    public InterestPicker(ChipGroup group, List<String> selected, String moreLabel, int catalogLimit,
                          Runnable onChanged, Runnable onMore) {
        this.group = group;
        this.selected = selected;
        this.moreLabel = moreLabel;
        this.catalogLimit = catalogLimit;
        this.onChanged = onChanged;
        this.onMore = onMore;
    }

    public void setCatalog(List<String> values) {
        this.customCatalog = values;
        render();
    }

    public void setSelection(List<String> values) {
        selected.clear();
        selected.addAll(values);
        render();
    }

    public void render() {
        Context context = group.getContext();
        group.removeAllViews();

        List<String> defaults = customCatalog != null ? customCatalog : Interests.defaults(context);
        List<String> labels = new ArrayList<>(defaults.subList(0, Math.min(catalogLimit, defaults.size())));
        for (String item : selected) {
            if (indexOf(labels, item) < 0) {
                labels.add(item);
            }
        }

        for (String label : labels) {
            Chip chip = Interests.chip(context, label, true);
            chip.setChecked(indexOf(selected, label) >= 0);
            chip.setOnCheckedChangeListener((button, checked) -> {
                int index = indexOf(selected, label);
                if (checked && index < 0) {
                    if (selected.size() >= Interests.MAX_SELECTED) {
                        button.setChecked(false);
                        Snackbar.make(group, R.string.interests_limit, Snackbar.LENGTH_SHORT).show();
                        return;
                    }
                    selected.add(label);
                } else if (!checked && index >= 0) {
                    selected.remove(index);
                }
                onChanged.run();
            });
            group.addView(chip);
        }

        Chip more = Interests.chip(context, moreLabel, false);
        more.setOnClickListener(v -> onMore.run());
        group.addView(more);
        onChanged.run();
    }

    private static int indexOf(List<String> list, String label) {
        for (int i = 0; i < list.size(); i++) {
            if (Interests.sameTag(list.get(i), label)) {
                return i;
            }
        }
        return -1;
    }
}
