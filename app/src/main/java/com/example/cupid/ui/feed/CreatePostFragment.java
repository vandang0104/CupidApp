package com.example.cupid.ui.feed;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.Post;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.FragmentCreatePostBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.PhotoUploader;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;

/** 7.1 Đăng bài — POST /posts multipart: chữ (không bắt buộc) và tối đa 4 ảnh. */
public class CreatePostFragment extends Fragment {

    private static final int MAX_PHOTOS = 4;
    private static final int THUMB_DP = 96;

    private FragmentCreatePostBinding binding;
    private final ArrayList<Uri> photos = new ArrayList<>();
    private boolean posting;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotos =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS), uris -> {
                for (Uri uri : uris) {
                    if (photos.size() < MAX_PHOTOS && !photos.contains(uri)) {
                        photos.add(uri);
                    }
                }
                if (binding != null) {
                    renderPhotos();
                    renderSubmit();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCreatePostBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        UserProfileResponse me = ProfileRepository.cached();
        if (me != null) {
            binding.authorName.setText(me.getAge() == null ? me.getDisplayName()
                    : getString(R.string.profile_name_age, me.getDisplayName(), me.getAge()));
            binding.authorCity.setText(me.getCity() == null ? null : me.getCity().getName());
            Images.load(binding.authorAvatar, me.getMainPhotoUrl());
        }

        binding.postInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                renderCounter();
                renderSubmit();
            }
        });

        // Không có API bản nháp và quyền xem bài: giữ như thiết kế.
        binding.draftBtn.setOnClickListener(v -> {
            Toast.makeText(requireContext(), R.string.post_draft_toast, Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).popBackStack();
        });
        binding.privacySelector.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(), R.string.feature_coming_soon, Snackbar.LENGTH_SHORT).show());

        binding.addPhotoCard.setOnClickListener(v -> {
            if (photos.size() >= MAX_PHOTOS) {
                Snackbar.make(binding.getRoot(), R.string.post_photos_full, Snackbar.LENGTH_SHORT).show();
                return;
            }
            pickPhotos.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        });
        binding.submitPostBtn.setOnClickListener(v -> submit());

        renderCounter();
        renderPhotos();
        renderSubmit();
    }

    private String content() {
        return binding.postInput.getText() == null ? "" : binding.postInput.getText().toString().trim();
    }

    private void renderCounter() {
        int length = binding.postInput.getText() == null ? 0 : binding.postInput.getText().length();
        binding.charCounter.setText(getString(R.string.post_char_count, length));
    }

    /** Server trả EMPTY_POST nếu không chữ không ảnh, nên khóa nút trước. */
    private void renderSubmit() {
        boolean ready = !posting && (!content().isEmpty() || !photos.isEmpty());
        binding.submitPostBtn.setEnabled(ready);
        binding.submitPostBtn.setText(posting ? R.string.post_submitting : R.string.post_submit);
    }

    private void renderPhotos() {
        binding.selectedPhotos.removeAllViews();
        binding.selectedPhotosScroll.setVisibility(photos.isEmpty() ? View.GONE : View.VISIBLE);
        float density = getResources().getDisplayMetrics().density;
        int size = (int) (THUMB_DP * density);
        for (int i = 0; i < photos.size(); i++) {
            Uri uri = photos.get(i);
            ShapeableImageView thumb = new ShapeableImageView(requireContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
            params.setMarginEnd((int) (8 * density));
            thumb.setLayoutParams(params);
            thumb.setScaleType(ShapeableImageView.ScaleType.CENTER_CROP);
            thumb.setShapeAppearanceModel(ShapeAppearanceModel.builder().setAllCornerSizes(12 * density).build());
            thumb.setContentDescription(getString(R.string.post_photo_remove, i + 1));
            thumb.setImageURI(uri);
            thumb.setOnClickListener(v -> {
                if (!posting) {
                    photos.remove(uri);
                    renderPhotos();
                    renderSubmit();
                }
            });
            binding.selectedPhotos.addView(thumb);
        }
        binding.addPhotoCard.setAlpha(photos.size() >= MAX_PHOTOS ? 0.5f : 1f);
    }

    private void submit() {
        if (posting || (content().isEmpty() && photos.isEmpty())) {
            return;
        }
        posting = true;
        renderSubmit();
        prepareParts(0, new ArrayList<>());
    }

    /** Nén từng ảnh (≤ 5 MB) thành field "images", xong hết mới gửi. */
    private void prepareParts(int index, List<MultipartBody.Part> parts) {
        if (index >= photos.size()) {
            send(parts);
            return;
        }
        PhotoUploader.prepare(requireContext(), photos.get(index), "images", new PhotoUploader.Listener() {
            @Override
            public void onReady(@NonNull MultipartBody.Part part) {
                if (binding == null) {
                    return;
                }
                parts.add(part);
                prepareParts(index + 1, parts);
            }

            @Override
            public void onFailed() {
                if (binding == null) {
                    return;
                }
                posting = false;
                renderSubmit();
                Snackbar.make(binding.getRoot(), R.string.edit_photo_invalid, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void send(List<MultipartBody.Part> parts) {
        String text = content();
        // Bài chỉ có ảnh thì bỏ hẳn field content (Retrofit không gửi part null).
        RequestBody content = text.isEmpty() ? null : RequestBody.create(text, MediaType.parse("text/plain"));
        ApiClient.getApiService(requireContext()).createPost(content, parts)
                .enqueue(new ApiCallback<Post>(this) {
                    @Override
                    protected void onSuccess(@Nullable Post post) {
                        if (post != null) {
                            PostBinder.publish(CreatePostFragment.this, PostBinder.RESULT_POST_CREATED,
                                    post.getId(), post);
                        }
                        Toast.makeText(requireContext(), R.string.post_success_toast, Toast.LENGTH_SHORT).show();
                        NavHostFragment.findNavController(CreatePostFragment.this).popBackStack();
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        posting = false;
                        renderSubmit();
                        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
