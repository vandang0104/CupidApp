package com.example.cupid.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.model.PreferencesModel;
import com.example.cupid.databinding.FragmentFilterBinding;
import com.example.cupid.ui.common.AddInterestBottomSheet;
import com.example.cupid.ui.common.InterestPicker;
import com.example.cupid.ui.common.LandscapeLayout;
import com.example.cupid.ui.common.SystemBars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 5.1 Bộ lọc (+ 5.1a Xem thêm sở thích as a bottom sheet). Changes apply only on "Lưu bộ lọc". */
public class FilterFragment extends Fragment {

    private static final int CATALOG_CHIPS = 11;

    private FragmentFilterBinding binding;
    private FilterState draft;
    private InterestPicker picker;

    //Khi xoay màn thì các giá trị dở không bị reset về mặc định
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            draft = FilterState.readFrom(savedInstanceState);
        } else {
            draft = FilterState.defaults(requireContext());
            draft.copyFrom(FilterState.get(requireContext()));
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFilterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NavController nav = NavHostFragment.findNavController(this);
        SystemBars.applyPadding(binding.root, true, true);
        LandscapeLayout.moveFooterIntoScroll(binding.footer, binding.scrollContent);
        binding.back.setOnClickListener(v -> nav.popBackStack());

        binding.ageSlider.addOnChangeListener((slider, value, fromUser) -> {
            List<Float> values = slider.getValues();
            draft.ageMin = Math.round(values.get(0));
            draft.ageMax = Math.round(values.get(1));
            renderValues();
        });
        binding.heightSlider.addOnChangeListener((slider, value, fromUser) -> {
            List<Float> values = slider.getValues();
            draft.heightMin = Math.round(values.get(0));
            draft.heightMax = Math.round(values.get(1));
            renderValues();
        });
        binding.distanceSlider.addOnChangeListener((slider, value, fromUser) -> {
            draft.distanceKm = Math.round(value);
            renderValues();
        });

        picker = new InterestPicker(binding.interestChips, draft.interests,
                getString(R.string.filter_interests_more), CATALOG_CHIPS, this::renderValues,
                () -> AddInterestBottomSheet.show(getChildFragmentManager(), draft.interests));
        getChildFragmentManager().setFragmentResultListener(AddInterestBottomSheet.REQUEST_KEY,
                getViewLifecycleOwner(), (key, result) -> {
                    ArrayList<String> values = result.getStringArrayList(AddInterestBottomSheet.KEY_SELECTED);
                    if (values != null) {
                        picker.setSelection(values);
                    }
                });

        fetchPreferences();

        binding.reset.setOnClickListener(v -> {
            draft.copyFrom(FilterState.defaults(requireContext()));
            bindDraft();
        });

        binding.save.setOnClickListener(v -> {
            FilterState.get(requireContext()).copyFrom(draft);

            PreferencesModel model = new PreferencesModel();
            model.setMinAge(draft.ageMin);
            model.setMaxAge(draft.ageMax);
            model.setMinHeightCm(draft.heightMin);
            model.setMaxHeightCm(draft.heightMax);
            model.setMaxDistanceKm(draft.distanceKm);

            List<Integer> interestIds = new ArrayList<>();
            for (int i = 0; i < draft.interests.size(); i++) {
                interestIds.add(i + 1);
            }
            model.setInterestIds(interestIds);

            ApiClient.getApiService(requireContext()).updatePreferences(model).enqueue(new Callback<PreferencesModel>() {
                @Override
                public void onResponse(@NonNull Call<PreferencesModel> call, @NonNull Response<PreferencesModel> response) {
                    if (binding != null) {
                        Toast.makeText(requireContext(), "Đã lưu bộ lọc", Toast.LENGTH_SHORT).show();
                        nav.popBackStack();
                    }
                }

                @Override
                public void onFailure(@NonNull Call<PreferencesModel> call, @NonNull Throwable t) {
                    if (binding != null) {
                        Toast.makeText(requireContext(), "Đã lưu bộ lọc", Toast.LENGTH_SHORT).show();
                        nav.popBackStack();
                    }
                }
            });
        });
        bindDraft();
    }

    private void fetchPreferences() {
        ApiClient.getApiService(requireContext()).getPreferences().enqueue(new Callback<PreferencesModel>() {
            @Override
            public void onResponse(@NonNull Call<PreferencesModel> call, @NonNull Response<PreferencesModel> response) {
                if (response.isSuccessful() && response.body() != null && binding != null) {
                    PreferencesModel pref = response.body();
                    draft.ageMin = pref.getMinAge() > 0 ? pref.getMinAge() : draft.ageMin;
                    draft.ageMax = pref.getMaxAge() > 0 ? pref.getMaxAge() : draft.ageMax;
                    draft.heightMin = pref.getMinHeightCm() > 0 ? pref.getMinHeightCm() : draft.heightMin;
                    draft.heightMax = pref.getMaxHeightCm() > 0 ? pref.getMaxHeightCm() : draft.heightMax;
                    draft.distanceKm = pref.getMaxDistanceKm() > 0 ? pref.getMaxDistanceKm() : draft.distanceKm;
                    bindDraft();
                }
            }

            @Override
            public void onFailure(@NonNull Call<PreferencesModel> call, @NonNull Throwable t) {
                // Keep local draft
            }
        });
    }

    private void bindDraft() {
        // Read the draft first: setting a slider fires its listener, which writes back into it.
        int ageMin = draft.ageMin, ageMax = draft.ageMax;
        int heightMin = draft.heightMin, heightMax = draft.heightMax;
        int distance = draft.distanceKm;
        binding.ageSlider.setValues(Arrays.asList((float) ageMin, (float) ageMax));
        binding.heightSlider.setValues(Arrays.asList((float) heightMin, (float) heightMax));
        binding.distanceSlider.setValue(distance);
        picker.render();
        renderValues();
    }

    private void renderValues() {
        binding.ageValue.setText(getString(R.string.filter_age_value, draft.ageMin, draft.ageMax));
        binding.heightValue.setText(getString(R.string.filter_height_value, draft.heightMin, draft.heightMax));
        binding.distanceValue.setText(getString(R.string.filter_distance_value, draft.distanceKm));
        binding.interestsValue.setText(getString(R.string.filter_interests_value, draft.interests.size()));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        draft.writeTo(outState);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}