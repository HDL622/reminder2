package com.example.reminder2;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.activity.OnBackPressedCallback;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

public class FullScreenReminderActivity extends AppCompatActivity {

    private MediaPlayer mediaPlayer;
    private Vibrator vibrator;
    private int currentBgColor = 0xFF000000;
    private String ringtoneUri;
    private boolean vibrateEnabled;
    private String reminderUuid;
    private String reminderContent;
    private long reminderId;
    private boolean handled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 锁屏显示 + 亮屏
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            );
        }

        // 全屏沉浸 + 保持常亮
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

        // 禁止返回键退出（现代方式）
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // 不做任何事 = 禁止返回
            }
        });

        setContentView(R.layout.activity_fullscreen);

        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        currentBgColor = prefs.getInt("fullscreen_bg_color", 0xFF000000);
        findViewById(R.id.fullscreenRoot).setBackgroundColor(currentBgColor);

        reminderContent = getIntent().getStringExtra("REMINDER_CONTENT");
        if (reminderContent == null) reminderContent = "到点了！";
        reminderId = getIntent().getLongExtra("REMINDER_ID", 0);
        reminderUuid = getIntent().getStringExtra("REMINDER_UUID");

        ringtoneUri = getIntent().getStringExtra("RINGTONE_URI");
        vibrateEnabled = getIntent().getBooleanExtra("VIBRATE_ENABLED", true);
        if (ringtoneUri == null || ringtoneUri.isEmpty()) {
            ringtoneUri = prefs.getString("default_ringtone",
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM).toString());
        }

        TextView textView = findViewById(R.id.textFullscreenContent);
        textView.setText(reminderContent);
        textView.setTextSize(60);
        textView.setTextColor(currentBgColor == 0xFFFFFFFF ? 0xFF000000 : 0xFFFFFFFF);

        Button btnClose = findViewById(R.id.buttonClose);
        btnClose.setOnClickListener(v -> markHandled(true));

        Button btnNotDone = findViewById(R.id.buttonNotDone);
        btnNotDone.setOnClickListener(v -> markHandled(false));

        startAlarmAndVibration();
    }

    private void markHandled(boolean completed) {
        handled = true;
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        prefs.edit().putLong("last_close_time", System.currentTimeMillis()).apply();

        if (completed && reminderUuid != null) {
            updateRepeatReminder();
        }

        if (!completed && reminderUuid != null) {
            setRetryAlarm();
        }

        stopAlarmAndVibration();
        finish();
    }

    private void updateRepeatReminder() {
        String json = getSharedPreferences("reminder_prefs", MODE_PRIVATE).getString("reminders", "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                if (reminderUuid.equals(obj.optString("uuid", ""))) {
                    String repeatType = obj.optString("repeatType", "none");
                    if (!repeatType.equals("none")) {
                        long currentTime = obj.getLong("triggerTimeMillis");
                        long nextTime = calculateNextTime(currentTime, repeatType);
                        obj.put("triggerTimeMillis", nextTime);
                        getSharedPreferences("reminder_prefs", MODE_PRIVATE)
                                .edit().putString("reminders", arr.toString()).apply();
                        setNextAlarm(nextTime);
                    }
                    break;
                }
            }
        } catch (Exception e) {
            Log.e("FullScreenReminder", "updateRepeatReminder failed", e);
        }
    }

    private long calculateNextTime(long currentTime, String repeatType) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(currentTime);
        if (repeatType.startsWith("interval")) {
            int days = Integer.parseInt(repeatType.replace("interval:", ""));
            cal.add(Calendar.DAY_OF_MONTH, Math.max(1, days));
        } else {
            switch (repeatType) {
                case "daily": cal.add(Calendar.DAY_OF_MONTH, 1); break;
                case "workday":
                    do { cal.add(Calendar.DAY_OF_MONTH, 1); }
                    while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                            cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY);
                    break;
                case "rest":
                    do { cal.add(Calendar.DAY_OF_MONTH, 1); }
                    while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY &&
                            cal.get(Calendar.DAY_OF_WEEK) != Calendar.SUNDAY);
                    break;
                case "weekly": cal.add(Calendar.WEEK_OF_MONTH, 1); break;
                case "monthly": cal.add(Calendar.MONTH, 1); break;
            }
        }
        return cal.getTimeInMillis();
    }

    private void setNextAlarm(long triggerTime) {
        AlarmHelper.setAlarmAtTime(this, reminderContent, reminderId, reminderUuid,
                ringtoneUri, vibrateEnabled, triggerTime);
    }

    private void setRetryAlarm() {
        long retryTime = System.currentTimeMillis() + 5 * 60000;
        AlarmHelper.setAlarmAtTime(this, "【再次提醒】" + reminderContent,
                System.currentTimeMillis(), "retry_" + reminderUuid,
                ringtoneUri, vibrateEnabled, retryTime);
    }

    private void startAlarmAndVibration() {
        try {
            Uri uri = Uri.parse(ringtoneUri);
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(this, uri);
            mediaPlayer.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
            );
            mediaPlayer.setLooping(true);
            mediaPlayer.prepare();
            mediaPlayer.start();
        } catch (Exception e) {
            try {
                Uri defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(this, defaultUri);
                mediaPlayer.setAudioAttributes(
                        new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                );
                mediaPlayer.setLooping(true);
                mediaPlayer.prepare();
                mediaPlayer.start();
            } catch (Exception ex) {
                Log.e("FullScreenReminder", "Failed to play default alarm sound", ex);
            }
        }

        if (vibrateEnabled) {
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                long[] pattern = {0, 1000, 1000};
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrator.vibrate(pattern, 0);
                }
            }
        }
    }

    private void stopAlarmAndVibration() {
        if (mediaPlayer != null) {
            try { mediaPlayer.stop(); mediaPlayer.release(); } catch (Exception e) {
                Log.e("FullScreenReminder", "Error stopping media player", e);
            }
            mediaPlayer = null;
        }
        if (vibrator != null) {
            try { vibrator.cancel(); } catch (Exception e) { }
            vibrator = null;
        }
    }

    @Override
    protected void onUserLeaveHint() {
        markHandled(false);
    }

    @Override
    protected void onDestroy() {
        if (!handled && reminderUuid != null) {
            setRetryAlarm();
        }
        stopAlarmAndVibration();
        super.onDestroy();
    }
}
