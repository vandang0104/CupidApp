package com.example.cupid.ui.common;

import android.content.Context;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cupid.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Scroll wheel used by the birthday picker (4.1). The centered row is large and rose,
 * neighbours fade out like in the design.
 */
public class WheelPicker extends RecyclerView {

    public interface OnValueChangeListener {
        void onValueChange(WheelPicker picker, int index);
    }

    private final int itemHeight;
    private final LinearLayoutManager layoutManager;
    private final LinearSnapHelper snapHelper = new LinearSnapHelper();
    private final WheelAdapter adapter = new WheelAdapter();
    private final Typeface regular;
    private final Typeface semibold;
    private final int roseColor;
    private final int mutedColor;
    private int selectedIndex;
    @Nullable
    private OnValueChangeListener listener;

    public WheelPicker(@NonNull Context context) {
        this(context, null);
    }

    public WheelPicker(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        itemHeight = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 52, getResources().getDisplayMetrics()));
        regular = ResourcesCompat.getFont(context, R.font.baloo2_regular);
        semibold = ResourcesCompat.getFont(context, R.font.baloo2_semibold);
        roseColor = ContextCompat.getColor(context, R.color.cupid_rose);
        mutedColor = ContextCompat.getColor(context, R.color.cupid_text_muted);

        layoutManager = new LinearLayoutManager(context);
        setLayoutManager(layoutManager);
        setAdapter(adapter);
        setClipToPadding(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setVerticalScrollBarEnabled(false);
        snapHelper.attachToRecyclerView(this);
        addOnScrollListener(new OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                styleRows();
            }

            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == SCROLL_STATE_IDLE) {
                    updateSelection();
                }
            }
        });
    }

    public void setOnValueChangeListener(@Nullable OnValueChangeListener listener) {
        this.listener = listener;
    }

    public void setItems(List<String> items, int selected) {
        adapter.setItems(items);
        selectedIndex = Math.max(0, Math.min(selected, items.size() - 1));
        layoutManager.scrollToPositionWithOffset(selectedIndex, 0);
        post(this::styleRows);
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // Padding lets the first and last rows reach the center line.
        int edge = Math.max(0, (h - itemHeight) / 2);
        if (getPaddingTop() != edge) {
            setPadding(0, edge, 0, edge);
            post(() -> {
                layoutManager.scrollToPositionWithOffset(selectedIndex, 0);
                post(this::styleRows);
            });
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        styleRows();
    }

    private void updateSelection() {
        View snap = snapHelper.findSnapView(layoutManager);
        if (snap == null) {
            return;
        }
        int position = getChildAdapterPosition(snap);
        if (position != NO_POSITION && position != selectedIndex) {
            selectedIndex = position;
            if (listener != null) {
                listener.onValueChange(this, position);
            }
        }
    }

    private void styleRows() {
        float center = getHeight() / 2f;
        for (int i = 0; i < getChildCount(); i++) {
            TextView row = (TextView) getChildAt(i);
            float rowCenter = (row.getTop() + row.getBottom()) / 2f;
            float distance = Math.abs(rowCenter - center) / itemHeight;
            if (distance < 0.5f) {
                applyStyle(row, 28, roseColor, semibold, 1f);
            } else if (distance < 1.5f) {
                applyStyle(row, 22, mutedColor, semibold, 0.6f);
            } else {
                applyStyle(row, 18, mutedColor, regular, 0.3f);
            }
        }
    }

    private static void applyStyle(TextView row, int sizeSp, int color, Typeface typeface, float alpha) {
        row.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        row.setTextColor(color);
        row.setTypeface(typeface);
        row.setAlpha(alpha);
    }

    private void scrollRowToCenter(View row) {
        int delta = (row.getTop() + row.getBottom()) / 2 - getHeight() / 2;
        smoothScrollBy(0, delta);
    }

    private final class WheelAdapter extends Adapter<ViewHolder> {
        private final List<String> items = new ArrayList<>();

        void setItems(List<String> values) {
            items.clear();
            items.addAll(values);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView row = new TextView(parent.getContext());
            row.setLayoutParams(new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, itemHeight));
            row.setGravity(Gravity.CENTER);
            row.setIncludeFontPadding(false);
            applyStyle(row, 18, mutedColor, regular, 0.3f);
            ViewHolder holder = new ViewHolder(row) {
            };
            row.setOnClickListener(v -> scrollRowToCenter(v));
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ((TextView) holder.itemView).setText(items.get(position));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}
