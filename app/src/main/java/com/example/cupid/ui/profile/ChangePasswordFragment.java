package com.example.cupid.ui.profile;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.ChangePasswordRequest;
import com.example.cupid.data.model.LoginResponse;
import com.example.cupid.databinding.FragmentChangePasswordBinding;
import com.example.cupid.ui.common.LandscapeLayout;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.Validators;
import com.google.android.material.snackbar.Snackbar;

/** 10.2a Đổi mật khẩu — live strength meter and requirement checklist. */
public class ChangePasswordFragment extends Fragment {

    private static final int MIN_LENGTH = 8;

    private FragmentChangePasswordBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentChangePasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NavController nav = NavHostFragment.findNavController(this);
        SystemBars.applyPadding(binding.root, true, true);
        LandscapeLayout.moveFooterIntoScroll(binding.footer, binding.scrollContent);
        binding.back.setOnClickListener(v -> nav.popBackStack());
        Validators.clearErrorOnEdit(binding.currentPasswordLayout, binding.newPasswordLayout,
                binding.confirmPasswordLayout);

        binding.newPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                renderStrength(s.toString());
            }
        });
        binding.confirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit(nav);
                return true;
            }
            return false;
        });
        binding.submit.setOnClickListener(v -> submit(nav));
        renderStrength("");
    }

    private static boolean longEnough(String password) {
        return password.length() >= MIN_LENGTH;
    }

    private static boolean hasSpecial(String password) {
        for (char c : password.toCharArray()) {
            if (!Character.isLetterOrDigit(c) && !Character.isWhitespace(c)) return true;
        }
        return false;
    }

    /** One segment per criterion met: length, uppercase, digit, special character. */
    private void renderStrength(String password) {
        int score = (longEnough(password) ? 1 : 0) + (Validators.hasUppercase(password) ? 1 : 0)
                + (Validators.hasDigit(password) ? 1 : 0) + (hasSpecial(password) ? 1 : 0);
        View[] segments = {binding.strength1, binding.strength2, binding.strength3, binding.strength4};
        for (int i = 0; i < segments.length; i++) {
            segments[i].setActivated(i < score);
        }
        int[] labels = {R.string.password_strength_weak, R.string.password_strength_weak,
                R.string.password_strength_fair, R.string.password_strength_good,
                R.string.password_strength_strong};
        binding.strengthLabel.setText(password.isEmpty() ? "" : getString(labels[score]));

        renderRule(binding.ruleLength, longEnough(password));
        renderRule(binding.ruleCaseDigit, Validators.hasUppercase(password) && Validators.hasDigit(password));
        renderRule(binding.ruleSpecial, hasSpecial(password));
    }

    private void renderRule(TextView rule, boolean met) {
        rule.setCompoundDrawablesRelativeWithIntrinsicBounds(
                met ? R.drawable.ic_requirement_met : R.drawable.ic_requirement_unmet, 0, 0, 0);
        rule.setTextColor(ContextCompat.getColor(requireContext(),
                met ? R.color.cupid_text_dark : R.color.cupid_text_muted));
    }

    private void submit(NavController nav) {
        String current = Validators.text(binding.currentPasswordLayout);
        String next = Validators.text(binding.newPasswordLayout);
        boolean valid = Validators.required(binding.currentPasswordLayout, R.string.error_password_required);
        // Ký tự đặc biệt chỉ làm mật khẩu mạnh hơn, backend không bắt buộc.
        boolean rulesMet = longEnough(next) && Validators.hasUppercase(next) && Validators.hasDigit(next);
        if (!rulesMet) {
            binding.newPasswordLayout.setError(getString(R.string.error_password_rules));
            valid = false;
        } else if (next.equals(current)) {
            binding.newPasswordLayout.setError(getString(R.string.error_password_same));
            valid = false;
        }
        valid &= Validators.matches(binding.confirmPasswordLayout, binding.newPasswordLayout);
        if (!valid) {
            return;
        }

        if (!binding.submit.isEnabled()) {
            return;
        }
        binding.submit.setEnabled(false);
        ChangePasswordRequest request = new ChangePasswordRequest(current, next);
        ApiClient.getApiService(requireContext()).changePassword(request).enqueue(new ApiCallback<LoginResponse>(this) {
            @Override
            protected void onSuccess(@Nullable LoginResponse pair) {
                binding.submit.setEnabled(true);
                // Các thiết bị khác bị đăng xuất, máy này nhận cặp token mới và phải lưu lại.
                if (pair != null && pair.getAccessToken() != null) {
                    TokenManager.getInstance(requireContext())
                            .saveTokens(pair.getAccessToken(), pair.getRefreshToken());
                }
                Snackbar.make(requireActivity().findViewById(android.R.id.content),
                        R.string.change_password_done, Snackbar.LENGTH_SHORT).show();
                nav.popBackStack();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                binding.submit.setEnabled(true);
                String newPasswordProblem = error.fieldMessage("newPassword");
                if (error.is("WRONG_PASSWORD")) {
                    binding.currentPasswordLayout.setError(error.getMessage());
                } else if (error.is("SAME_PASSWORD")) {
                    binding.newPasswordLayout.setError(error.getMessage());
                } else if (newPasswordProblem != null) {
                    binding.newPasswordLayout.setError(newPasswordProblem);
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