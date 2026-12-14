package com.example.cupid.ui.home;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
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
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.DiscoverResponse;
import com.example.cupid.data.model.InterestModel;
import com.example.cupid.data.model.SwipeRequest;
import com.example.cupid.data.model.SwipeResponse;
import com.example.cupid.data.model.UpdateLocationRequest;
import com.example.cupid.databinding.FragmentDiscoverBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.Interests;
import com.example.cupid.ui.common.OffsetPaging;
import com.example.cupid.ui.common.SystemBars;
import com.example.cupid.ui.match.MatchFragment;
import com.example.cupid.ui.user.UserProfileFragment;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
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
    /** Tự ẩn, vì thông báo này che mất nút Thích và Bỏ qua trên màn hình nhỏ. */
    private static final int HINT_DURATION_MS = 7000;
    private static final long RECENT_LOCATION_MS = 10 * 60 * 1000;
    /** Không lấy được vị trí mới thì chỉ dùng vị trí cũ trong khoảng này; cũ hơn có thể đã ở thành phố khác. */
    private static final long STALE_LOCATION_MS = 60 * 60 * 1000;
    private static final long LOCATION_WAIT_MS = 8000;

    private enum Screen {LOADING, CARD, EMPTY, ERROR, INCOMPLETE}

    private FragmentDiscoverBinding binding;
    private final List<DiscoverResponse.UserProfile> cards = new ArrayList<>();
    private int current;
    /**
     * Cộng thêm vào offset khi cả trang về toàn người đã có (danh sách server co lại nhiều hơn
     * {@link OffsetPaging#OVERLAP}), để lần tải sau đi tiếp thay vì lấy lại đúng trang đó.
     */
    private int skipped;
    private boolean hasMore;
    private boolean loaded;
    private int loadedFilterVersion = -1;
    @Nullable
    private Call<DiscoverResponse> pageCall;
    @Nullable
    private DiscoverResponse.Preferences activePreferences;
    @Nullable
    private DiscoverResponse.Preferences renderedPreferences;
    @Nullable
    private String errorMessage;
    private Screen screen = Screen.LOADING;
    private boolean locationAsked;
    private boolean locationSent;
    private boolean locationRequesting;
    private boolean locationOffHintShown;
    /** Chưa gửi được vị trí vì thiếu quyền hoặc máy tắt Vị trí; có lại thì thử tiếp khi quay về app. */
    private boolean locationBlocked;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable loadWithoutWaiting = () -> {
        if (binding != null && !loaded && pageCall == null) {
            reload();
        }
    };

    /** Xin cả hai quyền cùng lúc để người dùng chọn "Chính xác" hay "Gần đúng" (Android 12+). */
    private static final String UI_PREFS = "cupid_ui_prefs";
    private static final String KEY_PRECISE_ASKED = "precise_location_asked";
    private static final String[] LOCATION_PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};

    private final ActivityResultLauncher<String[]> locationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), granted -> {
                if (binding != null) {
                    updateLocationThenLoad();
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
        setupCardDrag();
        binding.skip.setOnClickListener(v -> dismissCard(-1, false));
        binding.like.setOnClickListener(v -> dismissCard(1, true));

        // Tab giữ lại dữ liệu khi quay về từ màn khác; chỉ tải lại khi bộ lọc đã đổi hoặc lần trước lỗi.
        boolean stale = !loaded || loadedFilterVersion != FilterState.version();
        if (stale && pageCall == null) {
            updateLocationThenLoad();
        } else {
            render();
        }
    }

    /** Quay lại từ Cài đặt sau khi bật Vị trí hoặc cấp quyền thì lấy vị trí và tải lại danh sách. */
    @Override
    public void onResume() {
        super.onResume();
        if (locationBlocked && hasLocationPermission() && isLocationOn()) {
            locationBlocked = false;
            updateLocationThenLoad();
        }
    }

    /**
     * Lấy vị trí trước rồi mới tải danh sách, để không hiện những người lọc theo vị trí cũ trên server.
     * Không có quyền, máy tắt Vị trí hoặc chưa hoàn tất hồ sơ thì tải luôn.
     */
    private void updateLocationThenLoad() {
        screen = Screen.LOADING;
        render();
        if (locationSent || !TokenManager.getInstance(requireContext()).isOnboardingCompleted()) {
            reload();
        } else if (shouldAskLocationPermission()) {
            locationAsked = true;
            rememberPreciseAsked();
            locationPermission.launch(LOCATION_PERMISSIONS);
        } else if (!hasLocationPermission()) {
            locationBlocked = true;
            reload();
        } else if (!isLocationOn()) {
            locationBlocked = true;
            showLocationOffHint();
            reload();
        } else {
            requestLocation();
        }
    }

    private void reload() {
        if (pageCall != null) {
            pageCall.cancel(); // Trang của bộ lọc cũ về sau sẽ lẫn vào danh sách mới.
            pageCall = null;
        }
        cards.clear();
        current = 0;
        skipped = 0;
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
        // Người đã vuốt biến khỏi danh sách server, nên trang kế bắt đầu sau những thẻ chưa vuốt;
        // không cộng dồn PAGE_SIZE, vì như vậy sẽ bỏ sót đúng số người vừa vuốt.
        int offset = OffsetPaging.offset(cards.size() - current) + skipped;
        pageCall = ApiClient.getApiService(requireContext()).getDiscover(OffsetPaging.limit(PAGE_SIZE), offset);
        pageCall.enqueue(new ApiCallback<DiscoverResponse>(this) {
            @Override
            protected void onSuccess(@Nullable DiscoverResponse page) {
                pageCall = null;
                loaded = true;
                boolean cardOnScreen = screen == Screen.CARD;
                if (page != null) {
                    activePreferences = page.getPreferences();
                    List<DiscoverResponse.UserProfile> items = page.getItems();
                    int added = OffsetPaging.appendNew(cards, items, DiscoverResponse.UserProfile::getId);
                    hasMore = page.isHasMore();
                    if (added == 0 && hasMore && items != null && !items.isEmpty()) {
                        skipped += items.size();
                        loadPage();
                        return;
                    }
                }
                if (cardOnScreen) {
                    return; // Trang thêm về đúng lúc đang vuốt: không vẽ lại thẻ đang bay đi.
                }
                screen = current < cards.size() ? Screen.CARD : Screen.EMPTY;
                render();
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

    /** Bấm vào thẻ: mở hồ sơ đầy đủ của người đó. */
    private void openMatch() {
        if (current < cards.size()) {
            NavHostFragment.findNavController(this).navigate(R.id.action_global_userProfile,
                    UserProfileFragment.args(cards.get(current).getId()));
        }
    }

    /**
     * Kéo thẻ bằng ngón tay như Tinder: thẻ đi theo tay và nghiêng, nhãn THÍCH / BỎ QUA hiện dần; thả tay đủ xa
     * (hoặc hất nhanh) thì gọi {@link #dismissCard} như bấm nút, chưa đủ thì bật về. Chạm rồi thả không kéo
     * vẫn là bấm thẻ (mở hồ sơ): sự kiện chạm chỉ bị giữ lại khi đã kéo quá ngưỡng của hệ thống.
     */
    @SuppressLint("ClickableViewAccessibility")
    private void setupCardDrag() {
        ViewConfiguration config = ViewConfiguration.get(requireContext());
        int touchSlop = config.getScaledTouchSlop();
        float flingVelocity = 1000f * getResources().getDisplayMetrics().density; // 1000 dp/giây
        binding.profileCard.setOnTouchListener(new View.OnTouchListener() {
            private float downX;
            private boolean dragging;
            @Nullable
            private VelocityTracker velocity;

            @Override
            public boolean onTouch(View card, MotionEvent event) {
                if (binding == null || !binding.skip.isEnabled()) {
                    return dragging; // Thẻ đang bay đi hoặc chưa có thẻ.
                }
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        // Thẻ có thể đang bật về giữa chừng: tính tiếp từ vị trí hiện tại để không bị giật.
                        downX = event.getRawX() - card.getTranslationX();
                        dragging = false;
                        card.animate().cancel();
                        binding.stampLike.animate().cancel();
                        binding.stampPass.animate().cancel();
                        velocity = VelocityTracker.obtain();
                        velocity.addMovement(event);
                        return false; // Để thẻ tự xử lý bấm (mở hồ sơ) nếu không kéo.
                    case MotionEvent.ACTION_MOVE: {
                        if (velocity != null) {
                            velocity.addMovement(event);
                        }
                        float dx = event.getRawX() - downX;
                        if (!dragging && Math.abs(dx) > touchSlop) {
                            dragging = true;
                            card.getParent().requestDisallowInterceptTouchEvent(true);
                            cancelPress(card, event);
                        }
                        if (dragging) {
                            followFinger(dx);
                        }
                        return dragging;
                    }
                    case MotionEvent.ACTION_UP: {
                        if (!dragging) {
                            recycle();
                            return false; // Không kéo: thẻ nhận UP và mở hồ sơ.
                        }
                        float dx = event.getRawX() - downX;
                        float vx = 0f;
                        if (velocity != null) {
                            velocity.addMovement(event);
                            velocity.computeCurrentVelocity(1000);
                            vx = velocity.getXVelocity();
                        }
                        recycle();
                        dragging = false;
                        int direction = CardSwipe.direction(dx, card.getWidth(), vx, flingVelocity);
                        if (direction == 0) {
                            snapBack();
                        } else {
                            dismissCard(direction, direction > 0);
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_CANCEL:
                        recycle();
                        if (dragging) {
                            dragging = false;
                            snapBack();
                            return true;
                        }
                        return false;
                    default:
                        return dragging;
                }
            }

            private void recycle() {
                if (velocity != null) {
                    velocity.recycle();
                    velocity = null;
                }
            }
        });
    }

    /** Hủy trạng thái "đang bấm" của thẻ khi bắt đầu kéo, để thả tay không mở hồ sơ. */
    private static void cancelPress(View card, MotionEvent event) {
        MotionEvent cancel = MotionEvent.obtain(event);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        card.onTouchEvent(cancel);
        cancel.recycle();
    }

    private void followFinger(float dx) {
        int width = binding.profileCard.getWidth();
        binding.profileCard.setTranslationX(dx);
        binding.profileCard.setRotation(CardSwipe.rotation(dx, width));
        float alpha = CardSwipe.stampAlpha(dx, width);
        binding.stampLike.setAlpha(dx > 0 ? alpha : 0f);
        binding.stampPass.setAlpha(dx < 0 ? alpha : 0f);
    }

    private void snapBack() {
        binding.profileCard.animate().translationX(0f).rotation(0f).setDuration(200).start();
        binding.stampLike.animate().alpha(0f).setDuration(200).start();
        binding.stampPass.animate().alpha(0f).setDuration(200).start();
    }

    /** Thẻ bay sang trái (bỏ qua) hoặc phải (thích), rồi hiện người kế tiếp. */
    private void dismissCard(int direction, boolean liked) {
        if (current >= cards.size() || !binding.skip.isEnabled()) {
            return;
        }
        DiscoverResponse.UserProfile card = cards.get(current);
        sendSwipe(card, liked);
        binding.skip.setEnabled(false);
        binding.like.setEnabled(false);
        (liked ? binding.stampLike : binding.stampPass).setAlpha(1f);
        (liked ? binding.stampPass : binding.stampLike).setAlpha(0f);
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
    }

    /**
     * Lưu lượt vuốt. Thẻ bay đi ngay, không chờ server. Đã vuốt rồi hoặc người đó không còn thì thôi;
     * thích nhau thì mở "Hai bạn hợp gu rồi!".
     */
    private void sendSwipe(DiscoverResponse.UserProfile card, boolean liked) {
        String action = liked ? SwipeResponse.LIKE : SwipeResponse.PASS;
        ApiClient.getApiService(requireContext()).swipe(new SwipeRequest(card.getId(), action))
                .enqueue(new ApiCallback<SwipeResponse>(this) {
                    @Override
                    protected void onSuccess(@Nullable SwipeResponse result) {
                        if (result != null && result.isMatched() && result.getMatch() != null) {
                            NavHostFragment.findNavController(DiscoverFragment.this).navigate(
                                    R.id.action_home_to_match,
                                    MatchFragment.args(result.getMatch().getUser(), card.getDistanceKm()));
                        } else if (liked) {
                            Snackbar.make(binding.getRoot(), getString(R.string.discover_liked, card.getDisplayName()),
                                            Snackbar.LENGTH_SHORT)
                                    .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                                    .show();
                        }
                    }

                    @Override
                    protected void onError(@NonNull ApiError error) {
                        if (error.is("ALREADY_SWIPED") || error.is("USER_NOT_FOUND")) {
                            return;
                        }
                        if (error.is(ApiError.PROFILE_INCOMPLETE)) {
                            NavHostFragment.findNavController(DiscoverFragment.this).navigate(R.id.action_home_to_birthday);
                            return;
                        }
                        Snackbar.make(binding.getRoot(), getString(R.string.discover_swipe_failed, error.getMessage()),
                                        Snackbar.LENGTH_LONG)
                                .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                                .show();
                    }
                });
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
        } else if (cards.isEmpty()) {
            binding.emptyTitle.setText(R.string.discover_empty_filtered_title);
            binding.emptyMessage.setText(R.string.discover_empty_filtered_message);
            binding.emptyAction.setText(R.string.discover_open_filter);
        } else {
            binding.emptyTitle.setText(R.string.discover_empty_swiped_title);
            binding.emptyMessage.setText(R.string.discover_empty_swiped_message);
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
        binding.stampLike.setAlpha(0f);
        binding.stampPass.setAlpha(0f);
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

        showChips(cardInterests(card));
        preloadNextPhoto();
    }

    /** Tạo chip rất chậm trên máy yếu nên dùng lại chip đã có, chỉ đổi chữ. */
    private void showChips(List<String> labels) {
        ChipGroup group = binding.commonInterests;
        for (int i = 0; i < labels.size(); i++) {
            if (i < group.getChildCount()) {
                ((Chip) group.getChildAt(i)).setText(labels.get(i));
                group.getChildAt(i).setVisibility(View.VISIBLE);
            } else {
                group.addView(Interests.badge(requireContext(), labels.get(i)));
            }
        }
        for (int i = labels.size(); i < group.getChildCount(); i++) {
            group.getChildAt(i).setVisibility(View.GONE);
        }
        group.post(this::hideOverflowingChips);
    }

    /** Hàng chip chỉ có một dòng: ẩn chip bị thẻ cắt mất thay vì hiện nửa chữ. */
    private void hideOverflowingChips() {
        if (binding == null) {
            return;
        }
        ChipGroup group = binding.commonInterests;
        int limit = group.getWidth() - group.getPaddingRight();
        for (int i = group.getChildCount() - 1; i > 0; i--) {
            if (group.getChildAt(i).getRight() > limit) {
                group.getChildAt(i).setVisibility(View.GONE);
            }
        }
    }

    private void preloadNextPhoto() {
        if (current + 1 < cards.size()) {
            Images.preload(binding.photo, cards.get(current + 1).getMainPhotoUrl());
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
        if (activePreferences == null || activePreferences == renderedPreferences
                && binding.activeFilters.getChildCount() > 0) {
            return;
        }
        renderedPreferences = activePreferences;
        binding.activeFilters.removeAllViews();
        binding.activeFilters.addView(Interests.badge(requireContext(), getString(R.string.discover_age_range,
                activePreferences.getMinAge(), activePreferences.getMaxAge())));
        binding.activeFilters.addView(Interests.badge(requireContext(), getString(R.string.discover_distance,
                activePreferences.getMaxDistanceKm())));
    }

    /**
     * Chưa có quyền nào thì hỏi. Đã có quyền gần đúng từ bản cũ thì hỏi thêm một lần để nâng lên
     * chính xác; người dùng vẫn chọn gần đúng thì thôi, không hỏi lại.
     */
    private boolean shouldAskLocationPermission() {
        if (locationAsked) {
            return false;
        }
        return !hasLocationPermission() || (!hasPreciseLocationPermission() && !preciseAskedBefore());
    }

    private boolean hasPreciseLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean preciseAskedBefore() {
        return requireContext().getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_PRECISE_ASKED, false);
    }

    private void rememberPreciseAsked() {
        requireContext().getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_PRECISE_ASKED, true).apply();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private LocationManager locationManager() {
        return (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
    }

    private boolean isLocationOn() {
        return LocationManagerCompat.isLocationEnabled(locationManager());
    }

    /** Có vị trí vừa xong thì gửi luôn; không thì xin vị trí mới, chờ lâu quá thì hiện danh sách trước. */
    @SuppressLint("MissingPermission")
    private void requestLocation() {
        if (locationRequesting) {
            handler.postDelayed(loadWithoutWaiting, LOCATION_WAIT_MS);
            return;
        }
        LocationManager manager = locationManager();
        Location known = lastKnownLocation(manager);
        if (known != null && System.currentTimeMillis() - known.getTime() < RECENT_LOCATION_MS) {
            sendLocation(known);
            return;
        }
        String provider = manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                ? LocationManager.NETWORK_PROVIDER : LocationManager.GPS_PROVIDER;
        locationRequesting = true;
        handler.postDelayed(loadWithoutWaiting, LOCATION_WAIT_MS);
        try {
            LocationManagerCompat.getCurrentLocation(manager, provider, (CancellationSignal) null,
                    ContextCompat.getMainExecutor(requireContext()),
                    location -> onLocationResult(location != null ? location : usableLastKnown(manager)));
        } catch (SecurityException | IllegalArgumentException providerNotUsable) {
            // Android cũ không cho quyền vị trí gần đúng dùng GPS.
            onLocationResult(usableLastKnown(manager));
        }
    }

    private void onLocationResult(@Nullable Location location) {
        locationRequesting = false;
        handler.removeCallbacks(loadWithoutWaiting);
        if (binding == null) {
            return;
        }
        if (location != null) {
            sendLocation(location);
        } else if (!loaded && pageCall == null) {
            reload();
        }
    }

    /** Công tắc Vị trí của máy đang tắt: nhắc một lần, vì server vẫn tính theo vị trí đã lưu trước đó. */
    private void showLocationOffHint() {
        if (locationOffHintShown) {
            return;
        }
        locationOffHintShown = true;
        Snackbar.make(binding.getRoot(), R.string.discover_location_off, HINT_DURATION_MS)
                .setAction(R.string.discover_location_turn_on, v ->
                        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
                .setAnchorView(requireActivity().findViewById(R.id.bottom_nav))
                .show();
    }

    @Nullable
    private static Location usableLastKnown(LocationManager manager) {
        Location known = lastKnownLocation(manager);
        return known != null && System.currentTimeMillis() - known.getTime() < STALE_LOCATION_MS ? known : null;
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

    /** Gửi PUT /me/location để server tính khoảng cách, xong thì tải danh sách theo vị trí đó. */
    private void sendLocation(@NonNull Location location) {
        UpdateLocationRequest request = new UpdateLocationRequest(location.getLatitude(), location.getLongitude());
        ApiClient.getApiService(requireContext()).updateLocation(request).enqueue(new ApiCallback<Void>(this) {
            @Override
            protected void onSuccess(@Nullable Void nothing) {
                locationSent = true;
                reload();
            }

            @Override
            protected void onError(@NonNull ApiError error) {
                // Không ảnh hưởng việc xem hồ sơ: server tính theo vị trí đã lưu trước đó.
                if (!loaded && pageCall == null) {
                    reload();
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(loadWithoutWaiting);
        if (pageCall != null) {
            pageCall.cancel();
            pageCall = null;
        }
        binding = null;
    }
}
