package com.example.cupid.ui.onboarding;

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
import com.example.cupid.data.model.InterestModel;
import com.example.cupid.data.model.UpdateInterestsRequest;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.databinding.FragmentInterestsBinding;
import com.example.cupid.ui.common.AddInterestBottomSheet;
import com.example.cupid.ui.common.InterestPicker;
import com.example.cupid.ui.common.Interests;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 4.4 Chọn sở thích (+ 4.4a Xem thêm sở thích as a bottom sheet) */
public class InterestsFragment extends Fragment {

    private static final String STATE_SELECTED = "selected";

    private FragmentInterestsBinding binding;
    private final ArrayList<String> selected = new ArrayList<>();
    private final Map<String, Integer> interestMap = new HashMap<>();
    private InterestPicker picker;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            ArrayList<String> restored = savedInstanceState.getStringArrayList(STATE_SELECTED);
            if (restored != null) {
                selected.addAll(restored);
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentInterestsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        OnboardingSteps.bind(this, binding.root, binding.header, binding.actions, 4);
        binding.actions.next.setText(R.string.action_continue);

        picker = new InterestPicker(binding.chips, selected,
                getString(R.string.interests_more), Integer.MAX_VALUE, this::onSelectionChanged,
                () -> AddInterestBottomSheet.show(getChildFragmentManager(), selected));

        getChildFragmentManager().setFragmentResultListener(AddInterestBottomSheet.REQUEST_KEY,
                getViewLifecycleOwner(), (key, result) -> {
                    ArrayList<String> values = result.getStringArrayList(AddInterestBottomSheet.KEY_SELECTED);
                    if (values != null) {
                        picker.setSelection(values);
                    }
                });

        fetchInterests();

        binding.actions.next.setOnClickListener(v -> {
            List<Integer> ids = new ArrayList<>();
            for (String tag : selected) {
                Integer id = interestMap.get(tag);
                if (id != null) {
                    ids.add(id);
                } else {
                    ids.add(1);
                }
            }
            if (ids.isEmpty()) {
                ids.add(1);
            }

            ApiClient.getApiService(requireContext()).updateInterests(new UpdateInterestsRequest(ids))
                    .enqueue(new Callback<UserProfileResponse>() {
                        @Override
                        public void onResponse(@NonNull Call<UserProfileResponse> call, @NonNull Response<UserProfileResponse> response) {
                            if (binding != null) {
                                NavHostFragment.findNavController(InterestsFragment.this)
                                        .navigate(R.id.action_interests_to_height);
                            }
                        }

                        @Override
                        public void onFailure(@NonNull Call<UserProfileResponse> call, @NonNull Throwable t) {
                            if (binding != null) {
                                NavHostFragment.findNavController(InterestsFragment.this)
                                        .navigate(R.id.action_interests_to_height);
                            }
                        }
                    });
        });
    }

    private void fetchInterests() {
        ApiClient.getApiService(requireContext()).getInterests(null, 15).enqueue(new Callback<List<InterestModel>>() {
            @Override
            public void onResponse(@NonNull Call<List<InterestModel>> call, @NonNull Response<List<InterestModel>> response) {
                if (response.isSuccessful() && response.body() != null && binding != null) {
                    List<InterestModel> serverList = response.body();
                    List<String> names = new ArrayList<>();
                    for (InterestModel item : serverList) {
                        if (item.getName() != null) {
                            names.add(item.getName());
                            interestMap.put(item.getName(), item.getId());
                        }
                    }
                    if (!names.isEmpty()) {
                        picker.setCatalog(names);
                    } else {
                        fallbackLocal();
                    }
                } else {
                    fallbackLocal();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<InterestModel>> call, @NonNull Throwable t) {
                fallbackLocal();
            }
        });
    }

    private void fallbackLocal() {
        if (binding != null && picker != null) {
            List<String> defaults = Interests.catalog(requireContext());
            for (int i = 0; i < defaults.size(); i++) {
                interestMap.put(defaults.get(i), i + 1);
            }
            picker.setCatalog(defaults);
        }
    }

    private void onSelectionChanged() {
        binding.count.setText(getString(R.string.interests_count, selected.size()));
        binding.actions.next.setEnabled(!selected.isEmpty());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(STATE_SELECTED, selected);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}