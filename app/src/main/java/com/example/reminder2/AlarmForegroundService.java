package com.example.reminder2;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class AlarmForegroundService extends Service {

    public static final String CHANNEL_ID = "alarm_service_channel";
    private static final int NOTIFICATION_ID = 9999;

    public static void start(Context context, String content, long id, String uuid,
                              String ringtoneUri, boolean vibrateEnabled) {
        Intent intent = new Intent(context, AlarmForegroundService.class);
        intent.putExtra("REMINDER_CONTENT", content);
        intent.putExtra("REMINDER_ID", id);
        intent.putExtra("REMINDER_UUID", uuid);
        intent.putExtra("RINGTONE_URI", ringtoneUri);
        intent.putExtra("VIBRATE_ENABLED", vibrateEnabled);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        String content = intent.getStringExtra("REMINDER_CONTENT");
        long id = intent.getLongExtra("REMINDER_ID", 0);
        String uuid = intent.getStringExtra("REMINDER_UUID");
        String ringtoneUri = intent.getStringExtra("RINGTONE_URI");
        boolean vibrateEnabled = intent.getBooleanExtra("VIBRATE_ENABLED", true);

        // 先启动前台通知
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("到点了！")
                .setContentText(content != null ? content : "你有一个提醒")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .build();

        startForeground(NOTIFICATION_ID, notification);

        // 启动全屏提醒 Activity
        Intent fullScreenIntent = new Intent(this, FullScreenReminderActivity.class);
        fullScreenIntent.putExtra("REMINDER_CONTENT", content);
        fullScreenIntent.putExtra("REMINDER_ID", id);
        fullScreenIntent.putExtra("REMINDER_UUID", uuid);
        fullScreenIntent.putExtra("RINGTONE_URI", ringtoneUri);
        fullScreenIntent.putExtra("VIBRATE_ENABLED", vibrateEnabled);
        fullScreenIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(fullScreenIntent);

        // 延迟停止服务，让 Activity 有时间启动
        new android.os.Handler(getMainLooper()).postDelayed(this::stopSelf, 2000);

        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "提醒服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("到点了 - 提醒后台服务");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(channel);
        }
    }
}
