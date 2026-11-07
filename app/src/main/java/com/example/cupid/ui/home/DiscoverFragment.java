package com.example.cupid.ui.home;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.cupid.R;
import com.example.cupid.data.api.ApiCallback;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.model.DiscoverResponse;
import com.example.cupid.data.model.InterestModel;
import com.example.cupid.data.model.UpdateLocationRequest;
import com.example.cupid.databinding.FragmentDiscoverBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.SystemBars;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import retrofit2.Call;

/** 5. Khám phá — lần lượt từng hồ sơ từ GET /discover, tải thêm khi sắp hết. */
public class DiscoverFragment extends Fragment {

    private static final int PAGE_SIZE = 10;
    /** Còn từng này thẻ thì tải trang kế tiếp, để không phải chờ khi vuốt. */
    private static final int LOAD_MORE_THRESHOLD = 3;
    private static final int MAX_CARD_INTERESTS = 3;

    /** Chỉ hỏi quyền vị trí một lần mỗi lần mở app. */
    private static boolean locationAsked;

    private enum Screen {LOADING, CARD, EMPTY, ERROR, INCOMPLETE}

    private FragmentDiscoverBinding binding;
    private final List<DiscoverResponse.UserProfile> cards = new ArrayList<>();
    private int current;
    private int nextOffset;
    private boolean hasMore;
    private boolean loaded;
    private int loadedFilterVersion = -1;
    @Nullable
    private Call<DiscoverResponse> pageCall;
    @Nullable
    private DiscoverResponse.Preferences activePreferences;
    @Nullable
    private String errorMessage;
    private Screen screen = Screen.LOADING;

    private final ActivityResultLauncher<String> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    sendLastKnownLocation();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDiscoverBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SystemBars.applyPadding(binding.root, true, false);
        binding.openFilter.setOnClickListener(v -> openFilter());
        binding.activeFilters.setOnClickListener(v -> openFilter());
        binding.emptyAction.setOnClickListener(v -> onEmptyAction());
        binding.profileCard.setOnClickListener(v -> openMatch());
        binding.skip.setOnClickListener(v -> dismissCard(-1, false));
        binding.like.setOnClickListener(v -> dismissCard(1, true));

