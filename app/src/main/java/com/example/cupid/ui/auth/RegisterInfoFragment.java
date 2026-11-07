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
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.model.RegisterRequest;
import com.example.cupid.databinding.FragmentRegisterInfoBinding;
import com.example.cupid.ui.common.Session;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.example.cupid.ui.common.Validators;
import com.google.android.material.snackbar.Snackbar;

/** 2.2 Đăng ký tài khoản */
public class RegisterInfoFragment extends Fragment {

    private FragmentRegisterInfoBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterInfoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NavController nav = NavHostFragment.findNavController(this);
        SystemBars.applyPadding(binding.scroll, true, true);
        Validators.clearErrorOnEdit(binding.fullNameLayout, binding.passwordLayout,
                binding.confirmPasswordLayout);
        binding.back.setOnClickListener(v -> nav.popBackStack());
        binding.confirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        binding.submit.setOnClickListener(v -> submit());
        TextLinks.bind(binding.loginLink, R.string.have_account, R.string.login_now,
                () -> nav.popBackStack(R.id.loginFragment, false));
    }

    private void submit() {
        boolean valid = Validators.required(binding.fullNameLayout, R.string.error_name_required);
        valid &= Validators.newPassword(binding.passwordLayout);
        valid &= Validators.matches(binding.confirmPasswordLayout, binding.passwordLayout);
        if (!valid || !binding.submit.isEnabled()) {
            return;
        }
        NavController nav = NavHostFragment.findNavController(this);
        String registrationToken = getArguments() != null
                ? getArguments().getString("registration_token", "") : "";
        RegisterRequest request = new RegisterRequest(registrationToken,
                Validators.text(binding.fullNameLayout), Validators.text(binding.passwordLayout));
        binding.submit.setEnabled(false);
        ApiClient.getApiService(requireContext()).register(request).enqueue(new ApiCallback<LoginResponse>(this) {
            @Override
            protected void onSuccess(@Nullable LoginResponse auth) {
                binding.submit.setEnabled(true);
                if (auth == null) {
                    onError(ApiError.parse(200, null));
                    return;
                }
                Session.start(requireContext(), auth);
                nav.navigate(R.id.action_registerInfo_to_registerSuccess);
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                binding.submit.setEnabled(true);
                String passwordProblem = error.fieldMessage("password");
                String nameProblem = error.fieldMessage("fullName");
                if (passwordProblem != null) {
                    binding.passwordLayout.setError(passwordProblem);
                } else if (nameProblem != null) {
                    binding.fullNameLayout.setError(nameProblem);
                } else if (error.is("INVALID_TOKEN") || error.is("TOKEN_EXPIRED") || error.is("EMAIL_TAKEN")) {
                    // Không dùng tiếp được phiên xác minh này: quay lại bước nhập email.
                    Snackbar.make(requireActivity().findViewById(android.R.id.content),
                            error.getMessage(), Snackbar.LENGTH_LONG).show();
                    nav.popBackStack(R.id.registerEmailFragment, false);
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
