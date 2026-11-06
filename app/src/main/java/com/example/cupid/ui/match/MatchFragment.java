package com.example.cupid.ui.match;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentMatchBinding;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.LandscapeLayout;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.chip.Chip;

import java.util.List;

/** 5.2 Cupid se duyên — "Hai bạn hợp gu rồi!". Dữ liệu demo hardcode. */
public class MatchFragment extends Fragment {

    private static final int MY_AGE = 27;
    private static final int PARTNER_AGE = 25;
    private static final int DISTANCE_KM = 3;
    private static final int COMMON_INTEREST_COUNT = 3;

    private FragmentMatchBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMatchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        LandscapeLayout.moveFooterIntoScroll(binding.footer, binding.scrollContent);

        String myName = getString(R.string.sample_my_name);
        String partnerName = getString(R.string.sample_profile_first_name);
        String city = getString(R.string.sample_my_city);

        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        binding.photoMe.setImageResource(R.drawable.img_my_profile);
        binding.photoMe.setContentDescription(getString(R.string.match_photo_of, myName));
        binding.photoPartner.setImageResource(R.drawable.img_profile_sample);
        binding.photoPartner.setContentDescription(getString(R.string.match_photo_of, partnerName));

        binding.message.setText(getString(R.string.match_message, partnerName));
        binding.nameMe.setText(getString(R.string.profile_name_age, myName, MY_AGE));
        binding.namePartner.setText(getString(R.string.profile_name_age, partnerName, PARTNER_AGE));
        binding.commonTitle.setText(getString(R.string.match_common_title, COMMON_INTEREST_COUNT));
        binding.locationInfo.setText(getString(R.string.match_location_info, city, DISTANCE_KM));

        List<String> common = Interests.defaults(requireContext()).subList(0, COMMON_INTEREST_COUNT);
        for (String interest : common) {
            binding.commonInterests.addView(commonChip(interest));
        }

        binding.startChat.setOnClickListener(v -> {
            try {
                NavHostFragment.findNavController(this).navigate(R.id.action_home_to_chat);
            } catch (Exception e) {
                NavHostFragment.findNavController(this).popBackStack();
            }
        });

        binding.keepExploring.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
    }

    private Chip commonChip(String label) {
        Chip chip = Interests.chip(requireContext(), label, true);
        chip.setChecked(true);
        chip.setClickable(false);
        chip.setFocusable(false);
        return chip;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}