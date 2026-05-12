package com.example.reminder2;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

public class AlarmHelper {

    public static int safeRequestCode(String uuid) {
        if (uuid == null) return 0;
        return uuid.hashCode() & 0x7FFFFFFF;
    }

    public static void setAlarm(Context context, Reminder r) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(context, AlarmReceiver.class);
        i.putExtra("REMINDER_CONTENT", r.getContent());
        i.putExtra("REMINDER_ID", r.getId());
        i.putExtra("REMINDER_UUID", r.getUuid());
        i.putExtra("RINGTONE_URI", r.getRingtoneUri());
        i.putExtra("VIBRATE_ENABLED", r.isVibrateEnabled());
        PendingIntent pi = PendingIntent.getBroadcast(context, safeRequestCode(r.getUuid()), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.getTriggerTimeMillis(), pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.getTriggerTimeMillis(), pi);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.getTriggerTimeMillis(), pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, r.getTriggerTimeMillis(), pi);
        }
    }

    public static void setAlarmAtTime(Context context, String content, long id, String uuid,
                                       String ringtoneUri, boolean vibrate, long triggerTime) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(context, AlarmReceiver.class);
        i.putExtra("REMINDER_CONTENT", content);
        i.putExtra("REMINDER_ID", id);
        i.putExtra("REMINDER_UUID", uuid);
        i.putExtra("RINGTONE_URI", ringtoneUri);
        i.putExtra("VIBRATE_ENABLED", vibrate);
        PendingIntent pi = PendingIntent.getBroadcast(context, safeRequestCode(uuid), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi);
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pi);
        }
    }

    public static void cancelAlarm(Context context, Reminder r) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        am.cancel(PendingIntent.getBroadcast(context, safeRequestCode(r.getUuid()),
                new Intent(context, AlarmReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
    }
}
