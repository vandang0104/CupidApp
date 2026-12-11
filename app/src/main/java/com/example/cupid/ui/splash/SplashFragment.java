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
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.databinding.FragmentSplashBinding;
import com.example.cupid.ui.common.SystemBars;

/** 0. Start — hiện logo một lúc, rồi vào thẳng app nếu còn phiên đăng nhập, không thì mở 1. Đăng nhập. */
public class SplashFragment extends Fragment {

    private static final long SPLASH_DURATION_MS = 2000;

    private FragmentSplashBinding binding;
    private ObjectAnimator pulse;

    private final SplashGate gate = new SplashGate();

    private final Runnable openNext = () -> {
        if (gate.onTimeUp()) {
            open();
        }
    };

    private void open() {
        if (isAdded()) {
            NavHostFragment.findNavController(this).navigate(nextAction());
        }
    }

    /** Mở app lúc màn hình khóa thì hết giờ khi màn chưa hiện: mở khóa (onResume) xong mới chuyển màn. */
    @Override
    public void onResume() {
        super.onResume();
        if (gate.onResumed()) {
            open();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        gate.onPaused();
    }

    private int nextAction() {
        TokenManager tokens = TokenManager.getInstance(requireContext());
        if (!tokens.isLoggedIn()) {
            return R.id.action_splash_to_login;
        }
        return tokens.isOnboardingCompleted() ? R.id.action_splash_to_home : R.id.action_splash_to_birthday;
    }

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

        view.postDelayed(openNext, SPLASH_DURATION_MS);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.getRoot().removeCallbacks(openNext);
        pulse.cancel();
        binding = null;
    }
}
