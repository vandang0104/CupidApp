package com.example.cupid.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.LoginRequest;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.databinding.FragmentLoginBinding;
import com.example.cupid.ui.common.AccountLockedDialog;
import com.example.cupid.ui.common.Session;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.example.cupid.ui.common.Validators;
import com.google.android.material.snackbar.Snackbar;

/** 1. Đăng nhập */
public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        Validators.clearErrorOnEdit(binding.emailLayout, binding.passwordLayout);
        binding.password.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        binding.submit.setOnClickListener(v -> submit());
        binding.forgotPassword.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_login_to_forgotPassword));
        TextLinks.bind(binding.registerLink, R.string.login_no_account, R.string.login_register_now,
                () -> NavHostFragment.findNavController(this).navigate(R.id.action_login_to_registerEmail));
    }

    private void submit() {
        boolean valid = Validators.email(binding.emailLayout);
        valid &= Validators.required(binding.passwordLayout, R.string.error_password_required);
        if (!valid || !binding.submit.isEnabled()) {
            return;
        }
        binding.submit.setEnabled(false);
        LoginRequest request = new LoginRequest(Validators.text(binding.emailLayout),
                Validators.text(binding.passwordLayout));
        ApiClient.getApiService(requireContext()).login(request).enqueue(new ApiCallback<LoginResponse>(this) {
            @Override
            protected void onSuccess(@Nullable LoginResponse auth) {
                binding.submit.setEnabled(true);
                if (auth == null) {
                    onError(ApiError.parse(200, null));
                    return;
                }
                Session.start(requireContext(), auth);
                // Tài khoản chưa có ngày sinh và giới tính thì phải hoàn tất hồ sơ trước khi vào Khám phá.
                NavHostFragment.findNavController(LoginFragment.this).navigate(auth.isOnboardingCompleted()
                        ? R.id.action_login_to_home : R.id.action_login_to_birthday);
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                binding.submit.setEnabled(true);
                if (error.is("INVALID_CREDENTIALS")) {
                    binding.passwordLayout.setError(error.getMessage());
                } else if (error.is(ApiError.ACCOUNT_LOCKED)) {
                    AccountLockedDialog.show(requireContext(), error.detailString("reason"));
                } else {
                    Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
