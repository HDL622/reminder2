package com.example.reminder2;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

public class AlarmReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "reminder_alarm_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        String content = intent.getStringExtra("REMINDER_CONTENT");
        long id = intent.getLongExtra("REMINDER_ID", 0);
        String uuid = intent.getStringExtra("REMINDER_UUID");
        String ringtoneUri = intent.getStringExtra("RINGTONE_URI");
        boolean vibrateEnabled = intent.getBooleanExtra("VIBRATE_ENABLED", true);

        SharedPreferences prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);

        boolean paused = prefs.getBoolean("all_paused", false);
        if (paused) return;

        prefs.edit().putLong("last_alarm_time", System.currentTimeMillis())
                .putString("last_alarm_uuid", uuid != null ? uuid : "")
                .apply();

        // Android 12+ 使用前台服务来确保能启动全屏 Activity
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmForegroundService.start(context, content, id, uuid, ringtoneUri, vibrateEnabled);
        } else {
            launchFullScreenDirectly(context, content, id, uuid, ringtoneUri, vibrateEnabled);
        }
    }

    private void launchFullScreenDirectly(Context context, String content, long id,
                                           String uuid, String ringtoneUri, boolean vibrateEnabled) {
        createNotificationChannel(context);

        Intent fullScreenIntent = new Intent(context, FullScreenReminderActivity.class);
        fullScreenIntent.putExtra("REMINDER_CONTENT", content);
        fullScreenIntent.putExtra("REMINDER_ID", id);
        fullScreenIntent.putExtra("REMINDER_UUID", uuid);
        fullScreenIntent.putExtra("RINGTONE_URI", ringtoneUri);
        fullScreenIntent.putExtra("VIBRATE_ENABLED", vibrateEnabled);
        fullScreenIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        int requestCode = AlarmHelper.safeRequestCode(uuid);
        PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(context,
                requestCode, fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
        }

        Notification notification = builder
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("到点了！")
                .setContentText(content != null ? content : "你有一个提醒")
                .setPriority(Notification.PRIORITY_MAX)
                .setCategory(Notification.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .build();

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        int notifId = AlarmHelper.safeRequestCode(uuid);
        nm.notify(notifId, notification);

        try {
            context.startActivity(fullScreenIntent);
        } catch (Exception e) {
            // 后台启动 Activity 失败
        }
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "提醒闹钟",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("到点了 - 强制提醒通知");
            channel.enableVibration(true);
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.createNotificationChannel(channel);
        }
    }
}
