package com.example.reminder2;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            rescheduleAllAlarms(context);
        }
    }

    private void rescheduleAllAlarms(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE);
        String json = prefs.getString("reminders", "[]");
        try {
            JSONArray arr = new JSONArray(json);
            long now = System.currentTimeMillis();

            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                boolean completed = obj.optBoolean("completed", false);
                if (completed) continue;

                long triggerTime = obj.optLong("triggerTimeMillis", 0);
                if (triggerTime <= 0 || triggerTime < now) continue;

                String content = obj.optString("content", "");
                long id = obj.optLong("id", 0);
                String uuid = obj.optString("uuid", "");
                String ringtoneUri = obj.optString("ringtoneUri", "");
                boolean vibrateEnabled = obj.optBoolean("vibrateEnabled", true);

                Reminder r = new Reminder(id, content, triggerTime);
                r.setUuid(uuid);
                r.setRingtoneUri(ringtoneUri);
                r.setVibrateEnabled(vibrateEnabled);
                AlarmHelper.setAlarm(context, r);
            }
        } catch (Exception e) {
            // silently fail
        }
    }
}
