package com.example.cupid.call;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.cupid.R;
import com.example.cupid.data.model.CallInfo;
import com.example.cupid.push.CallPush;
import com.example.cupid.push.CupidMessagingService;

import java.util.Map;

/**
 * Thông báo cuộc gọi đến khi app không mở (push INCOMING_CALL), giống Messenger/Zalo: máy khóa hoặc tắt
 * màn hình thì bật thẳng màn Cuộc gọi đến (full-screen intent), đang dùng máy thì hiện heads-up có nút
 * Từ chối. Chuông kêu lặp tới khi thông báo bị hủy: hết giờ đổ chuông, mở màn gọi, hoặc có push nhỡ/hủy.
 */
public final class IncomingCallNotifier {

    /** Mọi thông báo cuộc gọi dùng chung id, phân biệt bằng tag theo callId để hủy đúng cái. */
    private static final int NOTIFICATION_ID = 7301;
    private static final String TAG_INCOMING = "incoming_call:";

    private IncomingCallNotifier() {
    }

    public static void showIncoming(@NonNull Context context, @NonNull Map<String, String> data,
                                    @Nullable String title, @Nullable String body, long nowMs) {
        String callId = data.get("callId");
        if (callId == null || CallActivity.isShowing(callId) || !canNotify(context)) {
            return;
        }
        long timeout = CallPush.ringTimeoutMs(data.get("expiresAt"), nowMs);
        if (timeout <= 0) {
            return; // Push đến muộn, cuộc gọi đã hết đổ chuông.
        }
        boolean video = !CallInfo.TYPE_AUDIO.equals(data.get("callType"));
        if (title == null) {
            String name = data.get("callerName");
            title = name != null ? name : context.getString(R.string.call_unknown_user);
        }
        if (body == null) {
            body = context.getString(video ? R.string.call_incoming_video : R.string.call_incoming_voice);
        }

        PendingIntent open = PendingIntent.getActivity(context, callId.hashCode(),
                CallActivity.pushIntent(context, callId),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        CupidMessagingService.createChannel(context);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context,
                CupidMessagingService.CALL_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.cupid_rose))
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(true)
                .setContentIntent(open)
                .setTimeoutAfter(timeout);
        if (canUseFullScreenIntent(context)) {
            builder.setFullScreenIntent(open, true);
        }
        Notification notification = builder.build();
        notification.flags |= Notification.FLAG_INSISTENT; // Chuông lặp như cuộc gọi thật.
        NotificationManagerCompat.from(context).notify(TAG_INCOMING + callId, NOTIFICATION_ID, notification);
    }

    /** Tắt thông báo (và chuông) cuộc gọi đến của callId; không có thì thôi. */
    public static void cancelIncoming(@NonNull Context context, @Nullable String callId) {
        if (callId != null) {
            NotificationManagerCompat.from(context).cancel(TAG_INCOMING + callId, NOTIFICATION_ID);
        }
    }

    private static boolean canNotify(@NonNull Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /** Android 14+ có thể tắt quyền này: khi đó chỉ hiện heads-up, người dùng chạm để mở màn gọi. */
    private static boolean canUseFullScreenIntent(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return true;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        return manager != null && manager.canUseFullScreenIntent();
    }
}
