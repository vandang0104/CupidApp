package com.example.cupid.call;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.example.cupid.data.api.ApiClient;
import com.example.cupid.data.model.CallResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Nút "Từ chối" trên thông báo cuộc gọi đến: tắt chuông và báo server, không cần mở app. */
public class DeclineCallReceiver extends BroadcastReceiver {

    private static final String EXTRA_CALL_ID = "call_id";

    @NonNull
    static PendingIntent pendingIntent(@NonNull Context context, @NonNull String callId) {
        Intent intent = new Intent(context, DeclineCallReceiver.class).putExtra(EXTRA_CALL_ID, callId);
        return PendingIntent.getBroadcast(context, callId.hashCode(), intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String callId = intent.getStringExtra(EXTRA_CALL_ID);
        if (callId == null) {
            return;
        }
        IncomingCallNotifier.cancelIncoming(context, callId);
        PendingResult pending = goAsync(); // Giữ tiến trình sống tới khi gửi xong.
        ApiClient.getApiService(context.getApplicationContext()).rejectCall(callId)
                .enqueue(new Callback<CallResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<CallResponse> c, @NonNull Response<CallResponse> r) {
                        pending.finish();
                    }

                    @Override
                    public void onFailure(@NonNull Call<CallResponse> c, @NonNull Throwable t) {
                        pending.finish(); // Không gửi được thì cuộc gọi tự thành nhỡ sau 30 giây.
                    }
                });
    }
}
