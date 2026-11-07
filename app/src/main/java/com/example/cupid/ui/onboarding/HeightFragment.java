package com.example.cupid.ui.onboarding;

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
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.databinding.FragmentHeightBinding;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 4.5 Chọn chiều cao */
public class HeightFragment extends Fragment {

    private static final int MIN_HEIGHT = 140;
    private static final int MAX_HEIGHT = 200;
    private static final int DEFAULT_HEIGHT = 170;
    private static final String STATE_HEIGHT = "height";

    private FragmentHeightBinding binding;
    private int selectedHeight = DEFAULT_HEIGHT;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selectedHeight = savedInstanceState.getInt(STATE_HEIGHT, selectedHeight);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHeightBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        OnboardingSteps.bind(this, binding.root, binding.header, binding.actions, 5);
        binding.actions.next.setText(R.string.interests_finish); // "Hoàn tất"

        List<String> items = new ArrayList<>();
        for (int h = MIN_HEIGHT; h <= MAX_HEIGHT; h++) {
            items.add(h + " cm");
        }

        binding.heightPicker.setItems(items, selectedHeight - MIN_HEIGHT);
        binding.heightPicker.setOnValueChangeListener((picker, index) -> {
            selectedHeight = MIN_HEIGHT + index;
        });

        binding.actions.next.setOnClickListener(v -> {
            OnboardingData.getInstance().setHeightCm(selectedHeight);

            ApiClient.getApiService(requireContext()).updateProfile(OnboardingData.getInstance())
                    .enqueue(new Callback<UserProfileResponse>() { // <-- Đã sửa Void thành UserProfileResponse
                        @Override
                        public void onResponse(@NonNull Call<UserProfileResponse> call, @NonNull Response<UserProfileResponse> response) {
                            if (binding != null) {
                                Toast.makeText(requireContext(), "Thiết lập hồ sơ thành công!", Toast.LENGTH_SHORT).show();
                                NavHostFragment.findNavController(HeightFragment.this)
                                        .navigate(R.id.action_global_home);
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<UserProfileResponse> call, @NonNull Throwable t) {
                            if (binding != null) {
                                NavHostFragment.findNavController(HeightFragment.this)
                                        .navigate(R.id.action_global_home);
                            }
                        }
                    });
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putInt(STATE_HEIGHT, selectedHeight);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}