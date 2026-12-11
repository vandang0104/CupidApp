package com.example.cupid.push;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.cupid.MainActivity;
import com.example.cupid.R;
import com.example.cupid.call.IncomingCallNotifier;
import com.example.cupid.ui.chat.ChatFragment;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/**
 * Nhận push FCM. Push thường: app ở nền thì hệ thống tự hiện, app đang mở thì tự tạo notification ở đây.
 * Push cuộc gọi là data-only nên luôn vào đây, kể cả khi app đã bị tắt.
 */
public class CupidMessagingService extends FirebaseMessagingService {

    /** Server đặt android.notification.channelId = "cupid_default". */
    public static final String CHANNEL_ID = "cupid_default";
    /** Push INCOMING_CALL dùng kênh riêng: ưu tiên cao, tiếng chuông điện thoại. */
    public static final String CALL_CHANNEL_ID = "cupid_call";

    /** Tạo kênh lúc khởi động, nếu không Android 8+ không hiện push. */
    public static void createChannel(@NonNull Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.push_channel_name), NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.push_channel_description));
        manager.createNotificationChannel(channel);

        NotificationChannel calls = new NotificationChannel(CALL_CHANNEL_ID,
                context.getString(R.string.call_channel_name), NotificationManager.IMPORTANCE_HIGH);
        calls.setDescription(context.getString(R.string.call_channel_description));
        calls.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
                new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
        calls.enableVibration(true);
        calls.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(calls);
    }

    @Override
    public void onNewToken(@NonNull String token) {
        PushTokens.onNewToken(this, token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        Map<String, String> data = message.getData();
        // Push cuộc gọi là data-only: chữ nằm trong data. Các push khác có phần notification.
        RemoteMessage.Notification notification = message.getNotification();
        String title = CallPush.text(notification != null ? notification.getTitle() : null, data, "title");
        String body = CallPush.text(notification != null ? notification.getBody() : null, data, "body");
        if (PushRoute.TYPE_INCOMING_CALL.equals(data.get("type"))) {
            IncomingCallNotifier.showIncoming(this, data, title, body, System.currentTimeMillis());
            return;
        }
        if (CallPush.isCallOver(data.get("type"))) {
            IncomingCallNotifier.showCallOver(this, data, title, body);
            return;
        }
        if (!PushRoute.shouldShowWhileOpen(data, ChatFragment.openConversationId())) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (title == null) {
            title = getString(R.string.app_name);
        }

        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        for (Map.Entry<String, String> entry : data.entrySet()) {
            open.putExtra(entry.getKey(), entry.getValue());
        }
        int id = message.getMessageId() != null ? message.getMessageId().hashCode()
                : (int) System.currentTimeMillis();
        PendingIntent pending = PendingIntent.getActivity(this, id, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        createChannel(this);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(this, R.color.cupid_rose))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending);
        NotificationManagerCompat.from(this).notify(id, builder.build());
    }
}
