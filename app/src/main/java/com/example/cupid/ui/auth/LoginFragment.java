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
        // TODO: gọi API đăng nhập của backend trước khi chuyển màn.
        NavHostFragment.findNavController(this).navigate(R.id.action_login_to_home);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
