package com.example.cupid.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.PreferencesModel;
import com.example.cupid.data.model.PreferencesRequest;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.InterestCatalog;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentFilterBinding;
import com.example.cupid.ui.common.AddInterestBottomSheet;
import com.example.cupid.ui.common.InterestPicker;
import com.example.cupid.ui.common.LandscapeLayout;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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
        draft = savedInstanceState != null ? FilterState.readFrom(savedInstanceState) : new FilterState();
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

        binding.reset.setOnClickListener(v -> {
            UserProfileResponse me = ProfileRepository.cached();
            draft.resetToDefaults(me == null ? null : me.getAge());
            bindDraft();
        });
        binding.save.setOnClickListener(v -> save(nav));

        bindDraft();
        if (!draft.loaded) {
            fetchPreferences(false);
        }
        InterestCatalog.ensureLoaded(requireContext(), new InterestCatalog.Listener() {
            @Override
            public void onReady() {
                if (binding != null) {
                    picker.render();
                }
            }

            @Override
            public void onFailed(@NonNull ApiError error) {
                // Vẫn hiện danh sách có sẵn; khi lưu sẽ tải lại để lấy id.
            }
        });
    }

    private void fetchPreferences(boolean thenSave) {
        ApiClient.getApiService(requireContext()).getPreferences().enqueue(new ApiCallback<PreferencesModel>(this) {
            @Override
            protected void onSuccess(@Nullable PreferencesModel preferences) {
                if (preferences == null || preferences.getInterestedIn() == null) {
                    binding.save.setEnabled(true);
                    return;
                }
                if (thenSave) {
                    // Giữ những gì người dùng đã chỉnh, chỉ lấy phần màn hình không có.
                    draft.interestedIn.clear();
                    draft.interestedIn.addAll(preferences.getInterestedIn());
                    draft.loaded = true;
                    save(NavHostFragment.findNavController(FilterFragment.this));
                } else {
                    draft.applyServer(preferences);
                    bindDraft();
                }
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                binding.save.setEnabled(true);
                Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void save(NavController nav) {
        binding.save.setEnabled(false);
        if (!draft.loaded) {
            fetchPreferences(true);
            return;
        }
        InterestCatalog.ensureLoaded(requireContext(), new InterestCatalog.Listener() {
            @Override
            public void onReady() {
                if (binding != null) {
                    sendPreferences(nav);
                }
            }

            @Override
            public void onFailed(@NonNull ApiError error) {
                if (binding != null) {
                    binding.save.setEnabled(true);
                    Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void sendPreferences(NavController nav) {
        List<Integer> interestIds = InterestCatalog.idsOf(draft.interests);
        if (interestIds == null) {
            draft.interests.clear();
            picker.render();
            binding.save.setEnabled(true);
            Snackbar.make(binding.getRoot(), R.string.interests_reselect, Snackbar.LENGTH_LONG).show();
            return;
        }
        PreferencesRequest request = new PreferencesRequest(draft.ageMin, draft.ageMax,
                draft.minHeightForApi(), draft.maxHeightForApi(), draft.distanceKm,
                draft.interestedIn, interestIds);
        ApiClient.getApiService(requireContext()).updatePreferences(request)
                .enqueue(new ApiCallback<PreferencesModel>(this) {
                    @Override
                    protected void onSuccess(@Nullable PreferencesModel saved) {
                        FilterState.markChanged();
                        Snackbar.make(requireActivity().findViewById(android.R.id.content),
                                R.string.filter_saved, Snackbar.LENGTH_SHORT).show();
                        nav.popBackStack();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        binding.save.setEnabled(true);
                        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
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
