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
import com.example.cupid.data.model.ResetPasswordRequest;
import com.example.cupid.databinding.FragmentResetPasswordBinding;
import com.example.cupid.ui.common.Session;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.example.cupid.ui.common.Validators;
import com.google.android.material.snackbar.Snackbar;

/** 3.2 Cập nhật mật khẩu */
public class ResetPasswordFragment extends Fragment {

    private FragmentResetPasswordBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentResetPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NavController nav = NavHostFragment.findNavController(this);
        SystemBars.applyPadding(binding.scroll, true, true);
        Validators.clearErrorOnEdit(binding.passwordLayout, binding.confirmPasswordLayout);
        binding.back.setOnClickListener(v -> nav.popBackStack());
        binding.confirmPassword.setOnEditorActionListener((v, actionId, event) -> {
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
        boolean valid = Validators.newPassword(binding.passwordLayout);
        valid &= Validators.matches(binding.confirmPasswordLayout, binding.passwordLayout);
        if (!valid || !binding.submit.isEnabled()) {
            return;
        }
        NavController nav = NavHostFragment.findNavController(this);
        String resetToken = getArguments() != null ? getArguments().getString("reset_token", "") : "";
        ResetPasswordRequest request = new ResetPasswordRequest(resetToken, Validators.text(binding.passwordLayout));
        binding.submit.setEnabled(false);
        ApiClient.getApiService(requireContext()).resetPassword(request).enqueue(new ApiCallback<Void>(this) {
            @Override
            protected void onSuccess(@Nullable Void nothing) {
                binding.submit.setEnabled(true);
                // Server đã đăng xuất mọi thiết bị, nên phải đăng nhập lại bằng mật khẩu mới.
                Session.clear(requireContext());
                nav.navigate(R.id.action_resetPassword_to_resetSuccess);
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                binding.submit.setEnabled(true);
                String passwordProblem = error.fieldMessage("newPassword");
                if (passwordProblem != null) {
                    binding.passwordLayout.setError(passwordProblem);
                } else if (error.is("INVALID_TOKEN") || error.is("TOKEN_EXPIRED")) {
                    Snackbar.make(requireActivity().findViewById(android.R.id.content),
                            error.getMessage(), Snackbar.LENGTH_LONG).show();
                    nav.popBackStack(R.id.forgotPasswordFragment, false);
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
