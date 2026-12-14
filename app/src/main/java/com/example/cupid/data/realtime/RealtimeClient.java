package com.example.cupid.data.realtime;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.api.AccountLock;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.CallInfo;
import com.example.cupid.data.model.CallResponse;
import com.example.cupid.data.model.Message;
import com.example.cupid.data.model.UserProfileResponse;
import com.google.gson.Gson;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.engineio.client.transports.WebSocket;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Một socket Socket.IO cho cả app: nhận tin mới, đã xem, đang gõ, online, sự kiện cuộc gọi. Gửi tin vẫn đi
 * qua REST. Callback của thư viện chạy ở luồng nền nên mọi sự kiện được chuyển về main thread trước khi báo.
 *
 * <p>Socket mở khi app đang hiện ({@link #connect}/{@link #pause}) hoặc khi đang có cuộc gọi
 * ({@link #holdForCall}/{@link #releaseCall}): server kết thúc cuộc gọi nếu người trong cuộc gọi mất socket
 * quá 15 giây, nên trong lúc gọi không được đóng socket dù màn gọi che màn chính hay app xuống nền.
 *
 * <p>Vào phòng gọi thì {@link #joinCall} báo server "socket này đang ở trong cuộc gọi" (sự kiện {@code call:join}),
 * và tự báo lại mỗi lần socket nối lại. Server theo dõi đúng socket đó: máy đang gọi rớt mạng thì cuộc gọi vẫn
 * kết thúc sau 15 giây, kể cả khi người đó còn máy khác đang mở app.
 */
public final class RealtimeClient {

    /** Màn hình nào cần sự kiện thì đăng ký; mọi hàm chạy trên main thread. */
    public interface Listener {
        default void onMessage(@NonNull Message message) {
        }

        default void onRead(@NonNull RealtimeEvents.Read event) {
        }

        default void onTyping(@NonNull RealtimeEvents.Typing event) {
        }

        default void onPresence(@NonNull RealtimeEvents.Presence event) {
        }

        /** Vừa nối lại sau khi mất kết nối: socket không gửi bù tin, màn hình nên gọi lại REST. */
        default void onReconnected() {
        }

        /** Mỗi lần socket nối được (lần đầu và các lần nối lại): dùng để hỏi lại cuộc gọi hiện tại. */
        default void onConnected() {
        }

        /** Sự kiện cuộc gọi, {@code event} là một trong {@link #CALL_EVENTS}. */
        default void onCallEvent(@NonNull String event, @NonNull CallInfo call) {
        }
    }

    public static final String CALL_INCOMING = "call:incoming";
    public static final String CALL_ACCEPTED = "call:accepted";
    public static final String CALL_REJECTED = "call:rejected";
    public static final String CALL_CANCELLED = "call:cancelled";
    public static final String CALL_ENDED = "call:ended";
    public static final String CALL_MISSED = "call:missed";
    public static final List<String> CALL_EVENTS = Collections.unmodifiableList(Arrays.asList(
            CALL_INCOMING, CALL_ACCEPTED, CALL_REJECTED, CALL_CANCELLED, CALL_ENDED, CALL_MISSED));

    private static final Set<Listener> listeners = new CopyOnWriteArraySet<>();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Gson gson = new Gson();
    /** Lý do thư viện báo khi chính server ngắt (ví dụ admin vừa khóa tài khoản). */
    private static final String SERVER_DISCONNECT = "io server disconnect";

    @Nullable
    private static Socket socket;
    @Nullable
    private static Context appContext;
    private static boolean connectedBefore;
    private static boolean refreshedForThisSocket;
    /** Có màn hình của app đang hiện (connect gần nhất chưa bị pause). */
    private static boolean uiVisible;
    /** Đang có cuộc gọi: giữ socket kể cả khi app không hiện. */
    private static boolean callHold;
    /** Cuộc gọi mà máy này đang ở trong phòng: báo lại server mỗi lần socket nối lại. */
    @Nullable
    private static String joinedCallId;

    private RealtimeClient() {
    }

    public static void addListener(@NonNull Listener listener) {
        listeners.add(listener);
    }

    public static void removeListener(@NonNull Listener listener) {
        listeners.remove(listener);
    }

    /** Màn hình của app đang hiện: mở socket nếu chưa mở. */
    public static synchronized void connect(@NonNull Context context) {
        uiVisible = true;
        open(context);
    }

    /** Bắt đầu cuộc gọi: giữ socket mở đến khi {@link #releaseCall()}, kể cả khi app xuống nền. */
    public static synchronized void holdForCall(@NonNull Context context) {
        callHold = true;
        open(context);
    }

    /** Đã vào phòng gọi: báo server socket của máy này đang ở trong cuộc gọi (và báo lại sau mỗi lần nối lại). */
    public static synchronized void joinCall(@NonNull String callId) {
        joinedCallId = callId;
        Socket current = socket;
        if (current != null && current.connected()) {
            emitJoin(current, callId);
        }
    }

    private static void emitJoin(@NonNull Socket target, @NonNull String callId) {
        try {
            target.emit("call:join", new JSONObject().put("callId", callId));
        } catch (JSONException ignored) {
            // Không xảy ra với chuỗi id thông thường.
        }
    }

    /** Cuộc gọi đã xong: nếu app không còn hiện thì đóng socket như {@link #pause()}. */
    public static synchronized void releaseCall() {
        callHold = false;
        joinedCallId = null;
        if (!uiVisible) {
            close();
        }
    }

    private static synchronized void open(@NonNull Context context) {
        appContext = context.getApplicationContext();
        if (socket != null) {
            return;
        }
        String token = TokenManager.getInstance(appContext).getAuthToken();
        if (token == null) {
            return;
        }
        IO.Options options = IO.Options.builder()
                .setAuth(Collections.singletonMap("token", token))
                .setTransports(new String[]{WebSocket.NAME})
                .setReconnection(true)
                .build();
        Socket created = IO.socket(URI.create(ApiClient.BASE_URL), options);
        created.on(Socket.EVENT_CONNECT, args -> {
            refreshedForThisSocket = false;
            String callId = joinedCallId;
            if (callId != null) {
                emitJoin(created, callId); // Socket mới (nối lại): báo lại để server dừng đếm giờ mất kết nối.
            }
            if (connectedBefore) {
                post(Listener::onReconnected);
            }
            connectedBefore = true;
            post(Listener::onConnected);
        });
        created.on(Socket.EVENT_CONNECT_ERROR, args -> onConnectError(args.length > 0 ? args[0] : null));
        created.on(Socket.EVENT_DISCONNECT, args -> {
            if (args.length > 0 && SERVER_DISCONNECT.equals(args[0])) {
                onServerDisconnect();
            }
        });
        created.on("message:new", args -> {
            Message message = parse(args, Message.class);
            if (message != null) {
                post(listener -> listener.onMessage(message));
            }
        });
        created.on("message:read", args -> {
            RealtimeEvents.Read event = parse(args, RealtimeEvents.Read.class);
            if (event != null) {
                post(listener -> listener.onRead(event));
            }
        });
        created.on("typing", args -> {
            RealtimeEvents.Typing event = parse(args, RealtimeEvents.Typing.class);
            if (event != null) {
                post(listener -> listener.onTyping(event));
            }
        });
        created.on("presence", args -> {
            RealtimeEvents.Presence event = parse(args, RealtimeEvents.Presence.class);
            if (event != null) {
                post(listener -> listener.onPresence(event));
            }
        });
        for (String event : CALL_EVENTS) {
            created.on(event, args -> {
                CallResponse payload = parse(args, CallResponse.class);
                CallInfo call = payload == null ? null : payload.getCall();
                if (call != null && call.getId() != null) {
                    post(listener -> listener.onCallEvent(event, call));
                }
            });
        }
        socket = created;
        created.connect();
    }

    /** Đăng xuất / hết phiên: đóng hẳn, lần nối sau coi như mới. */
    public static synchronized void disconnect() {
        close();
        connectedBefore = false;
        callHold = false;
        joinedCallId = null;
    }

    /**
     * App vào nền: đóng socket để server coi là offline và gửi push tin nhắn mới. Mở lại app thì
     * {@link #connect} nối lại và báo {@link Listener#onReconnected()} để các màn tải bù tin bị lỡ. Đang có
     * cuộc gọi thì giữ socket ({@link #holdForCall}).
     */
    public static synchronized void pause() {
        uiVisible = false;
        if (!callHold) {
            close();
        }
    }

    private static void close() {
        if (socket != null) {
            socket.off();
            socket.disconnect();
            socket = null;
        }
    }

    /** Báo đang gõ / ngừng gõ. Server tự bỏ qua nếu hai người không còn quyền chat. */
    public static void typing(@NonNull String conversationId, boolean start) {
        Socket current = socket;
        if (current == null || !current.connected()) {
            return;
        }
        try {
            current.emit(start ? "typing:start" : "typing:stop",
                    new JSONObject().put("conversationId", conversationId));
        } catch (JSONException ignored) {
            // Không xảy ra với chuỗi id thông thường.
        }
    }

    private static void onConnectError(@Nullable Object error) {
        String message = null;
        if (error instanceof JSONObject) {
            message = ((JSONObject) error).optString("message", null);
        } else if (error instanceof Exception) {
            message = ((Exception) error).getMessage();
        }
        switch (ConnectErrorPolicy.of(message, refreshedForThisSocket)) {
            case REFRESH_THEN_RECONNECT:
                refreshThenReconnect();
                break;
            case STOP:
                disconnect();
                break;
            case LOCKED:
                disconnect();
                Context context = appContext;
                if (context != null) {
                    AccountLock.report(TokenManager.getInstance(context), lockReason(error),
                            ApiClient.lockHandler(context));
                }
                break;
            case RETRY:
                break;
        }
    }

    /** connect_error của server: {@code {message, data: {code, message, details: {reason}}}}. */
    @Nullable
    private static String lockReason(@Nullable Object error) {
        if (!(error instanceof JSONObject)) {
            return null;
        }
        JSONObject data = ((JSONObject) error).optJSONObject("data");
        JSONObject details = data == null ? null : data.optJSONObject("details");
        String reason = details == null ? null : details.optString("reason", "").trim();
        return reason == null || reason.isEmpty() ? null : reason;
    }

    /**
     * Server tự ngắt socket thì thư viện không nối lại. Gọi thử một API: nếu tài khoản vừa bị khóa,
     * {@link com.example.cupid.data.api.AccountLockedInterceptor} nhận 403 và kết thúc phiên.
     */
    private static void onServerDisconnect() {
        Context context = appContext;
        if (context == null || TokenManager.getInstance(context).getAuthToken() == null) {
            return;
        }
        ApiClient.getApiService(context).getMyProfile().enqueue(new Callback<UserProfileResponse>() {
            @Override
            public void onResponse(@NonNull Call<UserProfileResponse> call,
                                   @NonNull Response<UserProfileResponse> response) {
            }

            @Override
            public void onFailure(@NonNull Call<UserProfileResponse> call, @NonNull Throwable t) {
            }
        });
    }

    /**
     * Gọi một API nhẹ: nếu access token hết hạn, TokenAuthenticator làm mới và lưu cặp mới. Xong thì
     * mở socket mới bằng token mới.
     */
    private static void refreshThenReconnect() {
        Context context = appContext;
        if (context == null) {
            return;
        }
        synchronized (RealtimeClient.class) {
            refreshedForThisSocket = true;
        }
        ApiClient.getApiService(context).getMyProfile().enqueue(new Callback<UserProfileResponse>() {
            @Override
            public void onResponse(@NonNull Call<UserProfileResponse> call,
                                   @NonNull Response<UserProfileResponse> response) {
                if (response.isSuccessful()) {
                    reconnect(context);
                } else {
                    disconnect();
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserProfileResponse> call, @NonNull Throwable t) {
                // Mất mạng: để lần mở màn hình sau thử lại.
            }
        });
    }

    private static synchronized void reconnect(Context context) {
        close();
        open(context);
    }

    @Nullable
    private static <T> T parse(Object[] args, Class<T> type) {
        if (args.length == 0 || args[0] == null) {
            return null;
        }
        try {
            return gson.fromJson(args[0].toString(), type);
        } catch (RuntimeException badPayload) {
            return null;
        }
    }

    private interface Dispatch {
        void to(Listener listener);
    }

    private static void post(Dispatch dispatch) {
        main.post(() -> {
            for (Listener listener : listeners) {
                dispatch.to(listener);
            }
        });
    }
}
