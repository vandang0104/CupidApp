package com.example.cupid.ui.onboarding;

import androidx.annotation.Nullable;

/** Ngày sinh chọn ở bước 4.1, chờ gửi cùng giới tính ở bước 4.2. */
public final class OnboardingData {

    @Nullable
    private static String birthDate;

    private OnboardingData() {
    }

    static void setBirthDate(String value) {
        birthDate = value;
    }

    @Nullable
    static String getBirthDate() {
        return birthDate;
    }

    public static void clear() {
        birthDate = null;
    }
}
