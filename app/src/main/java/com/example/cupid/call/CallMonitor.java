package com.example.cupid.call;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.local.TokenManager;
import com.example.cupid.data.model.CallInfo;
import com.example.cupid.data.model.CallResponse;
import com.example.cupid.data.realtime.RealtimeClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Nghe socket cho cả app khi chưa có màn gọi nào mở:
 * <ul>
 *   <li>{@code call:incoming} → mở màn Cuộc gọi đến.</li>
 *   <li>Socket vừa nối (mở lại app, có mạng lại) → GET /calls/current: còn đổ chuông thì hiện lại màn
 *   gọi, đã nghe thì vào lại phòng.</li>
 * </ul>
 * Màn gọi đang mở thì nó tự lo các sự kiện của cuộc gọi đó.
 */
public final class CallMonitor implements RealtimeClient.Listener {

    private static boolean installed;

    private final Context context;

    private CallMonitor(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    /** Gọi một lần lúc app khởi động. */
    public static synchronized void install(@NonNull Context context) {
        if (!installed) {
            installed = true;
            RealtimeClient.addListener(new CallMonitor(context));
        }
    }

    @Override
    public void onCallEvent(@NonNull String event, @NonNull CallInfo call) {
        if (RealtimeClient.CALL_INCOMING.equals(event) && call.isRinging() && !CallActivity.isOpen()) {
            CallActivity.show(context, call, null);
        }
    }

    @Override
    public void onConnected() {
        if (CallActivity.isOpen() || TokenManager.getInstance(context).getAuthToken() == null) {
            return;
        }
        ApiClient.getApiService(context).getCurrentCall().enqueue(new Callback<CallResponse>() {
            @Override
            public void onResponse(@NonNull Call<CallResponse> c, @NonNull Response<CallResponse> response) {
                CallResponse body = response.body();
                CallInfo current = body == null ? null : body.getCall();
                if (!response.isSuccessful() || current == null || CallActivity.isOpen()
                        || TokenManager.getInstance(context).getAuthToken() == null) {
                    return;
                }
                if (current.isRinging() || (current.isAccepted() && body.getZego() != null)) {
                    CallActivity.show(context, current, body.getZego());
                }
            }

            @Override
            public void onFailure(@NonNull Call<CallResponse> c, @NonNull Throwable t) {
                // Mất mạng: lần nối sau hỏi lại.
            }
        });
    }
}
