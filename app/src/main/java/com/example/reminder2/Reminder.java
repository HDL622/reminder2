package com.example.reminder2;

import java.util.UUID;

public class Reminder {
    private String uuid;
    private long id;
    private String content;
    private long triggerTimeMillis;
    private String repeatType;
    private String tag;
    private boolean completed;
    private int advanceMinutes;
    private int priority;
    private String note;
    private String categoryId;
    private String ringtoneUri;
    private boolean vibrateEnabled;

    public Reminder(long id, String content, long triggerTimeMillis) {
        this.uuid = UUID.randomUUID().toString();
        this.id = id;
        this.content = content;
        this.triggerTimeMillis = triggerTimeMillis;
        this.repeatType = "none";
        this.tag = "";
        this.completed = false;
        this.advanceMinutes = 0;
        this.priority = 0;
        this.note = "";
        this.categoryId = "";
        this.ringtoneUri = "";
        this.vibrateEnabled = true;
    }

    public String getUuid() { return uuid; }
    public long getId() { return id; }
    public String getContent() { return content; }
    public long getTriggerTimeMillis() { return triggerTimeMillis; }
    public String getRepeatType() { return repeatType; }
    public String getTag() { return tag; }
    public boolean isCompleted() { return completed; }
    public int getAdvanceMinutes() { return advanceMinutes; }
    public int getPriority() { return priority; }
    public String getNote() { return note; }
    public String getCategoryId() { return categoryId; }
    public String getRingtoneUri() { return ringtoneUri; }
    public boolean isVibrateEnabled() { return vibrateEnabled; }

    public void setUuid(String u) { this.uuid = u; }
    public void setContent(String c) { this.content = c; }
    public void setRepeatType(String t) { this.repeatType = t; }
    public void setTag(String t) { this.tag = t; }
    public void setTriggerTimeMillis(long t) { this.triggerTimeMillis = t; }
    public void setCompleted(boolean c) { this.completed = c; }
    public void setAdvanceMinutes(int m) { this.advanceMinutes = m; }
    public void setPriority(int p) { this.priority = p; }
    public void setNote(String n) { this.note = n; }
    public void setCategoryId(String c) { this.categoryId = c; }
    public void setRingtoneUri(String r) { this.ringtoneUri = r; }
    public void setVibrateEnabled(boolean v) { this.vibrateEnabled = v; }
}