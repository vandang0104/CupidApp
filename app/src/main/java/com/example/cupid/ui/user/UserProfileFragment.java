package com.example.cupid.ui.user;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.InterestModel;
import com.example.cupid.data.model.OtherUserProfile;
import com.example.cupid.data.model.SwipeRequest;
import com.example.cupid.data.model.SwipeResponse;
import com.example.cupid.data.model.UserCard;
import com.example.cupid.data.model.UserIdRequest;
import com.example.cupid.databinding.FragmentUserProfileBinding;
import com.example.cupid.ui.chat.ChatNavigator;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.friends.FriendActions;
import com.example.cupid.ui.friends.FriendButton;
import com.example.cupid.ui.home.FilterState;
import com.example.cupid.ui.match.MatchFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** Hồ sơ người khác (GET /users/{id}): nhắn tin, kết bạn, ghép đôi, hủy match, chặn. */
public class UserProfileFragment extends Fragment {

    private static final String ARG_USER_ID = "user_id";

    private FragmentUserProfileBinding binding;
    @Nullable
    private OtherUserProfile profile;

    public static Bundle args(@NonNull String userId) {
        Bundle args = new Bundle();
        args.putString(ARG_USER_ID, userId);
        return args;
    }

    private String userId() {
        return requireArguments().getString(ARG_USER_ID, "");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentUserProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, true);
        binding.back.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());
        binding.message.setOnClickListener(v -> ChatNavigator.openWith(this, userId()));
        binding.friendAction.setOnClickListener(v -> onFriendAction());
        binding.unmatch.setOnClickListener(v -> confirmUnmatch());
        binding.matchAction.setOnClickListener(v -> sendMatch());
        binding.block.setOnClickListener(v -> confirmBlock());
        load();
    }

    private void load() {
        binding.loading.setVisibility(View.VISIBLE);
        ApiClient.getApiService(requireContext()).getUser(userId())
                .enqueue(new ApiCallback<OtherUserProfile>(this) {
                    @Override
                    protected void onSuccess(@Nullable OtherUserProfile result) {
                        binding.loading.setVisibility(View.GONE);
                        if (result != null) {
                            profile = result;
                            render();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        binding.loading.setVisibility(View.GONE);
                        binding.content.setVisibility(View.GONE);
                        binding.error.setVisibility(View.VISIBLE);
                        binding.error.setText(error.is("USER_NOT_FOUND")
                                ? getString(R.string.user_profile_not_found) : error.getMessage());
                    }
                });
    }

    private void render() {
        binding.content.setVisibility(View.VISIBLE);
        binding.error.setVisibility(View.GONE);
        binding.title.setText(profile.getDisplayName());
        binding.nameAge.setText(profile.getAge() == null ? profile.getDisplayName()
                : getString(R.string.profile_name_age, profile.getDisplayName(), profile.getAge()));
        binding.username.setText(getString(R.string.user_profile_username, profile.getUsername()));
        String city = profile.getCityName();
        binding.city.setVisibility(city == null ? View.GONE : View.VISIBLE);
        binding.city.setText(city);
        boolean hasBio = profile.getBio() != null && !profile.getBio().trim().isEmpty();
        binding.about.setText(hasBio ? profile.getBio() : getString(R.string.user_profile_no_bio));

        Images.load(binding.photo, profile.getMainPhotoUrl());
        binding.photo.setContentDescription(getString(R.string.match_photo_of, profile.getDisplayName()));
        renderMorePhotos(profile.getPhotos());

        binding.interests.removeAllViews();
        List<InterestModel> interests = profile.getInterests();
        boolean hasInterests = interests != null && !interests.isEmpty();
        binding.interestsTitle.setVisibility(hasInterests ? View.VISIBLE : View.GONE);
        if (hasInterests) {
            for (InterestModel interest : interests) {
                Chip chip = Interests.badge(requireContext(), interest.getName());
                chip.setChecked(interest.isCommon());
                binding.interests.addView(chip);
            }
        }

        binding.message.setVisibility(profile.canChat() ? View.VISIBLE : View.GONE);
        binding.friendAction.setText(FriendButton.of(profile.getFriendStatus()).label);
        binding.unmatch.setVisibility(profile.getMatchId() != null ? View.VISIBLE : View.GONE);
        renderMatchButton(MatchButton.of(profile.getMatchId(), profile.getMySwipe()));
    }

    private void renderMatchButton(MatchButton state) {
        binding.matchAction.setVisibility(state == MatchButton.HIDDEN ? View.GONE : View.VISIBLE);
        binding.matchAction.setEnabled(state == MatchButton.LIKE);
        binding.matchAction.setText(state == MatchButton.SENT ? R.string.user_profile_match_sent
                : R.string.user_profile_match);
    }

    /** Ghép đôi = Thích như ở Khám phá. Người kia đã thích mình thì thành match ngay. */
    private void sendMatch() {
        if (profile == null) {
            return;
        }
        OtherUserProfile target = profile;
        binding.matchAction.setEnabled(false);
        ApiClient.getApiService(requireContext()).swipe(new SwipeRequest(target.getId(), SwipeResponse.LIKE))
                .enqueue(new ApiCallback<SwipeResponse>(this) {
                    @Override
                    protected void onSuccess(@Nullable SwipeResponse result) {
                        FilterState.markChanged(); // Người này không còn ở Khám phá nữa.
                        if (result != null && result.isMatched() && result.getMatch() != null) {
                            NavHostFragment.findNavController(UserProfileFragment.this).navigate(
                                    R.id.action_userProfile_to_match,
                                    MatchFragment.args(result.getMatch().getUser(), null));
                        } else {
                            renderMatchButton(MatchButton.SENT);
                            load();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        if (error.is("ALREADY_SWIPED")) {
                            load(); // Đã vuốt ở máy khác hoặc ở Khám phá: hiện theo trạng thái thật.
                            return;
                        }
                        binding.matchAction.setEnabled(true);
                        Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    private void renderMorePhotos(@Nullable List<UserCard.Photo> photos) {
        binding.morePhotos.removeAllViews();
        int count = photos == null ? 0 : photos.size();
        binding.morePhotos.setVisibility(count > 1 ? View.VISIBLE : View.GONE);
        float density = getResources().getDisplayMetrics().density;
        String main = profile.getMainPhotoUrl();
        for (int i = 0; i < count; i++) {
            if (photos.get(i).getUrl().equals(main)) {
                continue;
            }
            ShapeableImageView image = new ShapeableImageView(requireContext());
            image.setShapeAppearanceModel(ShapeAppearanceModel.builder(requireContext(),
                    R.style.ShapeAppearance_Cupid_Photo, 0).build());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams((int) (96 * density),
                    LinearLayout.LayoutParams.MATCH_PARENT);
            params.setMarginEnd((int) (10 * density));
            image.setContentDescription(getString(R.string.profile_photo, i + 1));
            binding.morePhotos.addView(image, params);
            Images.load(image, photos.get(i).getUrl());
        }
    }

    private void onFriendAction() {
        if (profile == null) {
            return;
        }
        // Bấm 2 lần thì server trả 409 và FriendActions đổi nút theo trạng thái thật, nên không cần khóa nút.
        FriendActions.perform(this, profile.getId(), profile.getDisplayName(), profile.getFriendStatus(),
                profile.getFriendshipId(), (status, friendshipId) -> load());
    }

    private void confirmUnmatch() {
        if (profile == null || profile.getMatchId() == null) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.user_profile_unmatch_title, profile.getDisplayName()))
                .setMessage(R.string.user_profile_unmatch_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.user_profile_unmatch, (d, w) -> ApiClient.getApiService(requireContext())
                        .unmatch(profile.getMatchId()).enqueue(new ApiCallback<Void>(this) {
                            @Override
                            protected void onSuccess(@Nullable Void nothing) {
                                Snackbar.make(binding.getRoot(), getString(R.string.user_profile_unmatched,
                                        profile.getDisplayName()), Snackbar.LENGTH_SHORT).show();
                                load();
                            }

                            @Override
                            protected void onError(@NonNull ApiError error) {
                                Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                                load();
                            }
                        }))
                .show();
    }

    private void confirmBlock() {
        if (profile == null) {
            return;
        }
        String name = profile.getDisplayName();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.user_profile_block_title, name))
                .setMessage(R.string.user_profile_block_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.user_profile_block_confirm, (d, w) -> ApiClient.getApiService(requireContext())
                        .block(new UserIdRequest(profile.getId())).enqueue(new ApiCallback<Void>(this) {
                            @Override
                            protected void onSuccess(@Nullable Void nothing) {
                                // Người bị chặn biến khỏi Khám phá: lần sau vào thì tải lại danh sách.
                                FilterState.markChanged();
                                Snackbar.make(requireActivity().findViewById(android.R.id.content),
                                        getString(R.string.user_profile_blocked, name), Snackbar.LENGTH_SHORT).show();
                                NavHostFragment.findNavController(UserProfileFragment.this).popBackStack();
                            }

                            @Override
                            protected void onError(@NonNull ApiError error) {
                                Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
                            }
                        }))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
