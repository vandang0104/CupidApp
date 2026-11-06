package com.example.cupid.ui.onboarding;

import android.view.View;

import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.IncludeOnboardingActionsBinding;
import com.example.cupid.databinding.IncludeOnboardingHeaderBinding;
import com.example.cupid.ui.common.SystemBars;

/** Wires the shared header (progress + back) and footer (Tiếp tục / Bỏ qua) of onboarding steps. */
final class OnboardingSteps {

    static final int STEP_COUNT = 5;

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
        actions.skip.setOnClickListener(v -> nav.navigate(R.id.action_global_home));
    }
}
