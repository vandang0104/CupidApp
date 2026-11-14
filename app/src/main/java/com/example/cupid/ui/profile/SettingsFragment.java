package com.example.cupid.ui.profile;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.LogoutRequest;
import com.example.cupid.push.PushTokens;
import com.example.cupid.databinding.FragmentSettingsBinding;
import com.example.cupid.ui.common.Session;
import com.example.cupid.ui.common.SystemBars;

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
        SystemBars.applyPadding(binding.root, true, true);

        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.optPersonalInfo.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_editProfile));
        binding.optChangePassword.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_changePassword));
        binding.optNotifications.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_global_notifications));
        binding.optReport.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_report));
        binding.optBlockList.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_blockList));
        binding.btnLogout.setOnClickListener(v -> logout());
    }

    private void logout() {
        Context context = requireContext();
        TokenManager tokens = TokenManager.getInstance(context);
        String accessToken = tokens.getAuthToken();
        String refreshToken = tokens.getRefreshToken();
        // Rời máy ngay cả khi mất mạng; gọi API chỉ để gỡ máy khỏi push rồi thu hồi refresh token.
        Session.clear(context);
        Context app = context.getApplicationContext();
        PushTokens.unregister(app, accessToken, () -> {
            if (refreshToken != null) {
                ApiClient.getApiService(app).logout(new LogoutRequest(refreshToken)).enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                    }

                    @Override
                    public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                    }
                });
            }
        });
        NavHostFragment.findNavController(this).navigate(R.id.action_settings_to_login);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
