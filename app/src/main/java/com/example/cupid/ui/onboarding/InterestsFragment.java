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
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.UpdateInterestsRequest;
import com.example.cupid.data.repo.InterestCatalog;
import com.example.cupid.databinding.FragmentInterestsBinding;
import com.example.cupid.ui.common.AddInterestBottomSheet;
import com.example.cupid.ui.common.InterestPicker;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** 4.4 Chọn sở thích (+ 4.4a Xem thêm sở thích as a bottom sheet) */
public class InterestsFragment extends Fragment {

    private static final String STATE_SELECTED = "selected";

    private FragmentInterestsBinding binding;
    private final ArrayList<String> selected = new ArrayList<>();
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
        picker.render();
        loadCatalog(null);

        binding.actions.next.setOnClickListener(v -> loadCatalog(this::saveSelection));
    }

    /** Hiện danh sách từ server; {@code then} chỉ chạy khi đã có danh sách để tra id. */
    private void loadCatalog(@Nullable Runnable then) {
        InterestCatalog.ensureLoaded(requireContext(), new InterestCatalog.Listener() {
            @Override
            public void onReady() {
                if (binding == null) {
                    return;
                }
                if (then != null) {
                    then.run();
                } else {
                    picker.render();
                }
            }

            @Override
            public void onFailed(@NonNull ApiError error) {
                if (binding != null && then != null) {
                    Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    private void saveSelection() {
        List<Integer> ids = InterestCatalog.idsOf(selected);
        if (ids == null) {
            // Có tên không còn trong danh sách của server: cho chọn lại thay vì gửi id sai.
            selected.clear();
            picker.render();
            Snackbar.make(binding.getRoot(), R.string.interests_reselect, Snackbar.LENGTH_LONG).show();
            return;
        }
        binding.actions.next.setEnabled(false);
        ApiClient.getApiService(requireContext()).updateInterests(new UpdateInterestsRequest(ids))
                .enqueue(OnboardingSteps.savedCallback(this, binding.actions.next, () ->
                        NavHostFragment.findNavController(this).navigate(R.id.action_interests_to_height)));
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
