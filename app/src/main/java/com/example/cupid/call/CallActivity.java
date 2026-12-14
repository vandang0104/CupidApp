package com.example.cupid.call;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;

import com.example.cupid.R;
import com.example.cupid.data.api.AccountLock;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.api.ApiError;
import com.example.cupid.data.api.ApiService;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.CallInfo;
import com.example.cupid.data.model.CallResponse;
import com.example.cupid.data.model.CreateCallRequest;
import com.example.cupid.data.model.UserProfileResponse;
import com.example.cupid.data.model.ZegoRoom;
import com.example.cupid.data.realtime.RealtimeClient;
import com.example.cupid.data.repo.ProfileRepository;
import com.example.cupid.databinding.ActivityCallBinding;
import com.example.cupid.ui.common.Images;
import com.example.cupid.ui.common.Session;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.gson.Gson;
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallConfig;
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallFragment;

import java.lang.ref.WeakReference;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Màn gọi, dùng cho cả ba giai đoạn của một cuộc gọi:
 * <ul>
 *   <li>Gọi đi: xin quyền → POST /calls → "Đang gọi…" (nút Hủy) → nhận call:accepted thì vào phòng.</li>
 *   <li>Cuộc gọi đến: chuông + rung, Nghe (POST accept rồi vào phòng) / Từ chối (POST reject).</li>
 *   <li>Trong phòng: giao diện gọi dựng sẵn của ZEGOCLOUD; cúp máy → POST end; nhận call:ended → thoát.</li>
 * </ul>
 * Báo cuộc gọi đi qua REST + socket của backend; ZEGOCLOUD chỉ lo hình và tiếng. Suốt lúc màn này mở,
 * socket được giữ ({@link RealtimeClient#holdForCall}) để server không tưởng mình mất kết nối.
 */
public class CallActivity extends AppCompatActivity implements RealtimeClient.Listener {

    private static final String EXTRA_MODE = "mode";
    private static final String EXTRA_CALLEE_ID = "callee_id";
    private static final String EXTRA_NAME = "name";
    private static final String EXTRA_PHOTO = "photo";
    private static final String EXTRA_TYPE = "type";
    private static final String EXTRA_CALL = "call";
    private static final String EXTRA_ZEGO = "zego";
    private static final String EXTRA_CALL_ID = "call_id";

    /** Bấm nút gọi. */
    private static final int MODE_START = 1;
    /** Đã có dữ liệu cuộc gọi (socket call:incoming, hoặc GET /calls/current lúc mở lại app). */
    private static final int MODE_SHOW = 2;
    /** Chạm push INCOMING_CALL: hỏi lại server xem cuộc gọi còn đổ chuông không. */
    private static final int MODE_FROM_PUSH = 3;

    /** Mở màn gọi xong, trong khoảng này coi như màn đã mở để không mở trùng. */
    private static final long LAUNCH_GRACE_MS = 3000;
    /** Mở từ push lúc màn hình tắt: giữ màn sáng chừng này để người dùng kịp thấy cuộc gọi. */
    private static final long WAKE_SCREEN_MS = 10_000;

    private enum Stage { PREPARING, OUTGOING, INCOMING, ROOM, DONE }

    private static volatile boolean open;
    private static volatile long launchedAt;
    /** Cuộc gọi màn gọi đang hiện (kể cả lúc mở từ push, chưa hỏi xong server). */
    @Nullable
    private static volatile String shownCallId;
    @Nullable
    private static WeakReference<CallActivity> current;

    private final Gson gson = new Gson();
    private ActivityCallBinding binding;
    private Ringer ringer;
    private ApiService api;
    private Stage stage = Stage.PREPARING;
    @Nullable
    private CallInfo call;
    @Nullable
    private ZegoRoom zego;
    private boolean video = true;
    /** Ảnh người kia như ở màn đổ chuông, để phòng gọi hiện avatar thay vì chữ cái. */
    @Nullable
    private String peerPhotoUrl;
    /** Cuộc gọi đã có kết cục (server báo, hoặc mình đã gửi hủy/từ chối/kết thúc): không gửi gì thêm. */
    private boolean settled;
    /** Bấm Hủy khi POST /calls chưa trả về: trả về rồi thì hủy ngay. */
    private boolean abandoned;
    @Nullable
    private ZegoUIKitPrebuiltCallFragment roomFragment;
    private long sessionEndMark;

    @Nullable
    private Runnable onPermissionGranted;
    private final ActivityResultLauncher<String[]> permissionRequest = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Runnable next = onPermissionGranted;
                onPermissionGranted = null;
                if (next == null) {
                    return;
                }
                if (hasCallPermissions()) {
                    next.run();
                } else {
                    onPermissionDenied();
                }
            });

    // ---- Mở màn gọi ----

    /** Bấm nút gọi video / gọi thoại. */
    public static void startCall(@NonNull Context context, @NonNull String calleeId, @Nullable String name,
                                 @Nullable String photoUrl, @NonNull String type) {
        if (bringToFrontIfOpen(context)) {
            return;
        }
        launch(context, new Intent(context, CallActivity.class)
                .putExtra(EXTRA_MODE, MODE_START)
                .putExtra(EXTRA_CALLEE_ID, calleeId)
                .putExtra(EXTRA_NAME, name)
                .putExtra(EXTRA_PHOTO, photoUrl)
                .putExtra(EXTRA_TYPE, type));
    }

    /** Có cuộc gọi đến qua socket, hoặc mở lại app khi cuộc gọi còn dang dở. */
    static void show(@NonNull Context context, @NonNull CallInfo call, @Nullable ZegoRoom zego) {
        if (bringToFrontIfOpen(context)) {
            return;
        }
        Gson gson = new Gson();
        launch(context, new Intent(context, CallActivity.class)
                .putExtra(EXTRA_MODE, MODE_SHOW)
                .putExtra(EXTRA_CALL, gson.toJson(call))
                .putExtra(EXTRA_ZEGO, zego == null ? null : gson.toJson(zego)));
    }

    /** Chạm push INCOMING_CALL. */
    public static void openFromPush(@NonNull Context context, @Nullable String callId) {
        if (bringToFrontIfOpen(context)) {
            return;
        }
        launch(context, new Intent(context, CallActivity.class)
                .putExtra(EXTRA_MODE, MODE_FROM_PUSH)
                .putExtra(EXTRA_CALL_ID, callId));
    }

    /** Intent mở màn gọi từ notification cuộc gọi đến (app đang mở nhưng vẫn nhận push). */
    @NonNull
    public static Intent pushIntent(@NonNull Context context, @Nullable String callId) {
        return new Intent(context, CallActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_MODE, MODE_FROM_PUSH)
                .putExtra(EXTRA_CALL_ID, callId);
    }

    /** Màn gọi đang hiện đúng cuộc gọi này: push cuộc gọi đến của nó không cần hiện nữa. */
    static boolean isShowing(@NonNull String callId) {
        return open && callId.equals(shownCallId);
    }

    /**
     * Push báo cuộc gọi nhỡ / bị hủy (có thể đến trước sự kiện socket, hoặc khi socket chưa nối): màn gọi
     * còn đổ chuông cho cuộc gọi đó thì đóng. Đã vào phòng thì không đụng tới.
     */
    static void dismissIfRinging(@NonNull String callId) {
        new Handler(Looper.getMainLooper()).post(() -> {
            CallActivity screen = current == null ? null : current.get();
            if (screen != null && !screen.isGone() && callId.equals(shownCallId)
                    && (screen.stage == Stage.INCOMING || screen.stage == Stage.PREPARING)) {
                screen.settled = true;
                screen.closeWith(R.string.call_finished);
            }
        });
    }

    /** Đang có màn gọi (hoặc vừa mở một màn gọi): mỗi lúc chỉ một cuộc gọi. */
    static boolean isOpen() {
        return open || SystemClock.elapsedRealtime() - launchedAt < LAUNCH_GRACE_MS;
    }

    private static boolean bringToFrontIfOpen(@NonNull Context context) {
        if (!isOpen()) {
            return false;
        }
        Intent front = new Intent(context, CallActivity.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        if (!(context instanceof android.app.Activity)) {
            front.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(front);
        return true;
    }

    private static void launch(@NonNull Context context, @NonNull Intent intent) {
        if (!(context instanceof android.app.Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        launchedAt = SystemClock.elapsedRealtime();
        context.startActivity(intent);
    }

    // ---- Vòng đời ----

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        showOverLockScreen();
        binding = ActivityCallBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        if (savedInstanceState != null) {
            // Hệ thống dựng lại màn sau khi app bị dừng: cuộc gọi cũ không còn tiếp tục được.
            settled = true;
            finish();
            return;
        }
        open = true;
        current = new WeakReference<>(this);
        ringer = new Ringer(this);
        api = ApiClient.getApiService(this);
        if (ProfileRepository.cached() == null) {
            ProfileRepository.load(this, null); // Mở từ push lúc app tắt: cần ảnh của mình cho phòng gọi.
        }
        RealtimeClient.addListener(this);
        RealtimeClient.holdForCall(this);
        watchSessionEnd();

        binding.decline.setOnClickListener(v -> onDeclinePressed());
        binding.accept.setOnClickListener(v -> onAcceptPressed());
        // Nút Back lúc đổ chuông = Hủy / Từ chối. Trong phòng, giao diện của ZEGOCLOUD tự xử lý Back.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                onDeclinePressed();
            }
        });

        Intent intent = getIntent();
        switch (intent.getIntExtra(EXTRA_MODE, 0)) {
            case MODE_START:
                startOutgoing(intent);
                break;
            case MODE_SHOW:
                call = gson.fromJson(intent.getStringExtra(EXTRA_CALL), CallInfo.class);
                String zegoJson = intent.getStringExtra(EXTRA_ZEGO);
                zego = zegoJson == null ? null : gson.fromJson(zegoJson, ZegoRoom.class);
                if (call == null) {
                    closeWith(R.string.call_finished);
                } else {
                    showCall(call);
                }
                break;
            case MODE_FROM_PUSH:
                wakeScreen();
                fetchFromPush(intent.getStringExtra(EXTRA_CALL_ID));
                break;
            default:
                settled = true;
                finish();
        }
    }

    @Override
    protected void onDestroy() {
        if (ringer != null) {
            ringer.stop();
        }
        if (open) {
            open = false;
            IncomingCallNotifier.cancelIncoming(this, shownCallId);
            shownCallId = null;
            current = null;
            RealtimeClient.removeListener(this);
            RealtimeClient.releaseCall();
        }
        super.onDestroy();
    }

    /**
     * Mọi đường đóng màn đều qua đây, kể cả khi giao diện ZEGOCLOUD tự đóng lúc bấm cúp máy: nếu cuộc gọi
     * chưa có kết cục thì báo server (đang gọi đi → hủy, đang trong phòng → kết thúc).
     */
    @Override
    public void finish() {
        leaveCallIfNeeded();
        super.finish();
    }

    private void showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /**
     * Một số máy (Samsung Android 10) mở màn gọi từ thông báo toàn màn hình nhưng không tự bật màn hình dù
     * đã đặt turnScreenOn: đánh thức màn hình một lúc ngắn.
     */
    @SuppressWarnings("deprecation") // FULL_WAKE_LOCK / ACQUIRE_CAUSES_WAKEUP: cách duy nhất để bật màn hình.
    private void wakeScreen() {
        PowerManager power = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (power == null || power.isInteractive()) {
            return;
        }
        power.newWakeLock(PowerManager.FULL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP
                        | PowerManager.ON_AFTER_RELEASE, "cupid:incoming_call")
                .acquire(WAKE_SCREEN_MS);
    }

    /** Phiên đăng nhập kết thúc giữa chừng (bị khóa, hết hạn): đóng màn gọi, MainActivity lo phần còn lại. */
    private void watchSessionEnd() {
        Long last = Session.endedEvents().getValue();
        sessionEndMark = last == null ? 0 : last;
        Session.endedEvents().observe(this, value -> {
            if (value != null && value > sessionEndMark) {
                settled = true;
                closeWith(0);
            }
        });
    }

    // ---- Gọi đi ----

    private void startOutgoing(@NonNull Intent intent) {
        String calleeId = intent.getStringExtra(EXTRA_CALLEE_ID);
        String type = intent.getStringExtra(EXTRA_TYPE);
        video = !CallInfo.TYPE_AUDIO.equals(type);
        bindPeer(intent.getStringExtra(EXTRA_NAME), intent.getStringExtra(EXTRA_PHOTO));
        setStage(Stage.PREPARING);
        if (calleeId == null) {
            settled = true;
            finish();
            return;
        }
        withCallPermissions(() -> api.createCall(new CreateCallRequest(calleeId,
                video ? CallInfo.TYPE_VIDEO : CallInfo.TYPE_AUDIO)).enqueue(new Callback<CallResponse>() {
            @Override
            public void onResponse(@NonNull Call<CallResponse> c, @NonNull Response<CallResponse> response) {
                CallResponse body = response.body();
                CallInfo created = body == null ? null : body.getCall();
                if (abandoned) {
                    // Người dùng đã bấm Hủy trong lúc chờ: hủy luôn cuộc gọi vừa tạo.
                    if (response.isSuccessful() && created != null) {
                        api.cancelCall(created.getId()).enqueue(new Ignore<>());
                    }
                    return;
                }
                if (isGone() || AccountLock.ignoresResultOf(c.request().url().encodedPath())) {
                    return;
                }
                if (!response.isSuccessful()) {
                    closeWithError(ApiError.from(response));
                } else if (created == null) {
                    closeWith(R.string.call_finished);
                } else {
                    call = created;
                    zego = body.getZego();
                    showCall(created);
                }
            }

            @Override
            public void onFailure(@NonNull Call<CallResponse> c, @NonNull Throwable t) {
                if (!abandoned && !isGone()) {
                    closeWithError(ApiError.network());
                }
            }
        }));
    }

    // ---- Hiện theo trạng thái ----

    private void showCall(@NonNull CallInfo current) {
        call = current;
        shownCallId = current.getId();
        // Màn gọi đã hiện: tắt thông báo cuộc gọi đến (và chuông của nó), chuông của màn này thay thế.
        IncomingCallNotifier.cancelIncoming(this, current.getId());
        video = current.isVideo();
        bindPeer(current.getPeerName(), current.getPeerPhotoUrl());
        if (current.isAccepted()) {
            enterRoom();
        } else if (!current.isRinging()) {
            closeWith(R.string.call_finished);
        } else if (current.isIncomingFor(myId())) {
            setStage(Stage.INCOMING);
        } else {
            setStage(Stage.OUTGOING);
        }
    }

    private void setStage(@NonNull Stage next) {
        stage = next;
        boolean incoming = next == Stage.INCOMING;
        binding.acceptGroup.setVisibility(incoming ? View.VISIBLE : View.GONE);
        binding.declineLabel.setText(incoming ? R.string.call_decline : R.string.call_cancel);
        binding.decline.setContentDescription(binding.declineLabel.getText());
        switch (next) {
            case PREPARING:
                binding.status.setText(R.string.call_connecting);
                break;
            case OUTGOING:
                binding.status.setText(video ? R.string.call_outgoing_video : R.string.call_outgoing_voice);
                ringer.startRingback();
                break;
            case INCOMING:
                binding.status.setText(video ? R.string.call_incoming_video : R.string.call_incoming_voice);
                ringer.startRinging();
                break;
            default:
                break;
        }
    }

    private void bindPeer(@Nullable String name, @Nullable String photoUrl) {
        binding.name.setText(TextUtils.isEmpty(name) ? getString(R.string.call_unknown_user) : name);
        if (photoUrl != null) {
            peerPhotoUrl = photoUrl;
            Images.load(binding.avatar, photoUrl);
        }
    }

    // ---- Nút ----

    private void onDeclinePressed() {
        switch (stage) {
            case PREPARING:
                abandoned = true;
                settled = true;
                finish();
                break;
            case OUTGOING:
                settled = true;
                if (call != null) {
                    api.cancelCall(call.getId()).enqueue(new Ignore<>());
                }
                finish();
                break;
            case INCOMING:
                settled = true;
                if (call != null) {
                    api.rejectCall(call.getId()).enqueue(new Ignore<>());
                }
                finish();
                break;
            default:
                break;
        }
    }

    private void onAcceptPressed() {
        if (stage != Stage.INCOMING || call == null) {
            return;
        }
        ringer.stop();
        String callId = call.getId();
        withCallPermissions(() -> {
            binding.accept.setEnabled(false);
            binding.status.setText(R.string.call_connecting);
            api.acceptCall(callId).enqueue(screenCallback(body -> {
                if (body != null && body.getCall() != null) {
                    call = body.getCall();
                }
                zego = body == null ? null : body.getZego();
                enterRoom();
            }, error -> {
                binding.accept.setEnabled(true);
                if (CallMessages.isCallGone(error)) {
                    closeWith(R.string.call_finished);
                } else {
                    Toast.makeText(this, error.getMessage(), Toast.LENGTH_LONG).show();
                    setStage(Stage.INCOMING);
                }
            }));
        });
    }

    // ---- Quyền camera / micro ----

    @NonNull
    private String[] callPermissions() {
        return video ? new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}
                : new String[]{Manifest.permission.RECORD_AUDIO};
    }

    private boolean hasCallPermissions() {
        for (String permission : callPermissions()) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    private void withCallPermissions(@NonNull Runnable next) {
        if (hasCallPermissions()) {
            next.run();
            return;
        }
        onPermissionGranted = next;
        permissionRequest.launch(callPermissions());
    }

    private void onPermissionDenied() {
        Toast.makeText(this, video ? R.string.call_permission_video : R.string.call_permission_voice,
                Toast.LENGTH_LONG).show();
        if (stage == Stage.INCOMING) {
            ringer.startRinging(); // Vẫn ở màn cuộc gọi đến: người dùng có thể Từ chối.
        } else {
            onDeclinePressed();
        }
    }

    // ---- Phòng gọi ZEGOCLOUD ----

    private void enterRoom() {
        ZegoRoom room = zego;
        if (room == null || call == null || room.getAppId() == 0 || TextUtils.isEmpty(room.getRoomId())
                || TextUtils.isEmpty(room.getToken())) {
            closeWith(R.string.call_error_not_configured);
            return;
        }
        if (stage == Stage.ROOM) {
            return;
        }
        ringer.stop();
        stage = Stage.ROOM;
        binding.ringingPanel.setVisibility(View.GONE);
        binding.room.setVisibility(View.VISIBLE);

        ZegoUIKitPrebuiltCallConfig config = video ? ZegoUIKitPrebuiltCallConfig.oneOnOneVideoCall()
                : ZegoUIKitPrebuiltCallConfig.oneOnOneVoiceCall();
        // Gọi thoại, hoặc gọi video mà tắt camera: ô của từng người hiện ảnh hồ sơ thay vì chữ cái đầu tên.
        config.avatarViewProvider = (parent, user) -> avatarView(parent, user == null ? null : user.userID);
        String userName = TextUtils.isEmpty(room.getUserName()) ? room.getUserId() : room.getUserName();
        // Vào phòng bằng token backend ký (Token04); roomId = "call_<callId>".
        roomFragment = ZegoUIKitPrebuiltCallFragment.newInstanceWithToken(room.getAppId(), room.getToken(),
                room.getUserId(), userName, room.getRoomId(), config);
        getSupportFragmentManager().beginTransaction().replace(R.id.room, roomFragment).commitNow();
        RealtimeClient.joinCall(call.getId());
    }

    /** Ảnh tròn phủ lên avatar mặc định của ZEGO; trả null thì ZEGO giữ chữ cái mặc định. */
    @Nullable
    private View avatarView(@NonNull ViewGroup parent, @Nullable String userId) {
        String url = avatarUrlOf(userId);
        if (url == null) {
            return null;
        }
        ShapeableImageView image = new ShapeableImageView(parent.getContext());
        image.setShapeAppearanceModel(ShapeAppearanceModel.builder(parent.getContext(),
                R.style.ShapeAppearance_Cupid_Avatar, 0).build());
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Images.load(image, url);
        return image;
    }

    /** userID trong phòng ZEGO chính là id tài khoản Cupid. */
    @Nullable
    private String avatarUrlOf(@Nullable String userId) {
        if (userId == null) {
            return null;
        }
        if (userId.equals(myId())) {
            UserProfileResponse me = ProfileRepository.cached();
            return me == null ? null : me.getMainPhotoUrl();
        }
        if (peerPhotoUrl != null) {
            return peerPhotoUrl;
        }
        return call == null ? null : call.getPeerPhotoUrl();
    }

    // ---- Sự kiện từ server ----

    @Override
    public void onCallEvent(@NonNull String event, @NonNull CallInfo update) {
        if (call == null || !update.getId().equals(call.getId()) || stage == Stage.DONE) {
            return;
        }
        if (update.getPeer() != null) {
            call = update;
        }
        switch (event) {
            case RealtimeClient.CALL_ACCEPTED:
                if (stage == Stage.OUTGOING && zego != null) {
                    enterRoom();
                } else if (stage == Stage.OUTGOING) {
                    // Mở lại app lúc đang đổ chuông thì chưa có vé vào phòng: cuộc gọi đã ACCEPTED nên
                    // GET /calls/current trả kèm zego.
                    onConnected();
                }
                break;
            case RealtimeClient.CALL_REJECTED:
                settled = true;
                closeWith(R.string.call_rejected);
                break;
            case RealtimeClient.CALL_MISSED:
                settled = true;
                closeWith(stage == Stage.OUTGOING ? R.string.call_no_answer : R.string.call_finished);
                break;
            case RealtimeClient.CALL_CANCELLED:
                settled = true;
                closeWith(R.string.call_finished);
                break;
            case RealtimeClient.CALL_ENDED:
                settled = true;
                closeWith(CallMessages.forEndedReason(update.getEndedReason()));
                break;
            default:
                break;
        }
    }

    /** Socket vừa nối lại: có thể đã lỡ sự kiện lúc mất mạng, hỏi lại cuộc gọi hiện tại. */
    @Override
    public void onConnected() {
        if (call == null || stage == Stage.PREPARING || stage == Stage.DONE) {
            return;
        }
        String callId = call.getId();
        api.getCurrentCall().enqueue(screenCallback(body -> {
            CallInfo current = body == null ? null : body.getCall();
            if (current == null || !callId.equals(current.getId())
                    || !(current.isRinging() || current.isAccepted())) {
                settled = true;
                closeWith(R.string.call_finished);
            } else if (current.isAccepted() && stage == Stage.OUTGOING) {
                if (body.getZego() != null) {
                    zego = body.getZego();
                }
                enterRoom();
            } else if (current.isAccepted() && stage == Stage.INCOMING) {
                settled = true; // Đã nghe ở máy khác.
                closeWith(R.string.call_finished);
            }
        }, error -> {
            // Mất mạng tiếp: chờ lần nối sau.
        }));
    }

    private void fetchFromPush(@Nullable String callId) {
        shownCallId = callId;
        setStage(Stage.PREPARING);
        binding.acceptGroup.setVisibility(View.GONE);
        if (TokenManager.getInstance(this).getAuthToken() == null) {
            settled = true;
            finish();
            return;
        }
        api.getCurrentCall().enqueue(screenCallback(body -> {
            CallInfo current = body == null ? null : body.getCall();
            if (current == null || (callId != null && !callId.equals(current.getId()))) {
                closeWith(R.string.call_finished);
                return;
            }
            if (body.getZego() != null) {
                zego = body.getZego();
            }
            showCall(current);
        }, error -> closeWith(CallMessages.isCallGone(error) ? R.string.call_finished : 0, error)));
    }

    // ---- Đóng màn ----

    private void closeWithError(@NonNull ApiError error) {
        settled = true;
        closeWith(0, error);
    }

    private void closeWith(@StringRes int message, @NonNull ApiError error) {
        Integer known = CallMessages.forError(error.getCode());
        if (message != 0) {
            toast(getString(message));
        } else {
            toast(known != null ? getString(known) : error.getMessage());
        }
        close();
    }

    /** Hiện câu báo (0 = không báo) rồi đóng màn, thoát phòng ZEGOCLOUD nếu đang ở trong. */
    private void closeWith(@StringRes int message) {
        if (message != 0) {
            toast(getString(message));
        }
        close();
    }

    private void close() {
        if (stage == Stage.DONE) {
            return;
        }
        Stage before = stage;
        stage = Stage.DONE;
        ringer.stop();
        if (before == Stage.ROOM && roomFragment != null && roomFragment.isAdded()) {
            stage = Stage.ROOM; // Để leaveCallIfNeeded biết đang trong phòng nếu chưa có kết cục.
            roomFragment.endCall(); // Rời phòng ZEGOCLOUD rồi gọi finish().
            stage = Stage.DONE;
        } else if (!isFinishing()) {
            finish();
        }
    }

    private void leaveCallIfNeeded() {
        if (settled || call == null || api == null) {
            return;
        }
        settled = true;
        if (stage == Stage.ROOM) {
            api.endCall(call.getId()).enqueue(new Ignore<>());
        } else if (stage == Stage.OUTGOING) {
            api.cancelCall(call.getId()).enqueue(new Ignore<>());
        }
    }

    private void toast(@NonNull String message) {
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    // ---- Tiện ích ----

    @Nullable
    private String myId() {
        if (zego != null && zego.getUserId() != null) {
            return zego.getUserId();
        }
        UserProfileResponse me = ProfileRepository.cached();
        return me == null ? null : me.getId();
    }

    private boolean isGone() {
        return isFinishing() || isDestroyed();
    }

    /** Callback chỉ chạy khi màn còn mở; tài khoản bị khóa thì Session lo, màn này không báo lỗi chồng. */
    @NonNull
    private <T> Callback<T> screenCallback(@NonNull Consumer<T> onSuccess, @NonNull Consumer<ApiError> onError) {
        return new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
                if (isGone() || AccountLock.ignoresResultOf(c.request().url().encodedPath())) {
                    return;
                }
                if (response.isSuccessful()) {
                    onSuccess.accept(response.body());
                } else {
                    onError.accept(ApiError.from(response));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
                if (!c.isCanceled() && !isGone()) {
                    onError.accept(ApiError.network());
                }
            }
        };
    }

    /** Hủy / từ chối / kết thúc: gửi đi rồi thôi, server đã báo người kia qua socket. */
    private static final class Ignore<T> implements Callback<T> {
        @Override
        public void onResponse(@NonNull Call<T> c, @NonNull Response<T> response) {
        }

        @Override
        public void onFailure(@NonNull Call<T> c, @NonNull Throwable t) {
        }
    }
}
