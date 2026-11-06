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
import com.example.cupid.databinding.FragmentFilterBinding;
import com.example.cupid.ui.common.AddInterestBottomSheet;
import com.example.cupid.ui.common.InterestPicker;
import com.example.cupid.ui.common.LandscapeLayout;
import com.example.cupid.ui.common.SystemBars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 5.1 Bộ lọc (+ 5.1a Xem thêm sở thích as a bottom sheet). Changes apply only on "Lưu bộ lọc". */
public class FilterFragment extends Fragment {

    private static final int CATALOG_CHIPS = 11;

    private FragmentFilterBinding binding;
    private FilterState draft;
    private InterestPicker picker;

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

        binding.reset.setOnClickListener(v -> {
            draft.copyFrom(FilterState.defaults(requireContext()));
            bindDraft();
        });
        binding.save.setOnClickListener(v -> {
            FilterState.get(requireContext()).copyFrom(draft);
            nav.popBackStack();
        });
        bindDraft();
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
