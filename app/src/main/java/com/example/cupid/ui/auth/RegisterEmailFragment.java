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
import com.example.cupid.databinding.FragmentRegisterEmailBinding;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.TextLinks;
import com.example.cupid.ui.common.Validators;

import android.widget.Toast;

import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.model.SendOtpRequest;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 2. Đăng ký */
public class RegisterEmailFragment extends Fragment {

    private FragmentRegisterEmailBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterEmailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NavController nav = NavHostFragment.findNavController(this);
        SystemBars.applyPadding(binding.scroll, true, true);
        Validators.clearErrorOnEdit(binding.emailLayout);

        binding.back.setOnClickListener(v -> nav.popBackStack());
        binding.email.setOnEditorActionListener((v, actionId, event) -> {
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
        if (!Validators.email(binding.emailLayout)) {
            return;
        }

        String email = Validators.text(binding.emailLayout);

        SendOtpRequest request = new SendOtpRequest(email);

        ApiClient.getApiService(requireContext()).sendOtp(request).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (!isAdded()) {
                    return;
                }
                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Đã gửi mã OTP tới email của bạn", Toast.LENGTH_SHORT).show();

                    // Chuyển sang màn OTP và truyền email theo
                    NavHostFragment.findNavController(RegisterEmailFragment.this)
                            .navigate(R.id.action_registerEmail_to_otp,
                                    OtpFragment.args(OtpFragment.MODE_REGISTER, email));
                } else {
                    Toast.makeText(requireContext(), "Email đã tồn tại hoặc không hợp lệ!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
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
