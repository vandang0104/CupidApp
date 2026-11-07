package com.example.cupid.ui.onboarding;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.UpdateProfileRequest;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.IncludeOnboardingActionsBinding;
import com.example.cupid.databinding.IncludeOnboardingHeaderBinding;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

/** Wires the shared header (progress + back) and footer (Tiếp tục / Bỏ qua) of onboarding steps. */
final class OnboardingSteps {

    static final int STEP_COUNT = 5;

    /** Ngày sinh (1) và giới tính (2) là bắt buộc; từ bước 3 mới được bỏ qua. */
    private static final int FIRST_SKIPPABLE_STEP = 3;

    private OnboardingSteps() {
    }

    static void bind(Fragment fragment, View root, IncludeOnboardingHeaderBinding header,
                     IncludeOnboardingActionsBinding actions, int step) {
        NavController nav = NavHostFragment.findNavController(fragment);
        SystemBars.applyPadding(root, true, true);
        View[] segments = {header.step1, header.step2, header.step3, header.step4, header.step5};
        for (int i = 0; i < STEP_COUNT; i++) {
            segments[i].setActivated(i < step);
        }
        header.back.setVisibility(step > 1 ? View.VISIBLE : View.INVISIBLE);
        header.back.setOnClickListener(v -> nav.popBackStack());
        actions.skip.setVisibility(step >= FIRST_SKIPPABLE_STEP ? View.VISIBLE : View.GONE);
        actions.skip.setOnClickListener(v -> nav.navigate(R.id.action_global_home));
    }

    /**
     * Lưu ngay dữ liệu của bước hiện tại, nên thoát giữa chừng cũng không mất các bước trước.
     * Lỗi thì ở lại bước này và báo cho người dùng.
     */
    static void save(Fragment fragment, View next, UpdateProfileRequest request, Runnable onSaved) {
        next.setEnabled(false);
        ApiClient.getApiService(fragment.requireContext()).updateProfile(request)
                .enqueue(savedCallback(fragment, next, onSaved));
    }

    static ApiCallback<UserProfileResponse> savedCallback(Fragment fragment, View next, Runnable onSaved) {
        return new ApiCallback<UserProfileResponse>(fragment) {
            @Override
            protected void onSuccess(@Nullable UserProfileResponse me) {
                next.setEnabled(true);
                ProfileRepository.update(fragment.requireContext(), me);
                onSaved.run();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                next.setEnabled(true);
                Snackbar.make(next, error.getMessage(), Snackbar.LENGTH_LONG).show();
            }
        };
    }
}
