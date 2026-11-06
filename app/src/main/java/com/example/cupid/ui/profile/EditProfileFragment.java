package com.example.cupid.ui.profile;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cupid.R;
import com.example.cupid.databinding.FragmentEditProfileBinding;
import com.example.cupid.databinding.ItemEditPhotoBinding;
import com.example.cupid.ui.common.AddInterestBottomSheet;
import com.example.cupid.ui.common.InterestPicker;
import com.example.cupid.ui.common.LandscapeLayout;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.Validators;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/** 10.1 Chỉnh sửa hồ sơ — edits a draft and writes it back on "Lưu thay đổi". */
public class EditProfileFragment extends Fragment {

    private static final int EDITOR_CATALOG_CHIPS = 6;
    private static final int MIN_AGE = 18;

    private FragmentEditProfileBinding binding;
    private ProfileState draft;
    private final PhotoAdapter photoAdapter = new PhotoAdapter();
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        draft = savedInstanceState != null
                ? ProfileState.readFrom(savedInstanceState)
                : ProfileState.copyOf(ProfileState.get(requireContext()));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEditProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NavController nav = NavHostFragment.findNavController(this);
        SystemBars.applyPadding(binding.root, true, true);
        LandscapeLayout.moveFooterIntoScroll(binding.footer, binding.scrollContent);
        binding.back.setOnClickListener(v -> nav.popBackStack());

        binding.photos.setLayoutManager(new GridLayoutManager(requireContext(),
                getResources().getInteger(R.integer.edit_photo_columns)));
        binding.photos.setAdapter(photoAdapter);
        binding.addPhoto.setOnClickListener(v -> {
            if (draft.photos.size() >= ProfileState.MAX_PHOTOS) {
                Snackbar.make(v, R.string.edit_photo_limit, Snackbar.LENGTH_SHORT).show();
                return;
            }
            pickPhoto.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });
        renderPhotos();

        binding.name.setText(draft.name);
        Validators.clearErrorOnEdit(binding.nameLayout);
        binding.about.setText(draft.about);

        renderBirthday();
        binding.birthday.setOnClickListener(v -> openDatePicker());
        binding.birthdayLayout.setEndIconOnClickListener(v -> openDatePicker());

        binding.gender.setSimpleItems(new String[]{
                getString(R.string.gender_female), getString(R.string.gender_male), getString(R.string.gender_other)});
        binding.gender.setText(draft.gender, false);
        binding.gender.setOnItemClickListener((parent, item, position, id) ->
                draft.gender = parent.getItemAtPosition(position).toString());

        Set<String> cities = new LinkedHashSet<>(Arrays.asList(getResources().getStringArray(R.array.popular_cities)));
        cities.addAll(Arrays.asList(getResources().getStringArray(R.array.provinces)));
        binding.city.setSimpleItems(cities.toArray(new String[0]));
        binding.city.setText(draft.city, false);
        binding.city.setOnItemClickListener((parent, item, position, id) ->
                draft.city = parent.getItemAtPosition(position).toString());

        InterestPicker picker = new InterestPicker(binding.interests, draft.interests,
                getString(R.string.interests_more), EDITOR_CATALOG_CHIPS,
                () -> binding.interestsTitle.setText(getString(R.string.edit_interests, draft.interests.size())),
                () -> AddInterestBottomSheet.show(getChildFragmentManager(), draft.interests));
        getChildFragmentManager().setFragmentResultListener(AddInterestBottomSheet.REQUEST_KEY,
                getViewLifecycleOwner(), (key, result) -> {
                    ArrayList<String> values = result.getStringArrayList(AddInterestBottomSheet.KEY_SELECTED);
                    if (values != null) {
                        picker.setSelection(values);
                    }
                });
        picker.render();

