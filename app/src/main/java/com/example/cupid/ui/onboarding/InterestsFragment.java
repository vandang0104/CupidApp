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
import com.example.cupid.databinding.FragmentInterestsBinding;
import com.example.cupid.ui.common.AddInterestBottomSheet;
import com.example.cupid.ui.common.InterestPicker;

import java.util.ArrayList;

/** 4.4 Chọn sở thích (+ 4.4a Xem thêm sở thích as a bottom sheet) */
public class InterestsFragment extends Fragment {

    private FragmentInterestsBinding binding;
    private final ArrayList<String> selected = new ArrayList<>();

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

        InterestPicker picker = new InterestPicker(binding.chips, selected,
                getString(R.string.interests_more), Integer.MAX_VALUE, this::onSelectionChanged,
                () -> AddInterestBottomSheet.show(getChildFragmentManager(), selected));
        getChildFragmentManager().setFragmentResultListener(AddInterestBottomSheet.REQUEST_KEY,
                getViewLifecycleOwner(), (key, result) -> {
                    ArrayList<String> values = result.getStringArrayList(AddInterestBottomSheet.KEY_SELECTED);
                    if (values != null) {
                        picker.setSelection(values);
                    }
                });
        picker.render();

        binding.actions.next.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_interests_to_height));
    }

    private void onSelectionChanged() {
        binding.count.setText(getString(R.string.interests_count, selected.size()));
        binding.actions.next.setEnabled(!selected.isEmpty());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
