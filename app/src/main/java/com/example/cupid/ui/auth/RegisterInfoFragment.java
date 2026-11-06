package com.example.cupid.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.data.model.RegisterRequest;
import com.example.cupid.databinding.FragmentRegisterInfoBinding;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.example.cupid.ui.common.Validators;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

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
        if (!valid) {
            return;
        }

        NavController nav = NavHostFragment.findNavController(this);
        String regToken = "";
        if (getArguments() != null) {
            regToken = getArguments().getString("registration_token", "");
        }

        String fullName = Validators.text(binding.fullNameLayout);
        String password = Validators.text(binding.passwordLayout);

        RegisterRequest request = new RegisterRequest(regToken, fullName, password);

        ApiClient.getApiService(requireContext()).register(request).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(@NonNull Call<LoginResponse> call, @NonNull Response<LoginResponse> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    String token = response.body().getAccessToken();
                    TokenManager.getInstance(requireContext()).saveAuthToken(token);

                    Toast.makeText(requireContext(), "Tạo tài khoản thành công!", Toast.LENGTH_SHORT).show();
                    nav.navigate(R.id.action_registerInfo_to_registerSuccess);
                } else {
                    Toast.makeText(requireContext(), "Đăng ký thất bại, vui lòng thử lại!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<LoginResponse> call, @NonNull Throwable t) {
                if (!isAdded()) {
                    return;
                }
                Toast.makeText(requireContext(), "Lỗi kết nối: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}