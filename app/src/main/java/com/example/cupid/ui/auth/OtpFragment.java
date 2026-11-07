package com.example.cupid.ui.auth;

import android.graphics.Paint;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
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
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.OtpSentResponse;
import com.example.cupid.data.model.SendOtpRequest;
import com.example.cupid.data.model.VerifyOtpRequest;
import com.example.cupid.data.model.VerifyOtpResponse;
import com.example.cupid.data.model.VerifyPasswordOtpResponse;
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
    private static final String ARG_RESEND_AFTER = "resend_after";
    private static final String STATE_RESEND_AT = "resend_at";
    private static final String STATE_DIGITS = "digits";
    private static final int CODE_LENGTH = 6;
    public static final int DEFAULT_RESEND_SECONDS = 60;

    private FragmentOtpBinding binding;
    private final EditText[] digits = new EditText[CODE_LENGTH];
    @Nullable
    private CountDownTimer resendTimer;
    // Mốc (elapsedRealtime) được gửi lại mã, nên xoay màn hình không làm đếm lại từ đầu.
    private long resendAt = 0;

    public static Bundle args(String mode, String email, int resendAfterSeconds) {
        Bundle args = new Bundle();
        args.putString(ARG_MODE, mode);
        args.putString(ARG_EMAIL, email);
        args.putInt(ARG_RESEND_AFTER, resendAfterSeconds);
        return args;
    }

    private boolean isRegister() {
        return MODE_REGISTER.equals(requireArguments().getString(ARG_MODE));
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            resendAt = savedInstanceState.getLong(STATE_RESEND_AT, 0);
        }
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

        binding.submit.setOnClickListener(v -> verify(nav));
        binding.resend.setOnClickListener(v -> resend());

        TextLinks.bind(binding.loginLink,
                isRegister() ? R.string.have_account : R.string.remembered_account,
                R.string.login_now,
                () -> nav.popBackStack(R.id.loginFragment, false));

        if (resendAt == 0) {
            resendAt = SystemClock.elapsedRealtime()
                    + requireArguments().getInt(ARG_RESEND_AFTER, DEFAULT_RESEND_SECONDS) * 1000L;
        }
        resumeResendCooldown();

        restoreDigits(savedInstanceState);
    }

    private void verify(NavController nav) {
        String otpCode = enteredCode();
        if (otpCode.length() < CODE_LENGTH || !binding.submit.isEnabled()) {
            return;
        }
        binding.submit.setEnabled(false);
        VerifyOtpRequest request = new VerifyOtpRequest(requireArguments().getString(ARG_EMAIL), otpCode);
        if (isRegister()) {
            ApiClient.getApiService(requireContext()).verifyOtp(request)
                    .enqueue(new ApiCallback<VerifyOtpResponse>(this) {
                        @Override
                        protected void onSuccess(@Nullable VerifyOtpResponse verified) {
                            updateSubmit();
                            Bundle args = new Bundle();
                            args.putString("registration_token", verified == null ? "" : verified.getRegistrationToken());
                            nav.navigate(R.id.action_otp_to_registerInfo, args);
                        }

                        @Override
                        protected void onError(@NonNull ApiError error) {
                            showVerifyError(error);
                        }
                    });
        } else {
            ApiClient.getApiService(requireContext()).verifyPasswordOtp(request)
                    .enqueue(new ApiCallback<VerifyPasswordOtpResponse>(this) {
                        @Override
                        protected void onSuccess(@Nullable VerifyPasswordOtpResponse verified) {
                            updateSubmit();
                            Bundle args = new Bundle();
                            args.putString("reset_token", verified == null ? "" : verified.getToken());
                            nav.navigate(R.id.action_otp_to_resetPassword, args);
                        }

                        @Override
                        protected void onError(@NonNull ApiError error) {
                            showVerifyError(error);
                        }
                    });
        }
    }

    private void showVerifyError(ApiError error) {
        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
        if (!error.is(ApiError.NETWORK)) {
            clearDigits(); // Mã đã sai hoặc hết hạn thì nhập lại từ đầu.
        }
        updateSubmit();
    }

    private void resend() {
        String email = requireArguments().getString(ARG_EMAIL);
        if (email == null || email.isEmpty()) {
            return;
        }
        binding.resend.setEnabled(false);
        SendOtpRequest request = new SendOtpRequest(email);
        ApiCallback<OtpSentResponse> callback = new ApiCallback<OtpSentResponse>(this) {
            @Override
            protected void onSuccess(@Nullable OtpSentResponse sent) {
                startCooldown(sent == null ? DEFAULT_RESEND_SECONDS : sent.getResendAfter());
                clearDigits();
                updateSubmit();
                Snackbar.make(binding.getRoot(), R.string.otp_resent, Snackbar.LENGTH_SHORT).show();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                Integer retryAfter = error.detailInt("retryAfter");
                if (retryAfter != null) {
                    startCooldown(retryAfter);
                } else {
                    binding.resend.setEnabled(true);
                }
                Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
            }
        };
        if (isRegister()) {
            ApiClient.getApiService(requireContext()).sendOtp(request).enqueue(callback);
        } else {
            ApiClient.getApiService(requireContext()).sendPasswordOtp(request).enqueue(callback);
        }
    }

    private void startCooldown(int seconds) {
        resendAt = SystemClock.elapsedRealtime() + seconds * 1000L;
        resumeResendCooldown();
    }

    private void resumeResendCooldown() {
        long remaining = resendAt - SystemClock.elapsedRealtime();
        startResendCooldown(Math.max(remaining, 0));
    }

    private String enteredCode() {
        StringBuilder code = new StringBuilder();
        for (EditText digit : digits) {
            code.append(digit.getText());
        }
        return code.toString();
    }

    private void clearDigits() {
        for (EditText digit : digits) {
            digit.setText(null);
        }
        digits[0].requestFocus();
    }

    /** Các ô số tạo bằng code không có id nên hệ thống không tự khôi phục khi xoay màn hình. */
    private void restoreDigits(@Nullable Bundle savedInstanceState) {
        String saved = savedInstanceState == null ? null : savedInstanceState.getString(STATE_DIGITS);
        int restored = 0;
        if (saved != null) {
            restored = Math.min(saved.length(), CODE_LENGTH);
            for (int i = 0; i < restored; i++) {
                digits[i].setText(saved.substring(i, i + 1));
            }
        }
        digits[Math.min(restored, CODE_LENGTH - 1)].requestFocus();
        updateSubmit();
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

    private void startResendCooldown(long durationMillis) {
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        binding.resend.setEnabled(false);
        binding.resend.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_hint));
        binding.resend.setPaintFlags(binding.resend.getPaintFlags() & ~Paint.UNDERLINE_TEXT_FLAG);
        resendTimer = new CountDownTimer(durationMillis, 1000) {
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
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_RESEND_AT, resendAt);
        if (binding != null) {
            outState.putString(STATE_DIGITS, enteredCode());
        }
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