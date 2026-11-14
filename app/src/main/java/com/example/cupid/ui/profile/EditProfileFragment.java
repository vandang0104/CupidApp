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
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.CityModel;
import com.example.cupid.data.model.UpdateInterestsRequest;
import com.example.cupid.data.model.UpdateProfileRequest;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.InterestCatalog;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentEditProfileBinding;
import com.example.cupid.databinding.ItemEditPhotoBinding;
import com.example.cupid.ui.common.AddInterestBottomSheet;
import com.example.cupid.ui.home.FilterState;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.InterestPicker;
import com.example.cupid.ui.common.LandscapeLayout;
import com.example.cupid.ui.common.PhotoUploader;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.common.Validators;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TimeZone;

import okhttp3.MultipartBody;
import retrofit2.Call;

/**
 * 10.1 Chỉnh sửa hồ sơ. Thông tin và sở thích gửi khi bấm "Lưu thay đổi" (chỉ phần đã đổi).
 * Ảnh thì lưu ngay từng thao tác, vì API thêm/xóa/đặt ảnh chính là các lệnh riêng.
 */
public class EditProfileFragment extends Fragment {

    private static final int EDITOR_CATALOG_CHIPS = 6;
    private static final int MIN_AGE = 18;
    private static final int MIN_HEIGHT = 140;
    private static final int MAX_HEIGHT = 200;
    private static final int DEFAULT_PICKER_YEAR = 2000;
    private static final String USERNAME_PATTERN = "^[a-z0-9_.]{3,30}$";

