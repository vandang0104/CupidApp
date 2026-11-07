package com.example.cupid.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.OtpSentResponse;
import com.example.cupid.data.model.SendOtpRequest;
import com.example.cupid.databinding.FragmentForgotPasswordBinding;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.example.cupid.ui.common.Validators;
import com.google.android.material.snackbar.Snackbar;

/** 3. Quên mật khẩu */
public class ForgotPasswordFragment extends Fragment {

    private FragmentForgotPasswordBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentForgotPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NavController nav = NavHostFragment.findNavController(this);
        SystemBars.applyPadding(binding.scroll, true, true);
        Validators.clearErrorOnEdit(binding.emailLayout);
        binding.back.setOnClickListener(v -> nav.popBackStack());
        binding.email.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        binding.submit.setOnClickListener(v -> submit());
        TextLinks.bind(binding.loginLink, R.string.remembered_account, R.string.login_now,
                () -> nav.popBackStack(R.id.loginFragment, false));
    }

    private void submit() {
        if (!Validators.email(binding.emailLayout) || !binding.submit.isEnabled()) {
            return;
        }
        binding.submit.setEnabled(false);
        String email = Validators.text(binding.emailLayout);
        ApiClient.getApiService(requireContext()).sendPasswordOtp(new SendOtpRequest(email))
                .enqueue(new ApiCallback<OtpSentResponse>(this) {
                    @Override
                    protected void onSuccess(@Nullable OtpSentResponse sent) {
                        binding.submit.setEnabled(true);
                        openOtp(email, sent == null ? OtpFragment.DEFAULT_RESEND_SECONDS : sent.getResendAfter());
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        binding.submit.setEnabled(true);
                        Integer retryAfter = error.detailInt("retryAfter");
                        if (error.is("OTP_TOO_SOON") && retryAfter != null) {
                            openOtp(email, retryAfter);
                        } else if (error.is("EMAIL_NOT_FOUND") || error.is(ApiError.VALIDATION_ERROR)) {
                            binding.emailLayout.setError(error.getMessage());
                        } else {
                            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void openOtp(String email, int resendAfterSeconds) {
        NavHostFragment.findNavController(this).navigate(R.id.action_forgotPassword_to_otp,
                OtpFragment.args(OtpFragment.MODE_RESET, email, resendAfterSeconds));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
