package com.example.reminder2;

import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.ViewHolder> {

    private List<Reminder> reminderList = new ArrayList<>();
    private List<Category> categoryList = new ArrayList<>();
    private OnDeleteClickListener deleteClickListener;
    private OnCompleteClickListener completeClickListener;
    private OnItemLongClickListener longClickListener;
    private boolean batchMode = false;
    private Set<String> selectedUuids = new HashSet<>();

    public interface OnDeleteClickListener { void onDeleteClick(Reminder reminder); }
    public interface OnCompleteClickListener { void onCompleteClick(Reminder reminder); }
    public interface OnItemLongClickListener { void onItemLongClick(Reminder reminder); }

    public ReminderAdapter(OnDeleteClickListener deleteListener,
                           OnCompleteClickListener completeListener,
                           OnItemLongClickListener longListener) {
        this.deleteClickListener = deleteListener;
        this.completeClickListener = completeListener;
        this.longClickListener = longListener;
    }

    public void setReminderList(List<Reminder> list) {
        this.reminderList = list;
        notifyDataSetChanged();
    }

    public void setCategoryList(List<Category> list) {
        this.categoryList = list;
        notifyDataSetChanged();
    }

    public void setBatchMode(boolean enabled) {
        this.batchMode = enabled;
        if (!enabled) selectedUuids.clear();
        notifyDataSetChanged();
    }

    public boolean isBatchMode() { return batchMode; }
    public Set<String> getSelectedUuids() { return selectedUuids; }

    public void toggleSelection(String uuid) {
        if (selectedUuids.contains(uuid)) selectedUuids.remove(uuid);
        else selectedUuids.add(uuid);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reminder, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Reminder reminder = reminderList.get(position);

        holder.checkBox.setVisibility(batchMode ? View.VISIBLE : View.GONE);
        holder.checkBox.setChecked(selectedUuids.contains(reminder.getUuid()));

        // Category tag
        String catName = "";
        int catColor = 0;
        if (reminder.getCategoryId() != null && !reminder.getCategoryId().isEmpty()) {
            for (Category c : categoryList) {
                if (c.getId().equals(reminder.getCategoryId())) {
                    catName = c.getName();
                    catColor = c.getColor();
                    break;
                }
            }
        }
        if (!catName.isEmpty()) {
            holder.viewCategoryDot.setVisibility(View.VISIBLE);
            holder.textCategoryName.setVisibility(View.VISIBLE);
            holder.textCategoryName.setText(catName);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(catColor);
            holder.viewCategoryDot.setBackground(dotBg);
        } else {
            holder.viewCategoryDot.setVisibility(View.GONE);
            holder.textCategoryName.setVisibility(View.GONE);
        }

        // Content with repeat/advance info
        String displayText = reminder.getContent();
        String tag = reminder.getTag();
        if (tag != null && !tag.isEmpty()) displayText = "【" + tag + "】" + displayText;
        String repeatType = reminder.getRepeatType();
        if (repeatType != null && !repeatType.equals("none")) {
            if (repeatType.startsWith("interval")) {
                displayText += " 🔄每" + repeatType.replace("interval:", "") + "天";
            } else {
                switch (repeatType) {
                    case "daily": displayText += " 🔄每天"; break;
                    case "workday": displayText += " 🔄工作日"; break;
                    case "rest": displayText += " 🔄休息日"; break;
                    case "weekly": displayText += " 🔄每周"; break;
                    case "monthly": displayText += " 🔄每月"; break;
                }
            }
        }
        if (reminder.getAdvanceMinutes() > 0)
            displayText += " ⏰提前" + reminder.getAdvanceMinutes() + "分";
        holder.textContent.setText(displayText);

        // Priority
        int priority = reminder.getPriority();
        if (priority == 1) {
            holder.textPriority.setText("紧急");
            holder.textPriority.setTextColor(0xFFC48B7C);
            holder.textPriority.setVisibility(View.VISIBLE);
        } else if (priority == 2) {
            holder.textPriority.setText("低");
            holder.textPriority.setTextColor(0xFF8EAE8B);
            holder.textPriority.setVisibility(View.VISIBLE);
        } else {
            holder.textPriority.setVisibility(View.GONE);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        holder.textTime.setText(sdf.format(new Date(reminder.getTriggerTimeMillis())));

        if (reminder.isCompleted()) {
            holder.textContent.setPaintFlags(holder.textContent.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.textContent.setTextColor(0xFFB5ADA8);
            holder.textTime.setTextColor(0xFFB5ADA8);
            holder.buttonComplete.setText("已完成");
            holder.buttonComplete.setTextColor(0xFFB5ADA8);
            holder.itemView.setAlpha(0.7f);
        } else {
            holder.textContent.setPaintFlags(holder.textContent.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.textContent.setTextColor(0xFF4A4340);
            holder.textTime.setTextColor(0xFF8C8380);
            holder.buttonComplete.setText("完成");
            holder.buttonComplete.setTextColor(0xFF4A4340);
            holder.itemView.setAlpha(1.0f);
        }

        holder.buttonComplete.setOnClickListener(v -> {
            if (!batchMode && completeClickListener != null) completeClickListener.onCompleteClick(reminder);
        });
        holder.buttonDelete.setOnClickListener(v -> {
            if (!batchMode && deleteClickListener != null) deleteClickListener.onDeleteClick(reminder);
        });
        holder.itemView.setOnLongClickListener(v -> {
            if (!batchMode && longClickListener != null) {
                longClickListener.onItemLongClick(reminder);
                return true;
            }
            return false;
        });
        holder.itemView.setOnClickListener(v -> {
            if (batchMode) toggleSelection(reminder.getUuid());
        });
    }

    @Override
    public int getItemCount() { return reminderList.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textContent, textTime, textPriority, textCategoryName;
        View viewCategoryDot;
        Button buttonComplete, buttonDelete;
        CheckBox checkBox;

        ViewHolder(View itemView) {
            super(itemView);
            textContent = itemView.findViewById(R.id.textItemContent);
            textTime = itemView.findViewById(R.id.textItemTime);
            textPriority = itemView.findViewById(R.id.textPriority);
            textCategoryName = itemView.findViewById(R.id.textCategoryName);
            viewCategoryDot = itemView.findViewById(R.id.viewCategoryDot);
            buttonComplete = itemView.findViewById(R.id.buttonComplete);
            buttonDelete = itemView.findViewById(R.id.buttonDelete);
            checkBox = itemView.findViewById(R.id.checkBoxSelect);
        }
    }
}