    private FragmentEditProfileBinding binding;
    @Nullable
    private ProfileState draft;
    private boolean photoBusy;
    private final List<CityModel> cities = new ArrayList<>();
    private final PhotoAdapter photoAdapter = new PhotoAdapter();

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::onPhotoPicked);

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            draft = ProfileState.readFrom(savedInstanceState);
        }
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
        binding.save.setEnabled(false);

        UserProfileResponse me = ProfileRepository.cached();
        if (draft == null && me != null) {
            draft = ProfileState.from(me);
        }
        if (draft != null) {
            bindForm();
        }
        if (me == null) {
            // Vừa mở lại app hoặc Home chưa tải xong: phải có bản gốc thì mới biết trường nào đã đổi.
            fetchProfile(nav);
        }
    }

    private void fetchProfile(NavController nav) {
        ProfileRepository.load(requireContext(), new ApiCallback<UserProfileResponse>(this) {
            @Override
            protected void onSuccess(@Nullable UserProfileResponse me) {
                if (draft == null && me != null) {
                    draft = ProfileState.from(me);
                    bindForm();
                }
                binding.save.setEnabled(me != null);
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                Snackbar.make(requireActivity().findViewById(android.R.id.content),
                        error.getMessage(), Snackbar.LENGTH_LONG).show();
                nav.popBackStack();
            }
        });
    }

    private void bindForm() {
        NavController nav = NavHostFragment.findNavController(this);
        binding.save.setEnabled(ProfileRepository.cached() != null);

        binding.photos.setLayoutManager(new GridLayoutManager(requireContext(),
                getResources().getInteger(R.integer.edit_photo_columns)));
        binding.photos.setAdapter(photoAdapter);
        binding.addPhoto.setOnClickListener(v -> {
            if (photoBusy) {
                return;
            }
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
        binding.username.setText(draft.username);
        Validators.clearErrorOnEdit(binding.nameLayout, binding.usernameLayout);
        binding.about.setText(draft.about);

        renderBirthday();
        binding.birthday.setOnClickListener(v -> openDatePicker());
        binding.birthdayLayout.setEndIconOnClickListener(v -> openDatePicker());

        String[] genders = {ProfileState.GENDER_FEMALE, ProfileState.GENDER_MALE, ProfileState.GENDER_OTHER};
        binding.gender.setSimpleItems(new String[]{getString(R.string.gender_female),
                getString(R.string.gender_male), getString(R.string.gender_other)});
        if (draft.gender != null) {
            binding.gender.setText(getString(ProfileState.genderLabel(draft.gender)), false);
        }
        binding.gender.setOnItemClickListener((parent, item, position, id) -> {
            String label = parent.getItemAtPosition(position).toString();
            for (String gender : genders) {
                if (getString(ProfileState.genderLabel(gender)).equals(label)) {
                    draft.gender = gender;
                }
            }
        });

        binding.city.setText(draft.cityName, false);
        binding.city.setOnItemClickListener((parent, item, position, id) -> {
            String name = parent.getItemAtPosition(position).toString();
            for (CityModel city : cities) {
                if (city.getName().equals(name)) {
                    draft.cityId = city.getId();
                    draft.cityName = city.getName();
                    return;
                }
            }
        });
        fetchCities();

        String[] heights = new String[MAX_HEIGHT - MIN_HEIGHT + 1];
        for (int i = 0; i < heights.length; i++) {
            heights[i] = String.valueOf(MIN_HEIGHT + i);
        }
        binding.height.setSimpleItems(heights);
        if (draft.heightCm != null) {
            binding.height.setText(String.valueOf(draft.heightCm), false);
        }
        binding.height.setOnItemClickListener((parent, item, position, id) ->
                draft.heightCm = Integer.valueOf(parent.getItemAtPosition(position).toString()));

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
        InterestCatalog.ensureLoaded(requireContext(), new InterestCatalog.Listener() {
            @Override
            public void onReady() {
                if (binding != null) {
                    picker.render();
                }
            }

            @Override
            public void onFailed(@NonNull ApiError error) {
                // Vẫn sửa được phần khác; khi đổi sở thích sẽ báo lỗi lúc lưu.
            }
        });

        binding.save.setOnClickListener(v -> save(nav));
    }

    private void fetchCities() {
        Call<List<CityModel>> call = ApiClient.getApiService(requireContext()).getCities(null);
        call.enqueue(new ApiCallback<List<CityModel>>(this) {
            @Override
            protected void onSuccess(@Nullable List<CityModel> result) {
                if (result == null) {
                    return;
                }
                cities.clear();
                cities.addAll(result);
                String[] names = new String[result.size()];
                for (int i = 0; i < names.length; i++) {
                    names[i] = result.get(i).getName();
                }
                binding.city.setSimpleItems(names);
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                // Vẫn giữ thành phố hiện tại, chỉ là chưa đổi được.
            }
        });
    }

    private void save(NavController nav) {
        UserProfileResponse me = ProfileRepository.cached();
        if (draft == null || me == null || !binding.save.isEnabled()) {
            return;
        }
        boolean valid = Validators.required(binding.nameLayout, R.string.error_name_required);
        String username = Validators.text(binding.usernameLayout).toLowerCase(Locale.ROOT);
        if (!username.matches(USERNAME_PATTERN)) {
            binding.usernameLayout.setError(getString(R.string.error_username));
            valid = false;
        }
        if (!valid) {
            return;
        }
        draft.name = Validators.text(binding.nameLayout);
        draft.username = username;
        draft.about = binding.about.getText() == null ? "" : binding.about.getText().toString().trim();

        boolean interestsChanged = interestsChanged(me);
        List<Integer> interestIds = null;
        if (interestsChanged) {
            interestIds = InterestCatalog.idsOf(draft.interests);
            if (interestIds == null) {
                // Danh sách chưa tải được: thử tải lại rồi lưu.
                binding.save.setEnabled(false);
                InterestCatalog.ensureLoaded(requireContext(), new InterestCatalog.Listener() {
                    @Override
                    public void onReady() {
                        if (binding != null) {
                            binding.save.setEnabled(true);
                            if (InterestCatalog.idsOf(draft.interests) != null) {
                                save(nav);
                            } else {
                                Snackbar.make(binding.getRoot(), R.string.interests_reselect, Snackbar.LENGTH_LONG).show();
                            }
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
                return;
            }
        }

        UpdateProfileRequest changes = new UpdateProfileRequest();
        boolean profileChanged = collectChanges(me, changes);
        List<Integer> idsToSave = interestIds;
        if (profileChanged) {
            binding.save.setEnabled(false);
            ApiClient.getApiService(requireContext()).updateProfile(changes)
                    .enqueue(new ApiCallback<UserProfileResponse>(this) {
                        @Override
                        protected void onSuccess(@Nullable UserProfileResponse updated) {
                            ProfileRepository.update(requireContext(), updated);
                            FilterState.markChanged();
                            saveInterests(idsToSave, nav);
                        }

                        @Override
                        protected void onError(@NonNull ApiError error) {
                            showSaveError(error);
                        }
                    });
        } else {
            saveInterests(idsToSave, nav);
        }
    }

    private boolean interestsChanged(UserProfileResponse me) {
        List<String> saved = new ArrayList<>();
        if (me.getInterests() != null) {
            for (UserProfileResponse.InterestDto interest : me.getInterests()) {
                saved.add(interest.getName());
            }
        }
        return !new HashSet<>(saved).equals(new HashSet<>(draft.interests));
    }

    /** Chỉ điền trường đã đổi (API yêu cầu vậy). Trả về true nếu có gì để gửi. */
    private boolean collectChanges(UserProfileResponse me, UpdateProfileRequest changes) {
        boolean changed = false;
        if (!draft.name.equals(me.getDisplayName())) {
            changes.setDisplayName(draft.name);
            changed = true;
        }
        if (!draft.username.equals(me.getUsername())) {
            changes.setUsername(draft.username);
            changed = true;
        }
        if (draft.hasBirthDate() && !Objects.equals(draft.birthDateForApi(), me.getBirthDate())) {
            changes.setBirthDate(draft.birthDateForApi());
            changed = true;
        }
        if (draft.gender != null && !draft.gender.equals(me.getGender())) {
            changes.setGender(draft.gender);
            changed = true;
        }
        Integer savedCity = me.getCity() == null ? null : me.getCity().getId();
        if (draft.cityId != null && !draft.cityId.equals(savedCity)) {
            changes.setCityId(draft.cityId);
            changed = true;
        }
        if (draft.heightCm != null && !draft.heightCm.equals(me.getHeightCm())) {
            changes.setHeightCm(draft.heightCm);
            changed = true;
        }
        String savedBio = me.getBio() == null ? "" : me.getBio();
        if (!draft.about.equals(savedBio)) {
            changes.setBio(draft.about);
            changed = true;
        }
        return changed;
    }

    private void saveInterests(@Nullable List<Integer> interestIds, NavController nav) {
        if (interestIds == null) {
            finishSaving(nav);
            return;
        }
        binding.save.setEnabled(false);
        ApiClient.getApiService(requireContext()).updateInterests(new UpdateInterestsRequest(interestIds))
                .enqueue(new ApiCallback<UserProfileResponse>(this) {
                    @Override
                    protected void onSuccess(@Nullable UserProfileResponse updated) {
                        ProfileRepository.update(requireContext(), updated);
                        FilterState.markChanged();
                        finishSaving(nav);
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        showSaveError(error);
                    }
                });
    }

    private void finishSaving(NavController nav) {
        // Attach to the activity so the message survives leaving this screen.
        Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.edit_saved,
                Snackbar.LENGTH_SHORT).show();
        nav.popBackStack();
    }

    private void showSaveError(ApiError error) {
        binding.save.setEnabled(true);
        String nameProblem = error.fieldMessage("displayName");
        String usernameProblem = error.fieldMessage("username");
        if (error.is("USERNAME_TAKEN")) {
            binding.usernameLayout.setError(error.getMessage());
        } else if (usernameProblem != null) {
            binding.usernameLayout.setError(usernameProblem);
        } else if (nameProblem != null) {
            binding.nameLayout.setError(nameProblem);
        } else {
            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
        }
    }

    private void onPhotoPicked(@Nullable Uri uri) {
        if (uri == null || binding == null) {
            return;
        }
        setPhotoBusy(true);
        PhotoUploader.prepare(requireContext(), uri, "photo", new PhotoUploader.Listener() {
            @Override
            public void onReady(@NonNull MultipartBody.Part part) {
                if (binding != null) {
                    ApiClient.getApiService(requireContext()).uploadPhoto(part).enqueue(photoCallback());
                }
            }

            @Override
            public void onFailed() {
                if (binding != null) {
                    setPhotoBusy(false);
                    Snackbar.make(binding.getRoot(), R.string.edit_photo_invalid, Snackbar.LENGTH_LONG).show();
                }
            }
        });
    }

    /** Mọi API ảnh đều trả về hồ sơ đầy đủ, chỉ cần vẽ lại danh sách ảnh theo đó. */
    private ApiCallback<UserProfileResponse> photoCallback() {
        return new ApiCallback<UserProfileResponse>(this) {
            @Override
            protected void onSuccess(@Nullable UserProfileResponse updated) {
                setPhotoBusy(false);
                ProfileRepository.update(requireContext(), updated);
                if (updated != null && draft != null) {
                    draft.setPhotos(updated);
                    renderPhotos();
                }
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                setPhotoBusy(false);
                Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
            }
        };
    }

    private void setPhotoBusy(boolean busy) {
        photoBusy = busy;
        binding.addPhotoLabel.setText(busy ? R.string.edit_photo_uploading : R.string.edit_photo_add);
        renderPhotos();
    }

    private void renderPhotos() {
        binding.photoCount.setText(getString(R.string.edit_photos_count,
                draft.photos.size(), ProfileState.MAX_PHOTOS));
        boolean canAdd = !photoBusy && draft.photos.size() < ProfileState.MAX_PHOTOS;
        binding.addPhoto.setEnabled(canAdd);
        binding.addPhoto.setAlpha(canAdd ? 1f : 0.5f);
        photoAdapter.notifyDataSetChanged();
    }

    private void renderBirthday() {
        binding.birthday.setText(draft.hasBirthDate() ? String.format(Locale.ROOT, "%02d/%02d/%04d",
                draft.birthDay, draft.birthMonth, draft.birthYear) : "");
    }

    private void openDatePicker() {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        if (draft.hasBirthDate()) {
            utc.set(draft.birthYear, draft.birthMonth - 1, draft.birthDay);
        } else {
            utc.set(DEFAULT_PICKER_YEAR, Calendar.JANUARY, 1);
        }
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
        if (draft != null) {
            if (binding != null) {
                draft.name = Validators.text(binding.nameLayout);
                draft.username = Validators.text(binding.usernameLayout);
                draft.about = binding.about.getText() == null ? "" : binding.about.getText().toString();
            }
            draft.writeTo(outState);
        }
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
            ProfileState.Photo photo = draft.photos.get(position);
            Images.load(tile.photo, photo.url);
            tile.photo.setContentDescription(getString(R.string.profile_photo, position + 1));

            // Server sắp ảnh theo vị trí, ảnh chính luôn đứng đầu.
            boolean main = position == 0;
            tile.mainLabel.setText(main ? R.string.edit_photo_main : R.string.edit_photo_make_main);
            tile.mainLabel.setClickable(!main);
            tile.mainLabel.setOnClickListener(main ? null : v -> {
                if (!photoBusy) {
                    setPhotoBusy(true);
                    ApiClient.getApiService(requireContext()).setMainPhoto(photo.id).enqueue(photoCallback());
                }
            });
            tile.remove.setOnClickListener(v -> {
                if (photoBusy) {
                    return;
                }
                if (draft.photos.size() <= 1) {
                    Snackbar.make(v, R.string.edit_photo_keep_one, Snackbar.LENGTH_SHORT).show();
                    return;
                }
                setPhotoBusy(true);
                ApiClient.getApiService(requireContext()).deletePhoto(photo.id).enqueue(photoCallback());
            });
        }

        @Override
        public int getItemCount() {
            return draft == null ? 0 : draft.photos.size();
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
