package com.example.cupid.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.LogoutRequest;
import com.example.cupid.databinding.FragmentSettingsBinding;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 10.2 Cài đặt — Màn hình cài đặt tài khoản, an toàn & hỗ trợ. */
public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);

        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        // Thông tin cá nhân -> Chỉnh sửa hồ sơ
        binding.optPersonalInfo.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_editProfile)
        );

        // Đổi mật khẩu
        binding.optChangePassword.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_changePassword)
        );

        // Thông báo
        binding.optNotifications.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show()
        );

        // Báo cáo
        binding.optReport.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_report)
        );

        // Danh sách chặn
        binding.optBlockList.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_blockList)
        );

        // Đăng xuất
        binding.btnLogout.setOnClickListener(v -> {
            String token = TokenManager.getInstance(requireContext()).getAuthToken();
            LogoutRequest request = new LogoutRequest(token != null ? token : "");

            ApiClient.getApiService(requireContext()).logout(request).enqueue(new Callback<Void>() {
                @Override
                public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                    TokenManager.getInstance(requireContext()).clear();
                    Toast.makeText(requireContext(), "Đăng xuất thành công", Toast.LENGTH_SHORT).show();
                    if (binding != null) {
                        NavHostFragment.findNavController(SettingsFragment.this)
                                .navigate(R.id.action_settings_to_login);
                    }
                }

                @Override
                public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                    TokenManager.getInstance(requireContext()).clear();
                    if (binding != null) {
                        NavHostFragment.findNavController(SettingsFragment.this)
                                .navigate(R.id.action_settings_to_login);
                    }
                }
            });
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}