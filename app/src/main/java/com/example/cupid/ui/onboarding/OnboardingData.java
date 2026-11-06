package com.example.cupid.ui.onboarding;

import com.example.cupid.data.model.UpdateProfileRequest;

/** Quản lý dữ liệu tạm thời xuyên suốt các bước Onboarding. */
public class OnboardingData {
    private static final UpdateProfileRequest instance = new UpdateProfileRequest();

    public static UpdateProfileRequest getInstance() {
        return instance;
    }
}