package com.example.cupid.ui.common;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Thông báo "Tài khoản của bạn đã bị khóa", kèm lý do nếu admin có ghi. */
public final class AccountLockedDialog {

    private AccountLockedDialog() {
    }

    public static void show(@NonNull Context context, @Nullable String reason) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.account_locked_title)
                .setMessage(reason == null ? context.getString(R.string.account_locked_message)
                        : context.getString(R.string.account_locked_reason, reason))
                .setPositiveButton(R.string.action_close, null)
                .show();
    }
}
