package com.example.cupid.data.realtime;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.cupid.data.api.AccountLock;
import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.Message;
import com.example.cupid.data.model.UserProfileResponse;
import com.google.gson.Gson;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.engineio.client.transports.WebSocket;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Một socket Socket.IO cho cả app: nhận tin mới, đã xem, đang gõ, online. Gửi tin vẫn đi qua REST.
 * Callback của thư viện chạy ở luồng nền nên mọi sự kiện được chuyển về main thread trước khi báo.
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
    }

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

    private RealtimeClient() {
    }

    public static void addListener(@NonNull Listener listener) {
        listeners.add(listener);
    }

    public static void removeListener(@NonNull Listener listener) {
        listeners.remove(listener);
    }

    public static synchronized void connect(@NonNull Context context) {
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
            if (connectedBefore) {
                post(Listener::onReconnected);
            }
            connectedBefore = true;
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
        socket = created;
        created.connect();
    }

    /** Đăng xuất / hết phiên: đóng hẳn, lần nối sau coi như mới. */
    public static synchronized void disconnect() {
        close();
        connectedBefore = false;
    }

    /**
     * App vào nền: đóng socket để server coi là offline và gửi push tin nhắn mới. Mở lại app thì
     * {@link #connect} nối lại và báo {@link Listener#onReconnected()} để các màn tải bù tin bị lỡ.
     */
    public static synchronized void pause() {
        close();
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
        connect(context);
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
