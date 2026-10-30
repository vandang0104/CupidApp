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
import com.example.cupid.databinding.FragmentRegisterInfoBinding;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.example.cupid.ui.common.Validators;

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
        // TODO: gọi API tạo tài khoản.
        NavHostFragment.findNavController(this).navigate(R.id.action_registerInfo_to_registerSuccess);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
