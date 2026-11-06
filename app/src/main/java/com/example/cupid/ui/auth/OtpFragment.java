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
import com.example.cupid.data.model.SendOtpRequest;
import com.example.cupid.data.model.VerifyOtpResponse;
import com.example.cupid.databinding.FragmentOtpBinding;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.google.android.material.snackbar.Snackbar;

import android.widget.Toast;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.model.VerifyOtpRequest;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 2.1 / 3.1 Xác minh OTP — one screen for both the sign-up and the password-reset flow. */
public class OtpFragment extends Fragment {

    public static final String MODE_REGISTER = "register";
    public static final String MODE_RESET = "reset";
    private static final String ARG_MODE = "mode";
    private static final String ARG_EMAIL = "email";
    private static final int CODE_LENGTH = 6;
    private static final long RESEND_COOLDOWN_MS = 60_000;
    private static final String STATE_DIGITS = "digits";
    private static final String STATE_RESEND_ENDS_AT = "resend_ends_at";

    private FragmentOtpBinding binding;
    private final EditText[] digits = new EditText[CODE_LENGTH];
    @Nullable
    private CountDownTimer resendTimer;
    private long resendEndsAt;
    @Nullable
    private String restoredDigits;

    public static Bundle args(String mode, String email) {
        Bundle args = new Bundle();
        args.putString(ARG_MODE, mode);
        args.putString(ARG_EMAIL, email);
        return args;
    }

    private boolean isRegister() {
        return MODE_REGISTER.equals(requireArguments().getString(ARG_MODE));
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            restoredDigits = savedInstanceState.getString(STATE_DIGITS);
            resendEndsAt = savedInstanceState.getLong(STATE_RESEND_ENDS_AT);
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

        binding.submit.setOnClickListener(v -> {
            // 1. Lấy email đã được truyền từ màn trước sang
            String email = requireArguments().getString(ARG_EMAIL);

            // 2. Gom 6 ô chữ số OTP thành một chuỗi hoàn chỉnh
            StringBuilder sb = new StringBuilder();
            for (EditText digit : digits) {
                if (digit != null) {
                    sb.append(digit.getText().toString());
                }
            }
            String otpCode = sb.toString();

            if (otpCode.length() < 6) {
                Toast.makeText(requireContext(), "Vui lòng nhập đủ 6 số OTP", Toast.LENGTH_SHORT).show();
                return;
            }

            VerifyOtpRequest request = new VerifyOtpRequest(email, otpCode);

            // 3. Gọi API Xác thực OTP
            ApiClient.getApiService(requireContext()).verifyOtp(request).enqueue(new Callback<VerifyOtpResponse>() {
                @Override
                public void onResponse(@NonNull Call<VerifyOtpResponse> call, @NonNull Response<VerifyOtpResponse> response) {
                    if (!isAdded()) {
                        return;
                    }
                    if (response.isSuccessful() && response.body() != null) {
                        // Lấy registrationToken server trả về
                        String regToken = response.body().getRegistrationToken();

                        Toast.makeText(requireContext(), "Xác thực OTP thành công!", Toast.LENGTH_SHORT).show();

                        // Đóng gói registrationToken để truyền sang màn nhập Họ tên & Mật khẩu
                        Bundle args = new Bundle();
                        args.putString("registration_token", regToken);

                        // Chuyển màn hình phù hợp (Register hoặc Reset password)
                        if (isRegister()) {
                            nav.navigate(R.id.action_otp_to_registerInfo, args);
                        } else {
                            nav.navigate(R.id.action_otp_to_resetPassword, args);
                        }
                    } else {
                        Toast.makeText(requireContext(), "Mã OTP không chính xác hoặc đã hết hạn!", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<VerifyOtpResponse> call, @NonNull Throwable t) {
                    if (!isAdded()) {
                        return;
                    }
                    Toast.makeText(requireContext(), "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
        binding.resend.setOnClickListener(v -> {
            // Lấy email từ arguments
            String email = requireArguments().getString(ARG_EMAIL);
            if (email == null || email.isEmpty()) {
                Toast.makeText(requireContext(), "Không tìm thấy email", Toast.LENGTH_SHORT).show();
                return;
            }

            SendOtpRequest request = new SendOtpRequest(email);

            // Gọi API gửi lại OTP
            ApiClient.getApiService(requireContext()).sendOtp(request).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                    if (!isAdded()) {
                        return;
                    }
                    if (response.isSuccessful()) {
                        Snackbar.make(v, R.string.otp_resent, Snackbar.LENGTH_SHORT).show();
                        startResendCooldown(RESEND_COOLDOWN_MS); // Bắt đầu đếm ngược 60 giây lại từ đầu
                    } else {
                        Toast.makeText(requireContext(), "Không thể gửi lại mã OTP, vui lòng thử lại!", Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                    if (!isAdded()) {
                        return;
                    }
                    Toast.makeText(requireContext(), "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
        TextLinks.bind(binding.loginLink,
                isRegister() ? R.string.have_account : R.string.remembered_account,
                R.string.login_now,
                () -> nav.popBackStack(R.id.loginFragment, false));

        resumeResendCooldown();
        restoreDigits();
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

    /** The digit boxes are added in code and have no ids, so Android cannot restore them itself. */
    private void restoreDigits() {
        int filled = 0;
        if (restoredDigits != null) {
            for (; filled < restoredDigits.length() && filled < CODE_LENGTH; filled++) {
                digits[filled].setText(String.valueOf(restoredDigits.charAt(filled)));
            }
            restoredDigits = null;
        }
        digits[Math.min(filled, CODE_LENGTH - 1)].requestFocus();
    }

    /** Keeps the countdown running through a rotation instead of restarting it from 60 seconds. */
    private void resumeResendCooldown() {
        if (resendEndsAt == 0) {
            startResendCooldown(RESEND_COOLDOWN_MS);
            return;
        }
        long remaining = resendEndsAt - SystemClock.elapsedRealtime();
        if (remaining > 0) {
            startResendCooldown(remaining);
        } else {
            showResendReady();
        }
    }

    private void showResendReady() {
        binding.resend.setEnabled(true);
        binding.resend.setText(R.string.otp_resend);
        binding.resend.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_primary));
        binding.resend.setPaintFlags(binding.resend.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
    }

    private void updateSubmit() {
        boolean complete = true;
        for (EditText digit : digits) {
            complete &= digit != null && digit.getText().length() == 1;
        }
        binding.submit.setEnabled(complete);
    }

    private void startResendCooldown(long durationMs) {
        resendEndsAt = SystemClock.elapsedRealtime() + durationMs;
        if (resendTimer != null) {
            resendTimer.cancel();
        }
        binding.resend.setEnabled(false);
        binding.resend.setTextColor(ContextCompat.getColor(requireContext(), R.color.cupid_text_hint));
        binding.resend.setPaintFlags(binding.resend.getPaintFlags() & ~Paint.UNDERLINE_TEXT_FLAG);
        resendTimer = new CountDownTimer(durationMs, 1000) {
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
                    showResendReady();
                }
            }
        }.start();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        StringBuilder typed = new StringBuilder();
        for (EditText digit : digits) {
            if (digit != null) {
                typed.append(digit.getText());
            }
        }
        outState.putString(STATE_DIGITS, typed.toString());
        outState.putLong(STATE_RESEND_ENDS_AT, resendEndsAt);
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
