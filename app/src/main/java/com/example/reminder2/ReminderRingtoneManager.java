package com.example.reminder2;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ReminderRingtoneManager {

    public static class RingtoneItem {
        public String uri;
        public String name;
        public boolean isCustom;

        public RingtoneItem(String uri, String name, boolean isCustom) {
            this.uri = uri;
            this.name = name;
            this.isCustom = isCustom;
        }
    }

    private Context context;
    private MediaPlayer previewPlayer;
    private SharedPreferences appPrefs;

    public ReminderRingtoneManager(Context context) {
        this.context = context;
        this.appPrefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
    }

    public List<RingtoneItem> getSystemRingtones() {
        List<RingtoneItem> list = new ArrayList<>();
        try {
            RingtoneManager manager = new RingtoneManager(context);
            manager.setType(RingtoneManager.TYPE_ALARM | RingtoneManager.TYPE_NOTIFICATION | RingtoneManager.TYPE_RINGTONE);
            Cursor cursor = manager.getCursor();
            if (cursor == null || cursor.getCount() == 0) {
                Uri defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (defaultUri != null) {
                    list.add(new RingtoneItem(defaultUri.toString(), "默认闹钟铃声", false));
                }
                return list;
            }

            int titleIndex = cursor.getColumnIndex("title");
            int max = 50;
            int loaded = 0;

            while (cursor.moveToNext() && loaded < max) {
                try {
                    int idx = cursor.getPosition();
                    Uri uri = manager.getRingtoneUri(idx);
                    if (uri == null) continue;

                    String name = "铃声 " + (list.size() + 1);
                    if (titleIndex >= 0) {
                        String title = cursor.getString(titleIndex);
                        if (title != null && !title.isEmpty()) {
                            name = title;
                        }
                    }

                    String uriStr = uri.toString();
                    boolean duplicate = false;
                    for (RingtoneItem item : list) {
                        if (uriStr.equals(item.uri)) {
                            duplicate = true;
                            break;
                        }
                    }
                    if (!duplicate) {
                        list.add(new RingtoneItem(uriStr, name, false));
                        loaded++;
                    }
                } catch (Exception ignored) { }
            }
        } catch (Exception e) {
            try {
                Uri defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (defaultUri != null) {
                    list.add(new RingtoneItem(defaultUri.toString(), "默认闹钟铃声", false));
                }
            } catch (Exception ignored) { }
        }
        return list;
    }

    public List<RingtoneItem> getCustomRingtones() {
        List<RingtoneItem> list = new ArrayList<>();
        String json = appPrefs.getString("custom_ringtones", "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                String uri = obj.optString("uri", "");
                String name = obj.optString("name", "自定义铃声");
                if (!uri.isEmpty()) {
                    list.add(new RingtoneItem(uri, name, true));
                }
            }
        } catch (Exception e) { }
        return list;
    }

    public void addCustomRingtone(String uri, String name) {
        List<RingtoneItem> list = getCustomRingtones();
        for (RingtoneItem item : list) {
            if (item.uri.equals(uri)) return;
        }
        list.add(new RingtoneItem(uri, name, true));
        saveCustomRingtones(list);
    }

    public void removeCustomRingtone(String uri) {
        List<RingtoneItem> list = getCustomRingtones();
        list.removeIf(item -> item.uri.equals(uri));
        saveCustomRingtones(list);
    }

    private void saveCustomRingtones(List<RingtoneItem> list) {
        JSONArray arr = new JSONArray();
        for (RingtoneItem item : list) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("uri", item.uri);
                obj.put("name", item.name);
                arr.put(obj);
            } catch (Exception e) { }
        }
        appPrefs.edit().putString("custom_ringtones", arr.toString()).apply();
    }

    public void previewRingtone(String uriStr, OnPreviewCompleteListener listener) {
        stopPreview();
        try {
            Uri uri = Uri.parse(uriStr);
            previewPlayer = new MediaPlayer();
            previewPlayer.setDataSource(context, uri);
            previewPlayer.setAudioAttributes(
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
            );
            previewPlayer.setOnPreparedListener(mp -> {
                mp.start();
                new android.os.Handler(context.getMainLooper()).postDelayed(() -> {
                    stopPreview();
                    if (listener != null) listener.onPreviewComplete();
                }, 3000);
            });
            previewPlayer.setOnErrorListener((mp, what, extra) -> {
                stopPreview();
                if (listener != null) listener.onPreviewComplete();
                return true;
            });
            previewPlayer.prepareAsync();
        } catch (Exception e) {
            stopPreview();
            if (listener != null) listener.onPreviewComplete();
        }
    }

    public void stopPreview() {
        if (previewPlayer != null) {
            try {
                if (previewPlayer.isPlaying()) previewPlayer.stop();
                previewPlayer.release();
            } catch (Exception e) { }
            previewPlayer = null;
        }
    }

    public String getRingtoneName(String uriStr) {
        try {
            Uri uri = Uri.parse(uriStr);
            Ringtone ringtone = RingtoneManager.getRingtone(context, uri);
            if (ringtone != null) {
                String title = ringtone.getTitle(context);
                if (title != null && !title.isEmpty()) return title;
            }
        } catch (Exception e) { }
        return "自定义铃声";
    }

    public interface OnPreviewCompleteListener {
        void onPreviewComplete();
    }
}
