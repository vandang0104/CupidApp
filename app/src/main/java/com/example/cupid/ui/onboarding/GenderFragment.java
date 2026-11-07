package com.example.cupid.ui.onboarding;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.model.UpdateProfileRequest;
import com.example.cupid.databinding.FragmentGenderBinding;

/** 4.2 Chọn giới tính */
public class GenderFragment extends Fragment {

    private static final String STATE_SELECTED = "selected";

    private FragmentGenderBinding binding;
    private int selected = -1;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selected = savedInstanceState.getInt(STATE_SELECTED, selected);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentGenderBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        OnboardingSteps.bind(this, binding.root, binding.header, binding.actions, 2);

        View[] options = {binding.optionFemale, binding.optionMale, binding.optionOther};
        for (int i = 0; i < options.length; i++) {
            final int index = i;
            options[i].setOnClickListener(v -> select(index));
        }
        render();

        binding.actions.next.setOnClickListener(v -> {
            String genderStr = "OTHER";
            if (selected == 0) genderStr = "FEMALE";
            else if (selected == 1) genderStr = "MALE";
            String birthDate = OnboardingData.getBirthDate();
            if (birthDate == null) {
                // Dữ liệu tạm đã mất (app bị hệ thống dọn): quay lại chọn ngày sinh.
                NavHostFragment.findNavController(this).popBackStack(R.id.birthdayFragment, false);
                return;
            }
            UpdateProfileRequest request = new UpdateProfileRequest();
            request.setBirthDate(birthDate);
            request.setGender(genderStr);
            OnboardingSteps.save(this, binding.actions.next, request, () ->
                    NavHostFragment.findNavController(this).navigate(R.id.action_gender_to_city));
        });
    }

    private void select(int index) {
        selected = index;
        render();
    }

    private void render() {
        View[] options = {binding.optionFemale, binding.optionMale, binding.optionOther};
        ImageView[] radios = {binding.radioFemale, binding.radioMale, binding.radioOther};
        TextView[] labels = {binding.labelFemale, binding.labelMale, binding.labelOther};
        for (int i = 0; i < options.length; i++) {
            boolean on = i == selected;
            options[i].setSelected(on);
            radios[i].setImageResource(on ? R.drawable.ic_radio_checked : R.drawable.ic_radio_unchecked);
            labels[i].setTextColor(ContextCompat.getColor(requireContext(),
                    on ? R.color.cupid_rose : R.color.cupid_text_muted));
            labels[i].setTypeface(ResourcesCompat.getFont(requireContext(),
                    on ? R.font.baloo2_semibold : R.font.baloo2_regular));
        }
        binding.actions.next.setEnabled(selected >= 0);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED, selected);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
