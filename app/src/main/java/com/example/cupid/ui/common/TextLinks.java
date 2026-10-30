package com.example.cupid.ui.common;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.MetricAffectingSpan;
import android.text.style.UnderlineSpan;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.cupid.R;

/** "Đã có tài khoản? Đăng nhập ngay!" style links: muted prefix + underlined rose action. */
public final class TextLinks {

    private TextLinks() {
    }

    public static void bind(TextView view, @StringRes int prefix, @StringRes int action,
                            Runnable onClick) {
        Context context = view.getContext();
        SpannableStringBuilder text = new SpannableStringBuilder(context.getString(prefix));
        int start = text.length();
        text.append(context.getString(action));
        int end = text.length();
        text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(context, R.color.cupid_rose)),
                start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Typeface semibold = ResourcesCompat.getFont(context, R.font.inter_semibold);
        if (semibold != null) {
            text.setSpan(new TypefaceSpanCompat(semibold), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        view.setText(text);
        view.setOnClickListener(v -> onClick.run());
    }

    /** TypefaceSpan(Typeface) needs API 28; this works on minSdk 24. */
    static final class TypefaceSpanCompat extends MetricAffectingSpan {
        private final Typeface typeface;

        TypefaceSpanCompat(Typeface typeface) {
            this.typeface = typeface;
        }

        @Override
        public void updateDrawState(@NonNull TextPaint paint) {
            paint.setTypeface(typeface);
        }

        @Override
        public void updateMeasureState(@NonNull TextPaint paint) {
            paint.setTypeface(typeface);
        }
    }
}
