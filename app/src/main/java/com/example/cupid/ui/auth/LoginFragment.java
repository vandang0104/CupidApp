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
import com.example.cupid.databinding.FragmentLoginBinding;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.example.cupid.ui.common.Validators;
import com.google.android.material.snackbar.Snackbar;

import android.widget.Toast;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.LoginRequest;
import com.example.cupid.data.model.LoginResponse;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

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
        binding.facebook.setOnClickListener(v ->
                Snackbar.make(v, R.string.login_facebook_soon, Snackbar.LENGTH_SHORT).show());
        TextLinks.bind(binding.registerLink, R.string.login_no_account, R.string.login_register_now,
                () -> NavHostFragment.findNavController(this).navigate(R.id.action_login_to_registerEmail));
    }

    private void submit() {
        boolean valid = Validators.email(binding.emailLayout);
        valid &= Validators.required(binding.passwordLayout, R.string.error_password_required);
        if (!valid) {
            return;
        }

        // 1. Lấy email và password từ ô nhập
        String email = binding.email.getText() != null ? binding.email.getText().toString().trim() : "";
        String password = binding.password.getText() != null ? binding.password.getText().toString().trim() : "";

        LoginRequest request = new LoginRequest(email, password);

        // 2. Gọi API Đăng nhập
        ApiClient.getApiService(requireContext()).login(request).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(@NonNull Call<LoginResponse> call, @NonNull Response<LoginResponse> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful() && response.body() != null) {
                    // Đăng nhập thành công -> Lưu token
                    String token = response.body().getAccessToken();
                    TokenManager.getInstance(requireContext()).saveAuthToken(token);

                    Toast.makeText(requireContext(), "Đăng nhập thành công!", Toast.LENGTH_SHORT).show();

                    // Chuyển sang màn hình Home
                    NavHostFragment.findNavController(LoginFragment.this)
                            .navigate(R.id.action_login_to_home);
                } else {
                    Toast.makeText(requireContext(), "Email hoặc mật khẩu không chính xác!", Toast.LENGTH_SHORT).show();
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
