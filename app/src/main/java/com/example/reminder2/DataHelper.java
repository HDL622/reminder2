package com.example.reminder2;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DataHelper {

    public static List<Reminder> loadReminders(SharedPreferences prefs) {
        List<Reminder> list = new ArrayList<>();
        String json = prefs.getString("reminders", "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Reminder r = new Reminder(o.getLong("id"), o.getString("content"), o.getLong("triggerTimeMillis"));
                if (o.has("uuid")) r.setUuid(o.getString("uuid"));
                if (o.has("repeatType")) r.setRepeatType(o.getString("repeatType"));
                if (o.has("tag")) r.setTag(o.optString("tag", ""));
                if (o.has("completed")) r.setCompleted(o.optBoolean("completed"));
                if (o.has("advanceMinutes")) r.setAdvanceMinutes(o.optInt("advanceMinutes"));
                if (o.has("priority")) r.setPriority(o.optInt("priority"));
                if (o.has("note")) r.setNote(o.optString("note"));
                if (o.has("categoryId")) r.setCategoryId(o.optString("categoryId"));
                if (o.has("ringtoneUri")) r.setRingtoneUri(o.optString("ringtoneUri"));
                if (o.has("vibrateEnabled")) r.setVibrateEnabled(o.optBoolean("vibrateEnabled", true));
                list.add(r);
            }
        } catch (JSONException e) {
            Log.e("DataHelper", "Failed to parse JSON data", e);
            return new ArrayList<>();
        }
        return list;
    }

    public static void saveReminders(SharedPreferences prefs, List<Reminder> list) {
        JSONArray arr = new JSONArray();
        for (Reminder r : list) {
            JSONObject o = new JSONObject();
            try {
                o.put("uuid", r.getUuid());
                o.put("id", r.getId());
                o.put("content", r.getContent());
                o.put("triggerTimeMillis", r.getTriggerTimeMillis());
                o.put("repeatType", r.getRepeatType());
                o.put("tag", r.getTag() != null ? r.getTag() : "");
                o.put("completed", r.isCompleted());
                o.put("advanceMinutes", r.getAdvanceMinutes());
                o.put("priority", r.getPriority());
                o.put("note", r.getNote() != null ? r.getNote() : "");
                o.put("categoryId", r.getCategoryId() != null ? r.getCategoryId() : "");
                o.put("ringtoneUri", r.getRingtoneUri() != null ? r.getRingtoneUri() : "");
                o.put("vibrateEnabled", r.isVibrateEnabled());
            } catch (JSONException e) {
                Log.e("DataHelper", "Failed to serialize data", e);
            }
            arr.put(o);
        }
        prefs.edit().putString("reminders", arr.toString()).apply();
    }

    public static List<Category> loadCategories(SharedPreferences prefs) {
        List<Category> list = new ArrayList<>();
        String json = prefs.getString("categories", "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                list.add(new Category(
                        obj.getString("id"),
                        obj.getString("name"),
                        obj.getInt("color"),
                        obj.optString("icon", "◎"),
                        obj.optInt("sortOrder", i)));
            }
        } catch (JSONException e) {
            Log.e("DataHelper", "Failed to parse JSON data", e);
            return new ArrayList<>();
        }
        Collections.sort(list, (a, b) -> Integer.compare(a.getSortOrder(), b.getSortOrder()));
        return list;
    }

    public static void saveCategories(SharedPreferences prefs, List<Category> list) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < list.size(); i++) {
            Category c = list.get(i);
            JSONObject obj = new JSONObject();
            try {
                obj.put("id", c.getId());
                obj.put("name", c.getName());
                obj.put("color", c.getColor());
                obj.put("icon", c.getIcon());
                obj.put("sortOrder", i);
            } catch (JSONException e) {
                Log.e("DataHelper", "Failed to serialize data", e);
            }
            arr.put(obj);
        }
        prefs.edit().putString("categories", arr.toString()).apply();
    }
}
