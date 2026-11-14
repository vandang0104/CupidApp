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
import com.example.cupid.data.model.UserCard;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentMatchBinding;
import com.example.cupid.ui.chat.ChatNavigator;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.LandscapeLayout;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

/** 5.2 Cupid se duyên — "Hai bạn hợp gu rồi!", mở khi POST /swipes trả matched = true. */
public class MatchFragment extends Fragment {

    private static final String ARG_USER_ID = "user_id";
    private static final String ARG_NAME = "name";
    private static final String ARG_AGE = "age";
    private static final String ARG_PHOTO_URL = "photo_url";
    private static final String ARG_CITY = "city";
    private static final String ARG_DISTANCE = "distance_km";
    private static final String ARG_COMMON = "common";

    private FragmentMatchBinding binding;

    /** Từ match.user của POST /swipes; khoảng cách lấy từ thẻ Khám phá vừa vuốt (null nếu không có). */
    public static Bundle args(@NonNull UserCard user, @Nullable Double distanceKm) {
        Bundle args = new Bundle();
        args.putString(ARG_USER_ID, user.getId());
        args.putString(ARG_NAME, user.getDisplayName());
        if (user.getAge() != null) {
            args.putInt(ARG_AGE, user.getAge());
        }
        args.putString(ARG_PHOTO_URL, user.getMainPhotoUrl());
        args.putString(ARG_CITY, user.getCityName());
        if (distanceKm != null) {
            args.putDouble(ARG_DISTANCE, distanceKm);
        }
        args.putStringArrayList(ARG_COMMON, new ArrayList<>(user.getCommonInterestNames()));
        return args;
    }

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
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        Bundle args = requireArguments();
        String partnerName = args.getString(ARG_NAME, "");
        binding.photoPartner.setContentDescription(getString(R.string.match_photo_of, partnerName));
        Images.load(binding.photoPartner, args.getString(ARG_PHOTO_URL));
        binding.message.setText(getString(R.string.match_message, partnerName));
        binding.namePartner.setText(args.containsKey(ARG_AGE)
                ? getString(R.string.profile_name_age, partnerName, args.getInt(ARG_AGE)) : partnerName);
        bindMe();

        String city = args.getString(ARG_CITY);
        boolean hasDistance = args.containsKey(ARG_DISTANCE);
        binding.locationInfo.setVisibility(city != null && hasDistance ? View.VISIBLE : View.GONE);
        if (city != null && hasDistance) {
            binding.locationInfo.setText(getString(R.string.match_location_info, city,
                    (int) Math.round(args.getDouble(ARG_DISTANCE))));
        }

        List<String> common = args.getStringArrayList(ARG_COMMON);
        int commonCount = common == null ? 0 : common.size();
        binding.commonTitle.setVisibility(commonCount > 0 ? View.VISIBLE : View.GONE);
        binding.commonTitle.setText(getString(R.string.match_common_title, commonCount));
        binding.commonInterests.removeAllViews();
        for (int i = 0; i < commonCount; i++) {
            binding.commonInterests.addView(commonChip(common.get(i)));
        }

        String userId = args.getString(ARG_USER_ID, "");
        binding.startChat.setOnClickListener(v -> ChatNavigator.openWith(this, userId));
        binding.keepExploring.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
    }

    private void bindMe() {
        UserProfileResponse me = ProfileRepository.cached();
        if (me == null) {
            return;
        }
        binding.photoMe.setContentDescription(getString(R.string.match_photo_of, me.getDisplayName()));
        List<UserProfileResponse.UserPhotoDto> photos = me.getPhotos();
        Images.load(binding.photoMe, photos == null || photos.isEmpty() ? null : photos.get(0).getUrl());
        binding.nameMe.setText(me.getAge() == null ? me.getDisplayName()
                : getString(R.string.profile_name_age, me.getDisplayName(), me.getAge()));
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