        binding.save.setOnClickListener(v -> save(nav));
    }

    private void save(NavController nav) {
        if (!Validators.required(binding.nameLayout, R.string.error_name_required)) {
            return;
        }
        draft.name = Validators.text(binding.nameLayout);
        draft.about = binding.about.getText() == null ? "" : binding.about.getText().toString().trim();
        // TODO: gọi API cập nhật hồ sơ và tải ảnh mới lên.
        ProfileState.get(requireContext()).copyFrom(draft);
        // Attach to the activity so the message survives leaving this screen.
        Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.edit_saved,
                Snackbar.LENGTH_SHORT).show();
        nav.popBackStack();
    }

    private void onPhotoPicked(@Nullable Uri uri) {
        if (uri != null && binding != null) {
            draft.photos.add(ProfileState.Photo.of(uri));
            renderPhotos();
        }
    }

    private void renderPhotos() {
        binding.photoCount.setText(getString(R.string.edit_photos_count,
                draft.photos.size(), ProfileState.MAX_PHOTOS));
        binding.addPhoto.setEnabled(draft.photos.size() < ProfileState.MAX_PHOTOS);
        binding.addPhoto.setAlpha(draft.photos.size() < ProfileState.MAX_PHOTOS ? 1f : 0.5f);
        photoAdapter.notifyDataSetChanged();
    }

    private void renderBirthday() {
        binding.birthday.setText(String.format(Locale.ROOT, "%02d/%02d/%04d",
                draft.birthDay, draft.birthMonth, draft.birthYear));
    }

    private void openDatePicker() {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(draft.birthYear, draft.birthMonth - 1, draft.birthDay);
        long selection = utc.getTimeInMillis();

        Calendar latest = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        latest.add(Calendar.YEAR, -MIN_AGE);
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setEnd(latest.getTimeInMillis())
                .setOpenAt(selection)
                .setValidator(DateValidatorPointBackward.before(latest.getTimeInMillis()))
                .build();

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.edit_birthday)
                .setSelection(selection)
                .setCalendarConstraints(constraints)
                .setInputMode(MaterialDatePicker.INPUT_MODE_CALENDAR)
                .build();
        picker.addOnPositiveButtonClickListener(millis -> {
            Calendar picked = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            picked.setTimeInMillis(millis);
            draft.birthYear = picked.get(Calendar.YEAR);
            draft.birthMonth = picked.get(Calendar.MONTH) + 1;
            draft.birthDay = picked.get(Calendar.DAY_OF_MONTH);
            if (binding != null) {
                renderBirthday();
            }
        });
        picker.show(getChildFragmentManager(), "birthday");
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

    private final class PhotoAdapter extends RecyclerView.Adapter<PhotoAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemEditPhotoBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            ItemEditPhotoBinding tile = holder.tile;
            draft.photos.get(position).into(tile.photo);
            tile.photo.setContentDescription(getString(R.string.profile_photo, position + 1));
            boolean main = position == 0;
            tile.mainLabel.setText(main ? R.string.edit_photo_main : R.string.edit_photo_make_main);
            tile.mainLabel.setClickable(!main);
            tile.mainLabel.setOnClickListener(main ? null : v -> {
                int index = holder.getBindingAdapterPosition();
                if (index > 0) {
                    draft.photos.add(0, draft.photos.remove(index));
                    renderPhotos();
                }
            });
            tile.remove.setOnClickListener(v -> {
                if (draft.photos.size() <= 1) {
                    Snackbar.make(v, R.string.edit_photo_keep_one, Snackbar.LENGTH_SHORT).show();
                    return;
                }
                int index = holder.getBindingAdapterPosition();
                if (index != RecyclerView.NO_POSITION) {
                    draft.photos.remove(index);
                    renderPhotos();
                }
            });
        }

        @Override
        public int getItemCount() {
            return draft.photos.size();
        }

        final class Holder extends RecyclerView.ViewHolder {
            final ItemEditPhotoBinding tile;

            Holder(ItemEditPhotoBinding tile) {
                super(tile.getRoot());
                this.tile = tile;
            }
        }
    }
}
