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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.model.SendOtpRequest;
import com.example.cupid.data.model.VerifyOtpRequest;
import com.example.cupid.data.model.VerifyOtpResponse;
import com.example.cupid.data.model.VerifyPasswordOtpResponse;
import com.example.cupid.databinding.FragmentOtpBinding;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.google.android.material.snackbar.Snackbar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 2.1 / 3.1 Xác minh OTP — one screen for both the sign-up and the password-reset flow. */
public class OtpFragment extends Fragment {

    public static final String MODE_REGISTER = "register";
    public static final String MODE_RESET = "reset";
    private static final String ARG_MODE = "mode";
    private static final String ARG_EMAIL = "email";
    private static final String STATE_RESEND_TIMESTAMP = "resend_timestamp";
    private static final int CODE_LENGTH = 6;
    private static final long RESEND_COOLDOWN_MS = 60_000;

    private FragmentOtpBinding binding;
    private final EditText[] digits = new EditText[CODE_LENGTH];
    @Nullable
    private CountDownTimer resendTimer;
    private long lastResendTimestamp = 0;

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
            lastResendTimestamp = savedInstanceState.getLong(STATE_RESEND_TIMESTAMP, 0);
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
            String email = requireArguments().getString(ARG_EMAIL);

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

            if (isRegister()) {
                ApiClient.getApiService(requireContext()).verifyOtp(request).enqueue(new Callback<VerifyOtpResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<VerifyOtpResponse> call, @NonNull Response<VerifyOtpResponse> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful() && response.body() != null) {
                            String regToken = response.body().getRegistrationToken();
                            Toast.makeText(requireContext(), "Xác thực OTP thành công!", Toast.LENGTH_SHORT).show();
                            Bundle args = new Bundle();
                            args.putString("registration_token", regToken);
                            nav.navigate(R.id.action_otp_to_registerInfo, args);
                        } else {
                            Toast.makeText(requireContext(), "Mã OTP không chính xác hoặc đã hết hạn!", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<VerifyOtpResponse> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                ApiClient.getApiService(requireContext()).verifyPasswordOtp(request).enqueue(new Callback<VerifyPasswordOtpResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<VerifyPasswordOtpResponse> call, @NonNull Response<VerifyPasswordOtpResponse> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful() && response.body() != null) {
                            String resetToken = response.body().getToken();
                            Toast.makeText(requireContext(), "Xác thực OTP thành công!", Toast.LENGTH_SHORT).show();
                            Bundle args = new Bundle();
                            args.putString("reset_token", resetToken);
                            nav.navigate(R.id.action_otp_to_resetPassword, args);
                        } else {
                            Toast.makeText(requireContext(), "Mã OTP không chính xác hoặc đã hết hạn!", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<VerifyPasswordOtpResponse> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });

        binding.resend.setOnClickListener(v -> {
            String email = requireArguments().getString(ARG_EMAIL);
            if (email == null || email.isEmpty()) {
                return;
            }
            lastResendTimestamp = SystemClock.elapsedRealtime();
            startResendCooldown(RESEND_COOLDOWN_MS);

            if (isRegister()) {
                SendOtpRequest request = new SendOtpRequest(email);
                ApiClient.getApiService(requireContext()).sendOtp(request).enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                        if (response.isSuccessful() && isAdded()) {
                            Snackbar.make(v, R.string.otp_resent, Snackbar.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                    }
                });
            } else {
                SendOtpRequest request = new SendOtpRequest(email);
                ApiClient.getApiService(requireContext()).sendPasswordOtp(request).enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                        if (response.isSuccessful() && isAdded()) {
                            Snackbar.make(v, R.string.otp_resent, Snackbar.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                    }
                });
            }
        });

        TextLinks.bind(binding.loginLink,
                isRegister() ? R.string.have_account : R.string.remembered_account,
                R.string.login_now,
                () -> nav.popBackStack(R.id.loginFragment, false));

        long elapsed = lastResendTimestamp == 0 ? RESEND_COOLDOWN_MS : (SystemClock.elapsedRealtime() - lastResendTimestamp);
        if (lastResendTimestamp == 0 || elapsed >= RESEND_COOLDOWN_MS) {
            lastResendTimestamp = SystemClock.elapsedRealtime();
            startResendCooldown(RESEND_COOLDOWN_MS);
        } else {
            startResendCooldown(RESEND_COOLDOWN_MS - elapsed);
        }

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
        outState.putLong(STATE_RESEND_TIMESTAMP, lastResendTimestamp);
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