        // Tab giữ lại dữ liệu khi quay về từ màn khác; chỉ tải lại khi bộ lọc đã đổi hoặc lần trước lỗi.
        boolean stale = !loaded || loadedFilterVersion != FilterState.version();
        if (stale && pageCall == null) {
            reload();
        } else {
            render();
        }
    }

    private void reload() {
        cards.clear();
        current = 0;
        nextOffset = 0;
        hasMore = false;
        loaded = false;
        loadedFilterVersion = FilterState.version();
        screen = Screen.LOADING;
        render();
        loadPage();
    }

    private void loadPage() {
        if (pageCall != null) {
            return;
        }
        pageCall = ApiClient.getApiService(requireContext()).getDiscover(PAGE_SIZE, nextOffset);
        pageCall.enqueue(new ApiCallback<DiscoverResponse>(this) {
            @Override
            protected void onSuccess(@Nullable DiscoverResponse page) {
                pageCall = null;
                loaded = true;
                boolean cardOnScreen = screen == Screen.CARD;
                if (page != null) {
                    activePreferences = page.getPreferences();
                    if (page.getItems() != null) {
                        cards.addAll(page.getItems());
                    }
                    hasMore = page.isHasMore();
                    nextOffset += PAGE_SIZE;
                }
                if (cardOnScreen) {
                    return; // Trang thêm về đúng lúc đang vuốt: không vẽ lại thẻ đang bay đi.
                }
                screen = current < cards.size() ? Screen.CARD : Screen.EMPTY;
                render();
                askForLocationOnce();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                pageCall = null;
                if (current < cards.size()) {
                    return; // Đang còn thẻ để xem: lần vuốt sau sẽ thử tải lại.
                }
                screen = error.is(ApiError.PROFILE_INCOMPLETE) ? Screen.INCOMPLETE : Screen.ERROR;
                errorMessage = error.getMessage();
                render();
            }
        });
    }

    private void onEmptyAction() {
        if (screen == Screen.ERROR) {
            reload();
        } else if (screen == Screen.INCOMPLETE) {
            NavHostFragment.findNavController(this).navigate(R.id.action_home_to_birthday);
        } else {
            openFilter();
        }
    }

    private void openFilter() {
        NavHostFragment.findNavController(this).navigate(R.id.action_home_to_filter);
    }

    /** Thích/Bỏ qua chưa có API, nên màn Ghép đôi vẫn là dữ liệu mẫu. */
    private void openMatch() {
        NavHostFragment.findNavController(this).navigate(R.id.action_home_to_match);
    }

    /** Thẻ bay sang trái (bỏ qua) hoặc phải (thích), rồi hiện người kế tiếp. */
    private void dismissCard(int direction, boolean liked) {
        if (current >= cards.size() || !binding.skip.isEnabled()) {
            return;
        }
        binding.skip.setEnabled(false);
        binding.like.setEnabled(false);
        binding.profileCard.animate()
                .translationX(direction * binding.profileCard.getWidth() * 1.2f)
                .rotation(direction * 12f)
                .alpha(0f)
                .setDuration(320)
                .withEndAction(() -> {
                    if (binding != null) {
                        showNextCard();
                    }
                })
                .start();
        if (liked) {
            Snackbar.make(binding.getRoot(), getString(R.string.discover_liked, getString(R.string.sample_profile_first_name)),
                            Snackbar.LENGTH_SHORT)
                    .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                    .show();
        }
    }

    private void showNextCard() {
        current++;
        if (hasMore && cards.size() - current <= LOAD_MORE_THRESHOLD) {
            loadPage();
        }
        if (current < cards.size()) {
            screen = Screen.CARD;
        } else {
            screen = pageCall != null ? Screen.LOADING : Screen.EMPTY;
        }
        render();
    }

    private void render() {
        renderActiveFilters();
        binding.loading.setVisibility(screen == Screen.LOADING ? View.VISIBLE : View.GONE);
        boolean showCard = screen == Screen.CARD;
        binding.profileCard.setVisibility(showCard ? View.VISIBLE : View.INVISIBLE);
        binding.actions.setVisibility(showCard ? View.VISIBLE : View.GONE);
        boolean showMessage = screen == Screen.EMPTY || screen == Screen.ERROR || screen == Screen.INCOMPLETE;
        binding.emptyState.setVisibility(showMessage ? View.VISIBLE : View.GONE);
        if (showCard) {
            bindCard(cards.get(current));
        } else if (showMessage) {
            bindMessage();
        }
    }

    private void bindMessage() {
        if (screen == Screen.ERROR) {
            binding.emptyTitle.setText(R.string.discover_error_title);
            binding.emptyMessage.setText(errorMessage);
            binding.emptyAction.setText(R.string.action_retry);
        } else if (screen == Screen.INCOMPLETE) {
            binding.emptyTitle.setText(R.string.discover_incomplete_title);
            binding.emptyMessage.setText(errorMessage);
            binding.emptyAction.setText(R.string.discover_incomplete_action);
        } else {
            binding.emptyTitle.setText(R.string.discover_empty_title);
            binding.emptyMessage.setText(R.string.discover_empty_message);
            binding.emptyAction.setText(R.string.discover_open_filter);
        }
        binding.emptyState.setAlpha(0f);
        binding.emptyState.animate().alpha(1f).setDuration(250).start();
    }

    private void bindCard(DiscoverResponse.UserProfile card) {
        binding.profileCard.animate().cancel();
        binding.profileCard.setTranslationX(0f);
        binding.profileCard.setRotation(0f);
        binding.profileCard.setAlpha(1f);
        binding.skip.setEnabled(true);
        binding.like.setEnabled(true);

        Images.load(binding.photo, card.getMainPhotoUrl());
        binding.photo.setContentDescription(card.getDisplayName());
        binding.name.setText(getString(R.string.profile_name_age, card.getDisplayName(), card.getAge()));

        String location = locationText(card);
        binding.location.setText(location);
        binding.location.setVisibility(location.isEmpty() ? View.GONE : View.VISIBLE);

        boolean hasBio = card.getBio() != null && !card.getBio().trim().isEmpty();
        binding.quote.setVisibility(hasBio ? View.VISIBLE : View.GONE);
        if (hasBio) {
            binding.quote.setText(getString(R.string.discover_quote, card.getBio().trim()));
        }

        binding.commonInterests.removeAllViews();
        for (String interest : cardInterests(card)) {
            binding.commonInterests.addView(Interests.badge(requireContext(), interest));
        }
    }

    private String locationText(DiscoverResponse.UserProfile card) {
        String city = card.getCity() == null ? null : card.getCity().getName();
        Double km = card.getDistanceKm();
        if (city != null && km != null) {
            return getString(R.string.discover_location, city, formatKm(km));
        }
        if (km != null) {
            return getString(R.string.discover_location_distance, formatKm(km));
        }
        return city == null ? "" : city;
    }

    static String formatKm(double km) {
        return km == Math.rint(km) ? String.valueOf((long) km) : String.format(Locale.ROOT, "%.1f", km);
    }

    /** Sở thích chung đứng trước, thiếu thì thêm các sở thích khác của người đó. */
    private static List<String> cardInterests(DiscoverResponse.UserProfile card) {
        List<String> names = commonInterests(card);
        if (card.getInterests() != null) {
            for (InterestModel interest : card.getInterests()) {
                if (!interest.isCommon()) {
                    names.add(interest.getName());
                }
            }
        }
        return names.subList(0, Math.min(MAX_CARD_INTERESTS, names.size()));
    }

    private static List<String> commonInterests(DiscoverResponse.UserProfile card) {
        ArrayList<String> names = new ArrayList<>();
        if (card.getInterests() != null) {
            for (InterestModel interest : card.getInterests()) {
                if (interest.isCommon()) {
                    names.add(interest.getName());
                }
            }
        }
        return names;
    }

    private void renderActiveFilters() {
        binding.activeFilters.removeAllViews();
        if (activePreferences == null) {
            return;
        }
        binding.activeFilters.addView(Interests.badge(requireContext(), getString(R.string.discover_age_range,
                activePreferences.getMinAge(), activePreferences.getMaxAge())));
        binding.activeFilters.addView(Interests.badge(requireContext(), getString(R.string.discover_distance,
                activePreferences.getMaxDistanceKm())));
    }

    private void askForLocationOnce() {
        if (locationAsked) {
            return;
        }
        locationAsked = true;
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            sendLastKnownLocation();
        } else {
            locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
    }

    /** Xin vị trí hiện tại; không lấy được thì dùng vị trí gần nhất máy còn nhớ. */
    @SuppressLint("MissingPermission")
    private void sendLastKnownLocation() {
        if (getContext() == null) {
            return;
        }
        LocationManager manager = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        String provider = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
        if (!manager.isProviderEnabled(provider)) {
            sendLocation(lastKnownLocation(manager));
            return;
        }
        LocationManagerCompat.getCurrentLocation(manager, provider, (CancellationSignal) null,
                ContextCompat.getMainExecutor(requireContext()), location ->
                        sendLocation(location != null ? location : lastKnownLocation(manager)));
    }

    @SuppressLint("MissingPermission")
    @Nullable
    private static Location lastKnownLocation(LocationManager manager) {
        Location latest = null;
        for (String provider : manager.getProviders(true)) {
            Location candidate = manager.getLastKnownLocation(provider);
            if (candidate != null && (latest == null || candidate.getTime() > latest.getTime())) {
                latest = candidate;
            }
        }
        return latest;
    }

    /** Gửi PUT /me/location để server tính khoảng cách. Chưa có vị trí thì server dùng tọa độ thành phố. */
    private void sendLocation(@Nullable Location location) {
        if (location == null || !isAdded()) {
            return;
        }
        UpdateLocationRequest request = new UpdateLocationRequest(location.getLatitude(), location.getLongitude());
        ApiClient.getApiService(requireContext()).updateLocation(request).enqueue(new ApiCallback<Void>(this) {
            @Override
            protected void onSuccess(@Nullable Void nothing) {
                // Danh sách đang có được lọc theo vị trí cũ, kể cả khi đang trống.
                if (screen == Screen.CARD || screen == Screen.EMPTY) {
                    reload();
                }
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                // Không ảnh hưởng việc xem hồ sơ; lần mở app sau sẽ gửi lại.
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (pageCall != null) {
            pageCall.cancel();
            pageCall = null;
        }
        binding = null;
    }
}
