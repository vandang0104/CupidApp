package com.example.cupid.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentProfileBinding;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

/** 10. Hồ sơ của tôi */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);
        binding.edit.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_home_to_editProfile));
        // 10.2 Cài đặt is not built yet, so "Tài khoản và cài đặt" goes straight to 10.2a.
        binding.settings.setOnClickListener(v ->
                Snackbar.make(v, R.string.feature_coming_soon, Snackbar.LENGTH_SHORT)
                        .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                        .show());
        binding.account.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.action_home_to_changePassword));
    }

    @Override
    public void onResume() {
        super.onResume();
        render(ProfileState.get(requireContext()));
    }

    private void render(ProfileState profile) {
        binding.nameAge.setText(getString(R.string.profile_name_age, profile.name, profile.age()));
        binding.city.setText(profile.city);
        binding.about.setText(profile.about);

        ImageView[] slots = {binding.photoMain, binding.photoSecond, binding.photoThird};
        for (int i = 0; i < slots.length; i++) {
            boolean has = i < profile.photos.size();
            slots[i].setVisibility(has ? View.VISIBLE : View.GONE);
            if (has) {
                profile.photos.get(i).into(slots[i]);
                slots[i].setContentDescription(getString(R.string.profile_photo, i + 1));
            }
        }
        binding.sidePhotos.setVisibility(profile.photos.size() > 1 ? View.VISIBLE : View.GONE);

        binding.interests.removeAllViews();
        for (String interest : profile.interests) {
            Chip chip = Interests.badge(requireContext(), interest);
            chip.setChipIconVisible(Interests.iconFor(requireContext(), interest) != 0);
            binding.interests.addView(chip);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
