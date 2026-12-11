package com.example.cupid.ui.profile;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentProfileBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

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
        binding.edit.setOnClickListener(v -> openEdit());
        binding.photoMain.setOnClickListener(v -> openEdit());
        binding.settings.setOnClickListener(v -> openSettings());
        binding.account.setOnClickListener(v -> openSettings());
    }

    private void openEdit() {
        NavHostFragment.findNavController(this).navigate(R.id.action_home_to_editProfile);
    }

    private void openSettings() {
        NavHostFragment.findNavController(this).navigate(R.id.action_home_to_settings);
    }

    @Override
    public void onResume() {
        super.onResume();
        UserProfileResponse cached = ProfileRepository.cached();
        if (cached != null) {
            render(cached);
        }
        fetchProfile();
    }

    private void fetchProfile() {
        ProfileRepository.load(requireContext(), new ApiCallback<UserProfileResponse>(this) {
            @Override
            protected void onSuccess(@Nullable UserProfileResponse me) {
                if (me != null) {
                    render(me);
                }
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                if (!isHidden()) {
                    Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG)
                            .setAction(R.string.action_retry, v -> fetchProfile())
                            .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                            .show();
                }
            }
        });
    }

    /** @tên tài khoản và UID kèm nút sao chép, để gửi cho bạn bè tìm mình ở màn Tìm bạn. */
    private void renderAccountIds(UserProfileResponse me) {
        String handle = AccountIds.handle(me.getUsername());
        binding.username.setText(handle);
        ((View) binding.username.getParent()).setVisibility(handle == null ? View.GONE : View.VISIBLE);
        binding.copyUsername.setOnClickListener(v -> copy(handle, R.string.profile_copied_username));
        String id = me.getId();
        binding.uid.setText(id == null ? null : getString(R.string.profile_uid, AccountIds.shortUid(id)));
        ((View) binding.uid.getParent()).setVisibility(id == null ? View.GONE : View.VISIBLE);
        binding.copyUid.setOnClickListener(v -> copy(id, R.string.profile_copied_uid));
    }

    private void copy(@Nullable String text, @StringRes int copied) {
        if (text == null) {
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(copied), text));
        // Android 13+ tự hiện ô "Đã sao chép", báo thêm sẽ bị trùng.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void render(UserProfileResponse me) {
        binding.nameAge.setText(me.getAge() == null ? me.getDisplayName()
                : getString(R.string.profile_name_age, me.getDisplayName(), me.getAge()));
        binding.city.setText(me.getCity() == null ? getString(R.string.profile_no_city) : me.getCity().getName());
        renderAccountIds(me);
        boolean hasBio = me.getBio() != null && !me.getBio().trim().isEmpty();
        binding.about.setText(hasBio ? me.getBio() : getString(R.string.profile_no_bio));
        renderPhotos(me.getPhotos());

        binding.interests.removeAllViews();
        if (me.getInterests() != null) {
            for (UserProfileResponse.InterestDto interest : me.getInterests()) {
                Chip chip = Interests.badge(requireContext(), interest.getName());
                chip.setChipIconVisible(Interests.iconFor(requireContext(), interest.getName()) != 0);
                binding.interests.addView(chip);
            }
        }
    }

    /** Ảnh chính + 2 ảnh phụ. Chưa có ảnh thì ô chính mời thêm ảnh, bấm vào sẽ mở màn chỉnh sửa. */
    private void renderPhotos(@Nullable List<UserProfileResponse.UserPhotoDto> photos) {
        int count = photos == null ? 0 : photos.size();
        ImageView[] slots = {binding.photoMain, binding.photoSecond, binding.photoThird};
        for (int i = 0; i < slots.length; i++) {
            boolean has = i < count;
            slots[i].setVisibility(has ? View.VISIBLE : View.GONE);
            if (has) {
                slots[i].setBackground(null);
                slots[i].setScaleType(ImageView.ScaleType.CENTER_CROP);
                Images.load(slots[i], photos.get(i).getUrl());
                slots[i].setContentDescription(getString(R.string.profile_photo, i + 1));
            }
        }
        binding.sidePhotos.setVisibility(count > 1 ? View.VISIBLE : View.GONE);
        if (count == 0) {
            binding.photoMain.setVisibility(View.VISIBLE);
            binding.photoMain.setBackgroundResource(R.drawable.bg_add_photo);
            binding.photoMain.setScaleType(ImageView.ScaleType.CENTER);
            binding.photoMain.setImageResource(R.drawable.ic_image_plus);
            binding.photoMain.setContentDescription(getString(R.string.edit_photo_add));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
