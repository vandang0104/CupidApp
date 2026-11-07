package com.example.cupid.ui.common;

import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;

import androidx.annotation.Nullable;

import com.example.cupid.R;
import com.google.android.material.textfield.TextInputLayout;

/** Form checks that show their message on the TextInputLayout itself. */
public final class Validators {

    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_LENGTH = 72;

    private Validators() {
    }

    public static String text(TextInputLayout layout) {
        Editable value = layout.getEditText() == null ? null : layout.getEditText().getText();
        return value == null ? "" : value.toString().trim();
    }

    public static boolean email(TextInputLayout layout) {
        String value = text(layout);
        if (value.isEmpty()) {
            return fail(layout, R.string.error_email_required);
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(value).matches()) {
            return fail(layout, R.string.error_email_invalid);
        }
        return pass(layout);
    }

    public static boolean required(TextInputLayout layout, int errorRes) {
        return text(layout).isEmpty() ? fail(layout, errorRes) : pass(layout);
    }

    public static boolean newPassword(TextInputLayout layout) {
        String value = text(layout);
        if (value.isEmpty()) {
            return fail(layout, R.string.error_password_required);
        }
        if (value.length() < MIN_PASSWORD_LENGTH) {
            return fail(layout, R.string.error_password_short);
        }
        if (value.length() > MAX_PASSWORD_LENGTH) {
            return fail(layout, R.string.error_password_long);
        }
        if (!hasUppercase(value) || !hasDigit(value)) {
            return fail(layout, R.string.error_password_case_digit);
        }
        return pass(layout);
    }

    /** Cùng luật với backend: chỉ tính chữ hoa A-Z và chữ số 0-9. */
    public static boolean hasUppercase(String password) {
        for (char c : password.toCharArray()) {
            if (c >= 'A' && c <= 'Z') return true;
        }
        return false;
    }

    public static boolean hasDigit(String password) {
        for (char c : password.toCharArray()) {
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }

    public static boolean matches(TextInputLayout confirm, TextInputLayout password) {
        if (text(confirm).isEmpty()) {
            return fail(confirm, R.string.error_password_required);
        }
        return text(confirm).equals(text(password))
                ? pass(confirm) : fail(confirm, R.string.error_password_mismatch);
    }

    /** Hides the error as soon as the user edits the field again. */
    public static void clearErrorOnEdit(TextInputLayout... layouts) {
        for (TextInputLayout layout : layouts) {
            if (layout.getEditText() == null) {
                continue;
            }
            layout.getEditText().addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    pass(layout);
                }

                @Override
                public void afterTextChanged(@Nullable Editable s) {
                }
            });
        }
    }

    private static boolean fail(TextInputLayout layout, int errorRes) {
        layout.setError(layout.getContext().getString(errorRes));
        return false;
    }

    private static boolean pass(TextInputLayout layout) {
        layout.setError(null);
        layout.setErrorEnabled(false);
        return true;
    }
}
