package com.example.cupid.ui.splash;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentSplashBinding;
import com.example.cupid.ui.common.SystemBars;

/** 0. Start — shows the brand for a moment, then opens 1. Đăng nhập. */
public class SplashFragment extends Fragment {

    private static final long SPLASH_DURATION_MS = 2000;

    private FragmentSplashBinding binding;
    private ObjectAnimator pulse;
    private final Runnable openLogin = () -> {
        if (isAdded()) {
            NavHostFragment.findNavController(this).navigate(R.id.action_splash_to_login);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSplashBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.content, true, true);
        binding.logo.setAlpha(0f);
        binding.logo.setScaleX(0.92f);
        binding.logo.setScaleY(0.92f);
        binding.logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(600).start();

        pulse = ObjectAnimator.ofFloat(binding.loading, View.ALPHA, 1f, 0.35f);
        pulse.setDuration(700);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.start();

        view.postDelayed(openLogin, SPLASH_DURATION_MS);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.getRoot().removeCallbacks(openLogin);
        pulse.cancel();
        binding = null;
    }
}
