package com.example.cupid.ui.auth;

import android.graphics.Paint;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentOtpBinding;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.google.android.material.snackbar.Snackbar;

/** 2.1 / 3.1 Xác minh OTP — one screen for both the sign-up and the password-reset flow. */
public class OtpFragment extends Fragment {

    public static final String MODE_REGISTER = "register";
    public static final String MODE_RESET = "reset";
    private static final String ARG_MODE = "mode";
    private static final String ARG_EMAIL = "email";
    private static final int CODE_LENGTH = 6;
    private static final long RESEND_COOLDOWN_MS = 60_000;

    private FragmentOtpBinding binding;
    private final EditText[] digits = new EditText[CODE_LENGTH];
    @Nullable
    private CountDownTimer resendTimer;

    public static Bundle args(String mode, String email) {
        Bundle args = new Bundle();
        args.putString(ARG_MODE, mode);
        args.putString(ARG_EMAIL, email);
        return args;
    }

    private boolean isRegister() {
        return MODE_REGISTER.equals(requireArguments().getString(ARG_MODE));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOtpBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NavController nav = NavHostFragment.findNavController(this);
        SystemBars.applyPadding(binding.scroll, true, true);
        binding.back.setOnClickListener(v -> nav.popBackStack());
        buildDigitBoxes();

        binding.submit.setOnClickListener(v -> {
            // TODO: gửi mã OTP lên backend để xác minh.
            nav.navigate(isRegister() ? R.id.action_otp_to_registerInfo : R.id.action_otp_to_resetPassword);
        });
        binding.resend.setOnClickListener(v -> {
            // TODO: gọi API gửi lại OTP.
            Snackbar.make(v, R.string.otp_resent, Snackbar.LENGTH_SHORT).show();
            startResendCooldown();
        });
        TextLinks.bind(binding.loginLink,
                isRegister() ? R.string.have_account : R.string.remembered_account,
                R.string.login_now,
                () -> nav.popBackStack(R.id.loginFragment, false));

        startResendCooldown();
        digits[0].requestFocus();
    }

    private void buildDigitBoxes() {
        LayoutInflater inflater = getLayoutInflater();
        for (int i = 0; i < CODE_LENGTH; i++) {
            EditText box = (EditText) inflater.inflate(R.layout.item_otp_digit, binding.otpBoxes, false);
            box.setContentDescription(getString(R.string.otp_digit, i + 1));
            final int index = i;
            box.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    if (s.length() == 1 && index < CODE_LENGTH - 1) {
                        digits[index + 1].requestFocus();
                    }
                    updateSubmit();
                }
            });
            box.setOnKeyListener((v, keyCode, event) -> {
                boolean backspaceOnEmpty = keyCode == KeyEvent.KEYCODE_DEL
                        && event.getAction() == KeyEvent.ACTION_DOWN
                        && box.getText().length() == 0 && index > 0;
                if (backspaceOnEmpty) {
                    digits[index - 1].setText(null);
                    digits[index - 1].requestFocus();
                    return true;
                }
                return false;
            });
            digits[i] = box;
            binding.otpBoxes.addView(box);
        }
    }

    private void updateSubmit() {
        boolean complete = true;
        for (EditText digit : digits) {
            complete &= digit != null && digit.getText().length() == 1;
        }
        binding.submit.setEnabled(complete);
    }

    private void startResendCooldown() {
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        binding.resend.setEnabled(false);
        binding.resend.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_hint));
        binding.resend.setPaintFlags(binding.resend.getPaintFlags() & ~Paint.UNDERLINE_TEXT_FLAG);
        resendTimer = new CountDownTimer(RESEND_COOLDOWN_MS, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (binding != null) {
                    int seconds = (int) Math.ceil(millisUntilFinished / 1000.0);
                    binding.resend.setText(getString(R.string.otp_resend_in, seconds));
                }
            }

            @Override
            public void onFinish() {
                if (binding != null) {
                    binding.resend.setEnabled(true);
                    binding.resend.setText(R.string.otp_resend);
                    binding.resend.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_primary));
                    binding.resend.setPaintFlags(
                            binding.resend.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
                }
            }
        }.start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        binding = null;
    }
}
