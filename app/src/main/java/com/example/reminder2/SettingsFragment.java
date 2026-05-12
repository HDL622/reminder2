package com.example.reminder2;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class SettingsFragment extends Fragment {

    private TextView textStreakDays, textTotalCompletes, textWeeklyRate;
    private LinearLayout layoutCategoryStats, layoutHeatmap, layoutCategoryList, layoutBgColors;
    private CheckBox checkBoxVibrate, checkBoxSearch;
    private Button buttonPauseAll;
    private SharedPreferences streakPrefs, reminderPrefs, appPrefs;
    private List<Category> categoryList = new ArrayList<>();
    private boolean allPaused = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        streakPrefs = requireActivity().getSharedPreferences("streak_prefs", Context.MODE_PRIVATE);
        reminderPrefs = requireActivity().getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE);
        appPrefs = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);

        textStreakDays = view.findViewById(R.id.textStreakDays);
        textTotalCompletes = view.findViewById(R.id.textTotalCompletes);
        textWeeklyRate = view.findViewById(R.id.textWeeklyRate);
        layoutCategoryStats = view.findViewById(R.id.layoutCategoryStats);
        layoutHeatmap = view.findViewById(R.id.layoutHeatmap);
        layoutCategoryList = view.findViewById(R.id.layoutCategoryList);
        layoutBgColors = view.findViewById(R.id.layoutBgColors);
        checkBoxVibrate = view.findViewById(R.id.checkBoxVibrate);
        checkBoxSearch = view.findViewById(R.id.checkBoxSearch);
        buttonPauseAll = view.findViewById(R.id.buttonPauseAll);

        Button buttonChooseRingtone = view.findViewById(R.id.buttonChooseRingtone);
        Button buttonAddCategorySettings = view.findViewById(R.id.buttonAddCategorySettings);
        Button buttonExportCSV = view.findViewById(R.id.buttonExportCSV);
        Button buttonBackup = view.findViewById(R.id.buttonBackup);
        Button buttonRestore = view.findViewById(R.id.buttonRestore);

        allPaused = appPrefs.getBoolean("all_paused", false);
        updatePauseButton();

        boolean defaultVibrate = appPrefs.getBoolean("default_vibrate", true);
        checkBoxVibrate.setChecked(defaultVibrate);
        checkBoxVibrate.setOnCheckedChangeListener((btn, checked) ->
                appPrefs.edit().putBoolean("default_vibrate", checked).apply());

        boolean showSearch = appPrefs.getBoolean("show_search", false);
        checkBoxSearch.setChecked(showSearch);
        checkBoxSearch.setOnCheckedChangeListener((btn, checked) ->
                appPrefs.edit().putBoolean("show_search", checked).apply());

        buttonPauseAll.setOnClickListener(v -> togglePauseAll());
        buttonChooseRingtone.setOnClickListener(v -> showRingtoneListDialog());
        buttonAddCategorySettings.setOnClickListener(v -> showAddCategoryDialog());
        buttonExportCSV.setOnClickListener(v -> exportCSV());
        buttonBackup.setOnClickListener(v -> manualBackup());
        buttonRestore.setOnClickListener(v -> showRestoreDialog());

        setupBgColorPicker();
        autoBackup();
        loadStats();
        loadHeatmap();
        loadCategoryManagement();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
        loadHeatmap();
        loadCategoryManagement();
    }

    private void togglePauseAll() {
        allPaused = !allPaused;
        appPrefs.edit().putBoolean("all_paused", allPaused).apply();
        updatePauseButton();
        Toast.makeText(requireContext(), allPaused ? "已暂停所有提醒" : "已恢复所有提醒", Toast.LENGTH_SHORT).show();
    }

    private void updatePauseButton() {
        if (allPaused) {
            buttonPauseAll.setText("恢复提醒");
            buttonPauseAll.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF8EAE8B));
        } else {
            buttonPauseAll.setText("暂停所有提醒");
            buttonPauseAll.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFD4A574));
        }
    }

    private void showRingtoneListDialog() {
        String currentUri = appPrefs.getString("default_ringtone", "");
        RingtonePickerDialog picker = new RingtonePickerDialog(requireActivity(), (uri, name) -> {
            appPrefs.edit().putString("default_ringtone", uri).apply();
            Toast.makeText(requireContext(), "已选择: " + name, Toast.LENGTH_SHORT).show();
        });
        picker.show(currentUri);
    }

    private void setupBgColorPicker() {
        layoutBgColors.removeAllViews();
        int currentBgColor = appPrefs.getInt("fullscreen_bg_color", 0xFF000000);
        int[] bgColors = {0xFF000000, 0xFF1A237E, 0xFFB71C1C, 0xFF1B5E20, 0xFF4A148C, 0xFFE65100};
        String[] bgNames = {"黑色", "深蓝", "深红", "深绿", "深紫", "橙色"};

        for (int i = 0; i < bgColors.length; i++) {
            final int color = bgColors[i];
            View colorBtn = new View(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(48, 48);
            lp.setMargins(8, 0, 8, 0);
            colorBtn.setLayoutParams(lp);
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(color);
            if (color == currentBgColor) bg.setStroke(4, 0xFFFFFFFF);
            colorBtn.setBackground(bg);
            colorBtn.setOnClickListener(v -> {
                appPrefs.edit().putInt("fullscreen_bg_color", color).apply();
                setupBgColorPicker();
                Toast.makeText(requireContext(), "已设置背景色", Toast.LENGTH_SHORT).show();
            });
            layoutBgColors.addView(colorBtn);
        }
    }

    private void loadCategoryManagement() {
        layoutCategoryList.removeAllViews();
        categoryList = DataHelper.loadCategories(appPrefs);

        for (Category cat : categoryList) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 8, 0, 8);

            View dot = new View(requireContext());
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(24, 24);
            dotLp.setMargins(0, 0, 12, 0);
            dot.setLayoutParams(dotLp);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(cat.getColor());
            dot.setBackground(dotBg);
            row.addView(dot);

            TextView tvName = new TextView(requireContext());
            tvName.setText(cat.getName());
            tvName.setTextSize(14);
            tvName.setTextColor(0xFF4A4340);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            tvName.setLayoutParams(nameLp);
            row.addView(tvName);

            Button btnManage = new Button(requireContext());
            btnManage.setText("管理");
            btnManage.setTextSize(11);
            btnManage.setTextColor(0xFF8C8380);
            btnManage.setBackgroundResource(R.drawable.button_outline_bg);
            btnManage.setMinWidth(0);
            btnManage.setMinimumWidth(0);
            btnManage.setPadding(24, 0, 24, 0);
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp2px(32));
            btnManage.setLayoutParams(btnLp);
            btnManage.setOnClickListener(v -> showCategoryManageDialog(cat));
            row.addView(btnManage);

            layoutCategoryList.addView(row);
        }
    }

    private void showAddCategoryDialog() {
        LinearLayout wrapper = new LinearLayout(requireContext());
        wrapper.setPadding(32, 48, 32, 32);
        EditText input = new EditText(requireContext());
        input.setHint("输入分类名称");
        input.setTextColor(0xFF4A4340);
        input.setHintTextColor(0xFFB5ADA8);
        input.setBackgroundResource(R.drawable.edittext_bg);
        input.setPadding(24, 24, 24, 24);
        input.setMinHeight(100);
        wrapper.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        AlertDialog dlg = new AlertDialog.Builder(requireContext())
                .setTitle("新建分类")
                .setView(wrapper)
                .setPositiveButton("创建", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        int[] colors = {0xFF9BB5C9, 0xFFC4A6B8, 0xFFA8C4A0, 0xFFD4B896, 0xFFB8A9C9, 0xFFC9B99B, 0xFFA8BCC4, 0xFFC4A89B};
                        Category cat = new Category(UUID.randomUUID().toString(), name,
                                colors[categoryList.size() % colors.length], "◎", categoryList.size());
                        categoryList.add(cat);
                        DataHelper.saveCategories(appPrefs, categoryList);
                        loadCategoryManagement();
                        ((MainActivity) requireActivity()).onCategoryChanged();
                    }
                }).setNegativeButton("取消", null).create();
        dlg.setOnShowListener(d -> {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xFF4A4340);
            dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xFF4A4340);
        });
        dlg.show();
    }

    private void showCategoryManageDialog(Category category) {
        new AlertDialog.Builder(requireContext())
                .setTitle("管理分类：" + category.getName())
                .setItems(new String[]{"重命名", "更改颜色", "置顶", "删除"}, (d, w) -> {
                    switch (w) {
                        case 0: showRenameDialog(category); break;
                        case 1: showColorPickerDialog(category); break;
                        case 2: moveToTop(category); break;
                        case 3: showDeleteConfirmDialog(category); break;
                    }
                }).setNegativeButton("取消", null).show();
    }

    private void showRenameDialog(Category category) {
        EditText input = new EditText(requireContext());
        input.setText(category.getName());
        input.setTextColor(0xFF4A4340);
        input.setHintTextColor(0xFFB5ADA8);
        input.setBackgroundResource(R.drawable.edittext_bg);
        input.setPadding(32, 32, 32, 32);
        input.setMinHeight(120);
        AlertDialog dlg = new AlertDialog.Builder(requireContext()).setTitle("重命名分类").setView(input)
                .setPositiveButton("确定", (d, w) -> {
                    category.setName(input.getText().toString().trim());
                    DataHelper.saveCategories(appPrefs, categoryList);
                    loadCategoryManagement();
                    ((MainActivity) requireActivity()).onCategoryChanged();
                }).setNegativeButton("取消", null).create();
        dlg.setOnShowListener(d -> {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xFF4A4340);
            dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xFF4A4340);
        });
        dlg.show();
    }

    private void showColorPickerDialog(Category category) {
        int[] colors = {0xFF9BB5C9, 0xFFC4A6B8, 0xFFA8C4A0, 0xFFD4B896, 0xFFB8A9C9, 0xFFC9B99B, 0xFFA8BCC4, 0xFFC4A89B};
        String[] names = {"蓝色", "粉色", "绿色", "棕色", "紫色", "金色", "青色", "珊瑚"};
        new AlertDialog.Builder(requireContext()).setTitle("选择颜色").setItems(names, (d, w) -> {
            category.setColor(colors[w]);
            DataHelper.saveCategories(appPrefs, categoryList);
            loadCategoryManagement();
            ((MainActivity) requireActivity()).onCategoryChanged();
        }).show();
    }

    private void moveToTop(Category category) {
        categoryList.remove(category);
        categoryList.add(0, category);
        for (int i = 0; i < categoryList.size(); i++) categoryList.get(i).setSortOrder(i);
        DataHelper.saveCategories(appPrefs, categoryList);
        loadCategoryManagement();
        ((MainActivity) requireActivity()).onCategoryChanged();
    }

    private void showDeleteConfirmDialog(Category category) {
        AlertDialog dlg = new AlertDialog.Builder(requireContext()).setTitle("删除分类")
                .setMessage("删除分类「" + category.getName() + "」后，关联任务将变为未分类。")
                .setPositiveButton("删除", (d, w) -> {
                    List<Reminder> allReminders = DataHelper.loadReminders(reminderPrefs);
                    for (Reminder r : allReminders) {
                        if (category.getId().equals(r.getCategoryId())) {
                            r.setCategoryId("");
                        }
                    }
                    DataHelper.saveReminders(reminderPrefs, allReminders);
                    categoryList.remove(category);
                    DataHelper.saveCategories(appPrefs, categoryList);
                    loadCategoryManagement();
                    ((MainActivity) requireActivity()).onCategoryChanged();
                }).setNegativeButton("取消", null).create();
        dlg.setOnShowListener(d -> {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xFF4A4340);
            dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xFF4A4340);
        });
        dlg.show();
    }

    private void loadStats() {
        int streak = streakPrefs.getInt("streak", 0);
        int totalCompletes = streakPrefs.getInt("total_completes", 0);
        textStreakDays.setText(String.valueOf(streak));
        textTotalCompletes.setText(String.valueOf(totalCompletes));

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        long weekStart = cal.getTimeInMillis();

        int weeklyTasks = 0, weeklyCompleted = 0;
        String json = reminderPrefs.getString("reminders", "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                long time = obj.getLong("triggerTimeMillis");
                if (time >= weekStart) {
                    weeklyTasks++;
                    if (obj.optBoolean("completed", false)) weeklyCompleted++;
                }
            }
        } catch (Exception e) { }

        int rate = weeklyTasks > 0 ? (weeklyCompleted * 100 / weeklyTasks) : 0;
        textWeeklyRate.setText(rate + "%");

        layoutCategoryStats.removeAllViews();
        Map<String, Integer> catCount = new HashMap<>();
        Map<String, String> catNames = new HashMap<>();
        Map<String, Integer> catColors = new HashMap<>();

        String catJson = appPrefs.getString("categories", "[]");
        try {
            JSONArray catArr = new JSONArray(catJson);
            for (int i = 0; i < catArr.length(); i++) {
                JSONObject obj = catArr.getJSONObject(i);
                catNames.put(obj.getString("id"), obj.getString("name"));
                catColors.put(obj.getString("id"), obj.getInt("color"));
                catCount.put(obj.getString("id"), 0);
            }
        } catch (Exception e) { }

        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                if (obj.optBoolean("completed", false)) {
                    String cid = obj.optString("categoryId", "");
                    if (!cid.isEmpty() && catCount.containsKey(cid)) {
                        catCount.put(cid, catCount.get(cid) + 1);
                    }
                }
            }
        } catch (Exception e) { }

        for (Map.Entry<String, Integer> entry : catCount.entrySet()) {
            String name = catNames.get(entry.getKey());
            int color = catColors.containsKey(entry.getKey()) ? catColors.get(entry.getKey()) : 0xFF999999;
            if (name == null) name = "未知";

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 8, 0, 8);

            View dot = new View(requireContext());
            dot.setLayoutParams(new LinearLayout.LayoutParams(16, 16));
            dot.setBackgroundColor(color);
            row.addView(dot);

            TextView tvName = new TextView(requireContext());
            tvName.setText(name);
            tvName.setTextSize(14);
            tvName.setTextColor(0xFF4A4340);
            tvName.setPadding(12, 0, 0, 0);
            row.addView(tvName);

            TextView tvCount = new TextView(requireContext());
            tvCount.setText(entry.getValue() + "次");
            tvCount.setTextSize(14);
            tvCount.setTextColor(0xFF8C8380);
            tvCount.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            tvCount.setTextAlignment(View.TEXT_ALIGNMENT_TEXT_END);
            row.addView(tvCount);

            layoutCategoryStats.addView(row);
        }
    }

    private void loadHeatmap() {
        layoutHeatmap.removeAllViews();
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        SimpleDateFormat displayFormat = new SimpleDateFormat("M/d", Locale.getDefault());

        Map<String, Integer> dayCompletes = new HashMap<>();
        String json = reminderPrefs.getString("reminders", "[]");
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                if (obj.optBoolean("completed", false)) {
                    long time = obj.getLong("triggerTimeMillis");
                    String day = dateFormat.format(new Date(time));
                    dayCompletes.put(day, dayCompletes.getOrDefault(day, 0) + 1);
                }
            }
        } catch (Exception e) { }

        int maxCount = 0;
        for (int v : dayCompletes.values()) if (v > maxCount) maxCount = v;
        if (maxCount == 0) maxCount = 1;

        // 星期标签
        String[] weekLabels = {"一", "二", "三", "四", "五", "六", "日"};
        LinearLayout weekLabelRow = new LinearLayout(requireContext());
        weekLabelRow.setOrientation(LinearLayout.HORIZONTAL);
        weekLabelRow.setPadding(dp2px(28), 0, 0, 0);
        for (String label : weekLabels) {
            TextView tv = new TextView(requireContext());
            tv.setText(label);
            tv.setTextSize(10);
            tv.setTextColor(0xFF8C8380);
            tv.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp2px(36), LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp2px(2), 0, dp2px(2), 0);
            tv.setLayoutParams(lp);
            weekLabelRow.addView(tv);
        }
        layoutHeatmap.addView(weekLabelRow);

        for (int row = 0; row < 4; row++) {
            LinearLayout rowLayout = new LinearLayout(requireContext());
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            rowLayout.setPadding(0, dp2px(2), 0, dp2px(2));

            // 日期标签
            int firstDaysAgo = 27 - (row * 7);
            Calendar firstDayCal = (Calendar) cal.clone();
            firstDayCal.add(Calendar.DAY_OF_MONTH, -firstDaysAgo);
            TextView dateLabel = new TextView(requireContext());
            dateLabel.setText(displayFormat.format(firstDayCal.getTime()));
            dateLabel.setTextSize(9);
            dateLabel.setTextColor(0xFF8C8380);
            dateLabel.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams dateLp = new LinearLayout.LayoutParams(dp2px(26), dp2px(36));
            dateLabel.setLayoutParams(dateLp);
            rowLayout.addView(dateLabel);

            for (int col = 0; col < 7; col++) {
                int daysAgo = 27 - (row * 7 + col);
                Calendar dayCal = (Calendar) cal.clone();
                dayCal.add(Calendar.DAY_OF_MONTH, -daysAgo);
                String dayStr = dateFormat.format(dayCal.getTime());
                final int count = dayCompletes.getOrDefault(dayStr, 0);

                TextView cell = new TextView(requireContext());
                cell.setGravity(Gravity.CENTER);
                cell.setTextSize(9);
                if (count > 0) {
                    cell.setText(String.valueOf(count));
                    cell.setTextColor(0xFFFFFFFF);
                }
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp2px(36), dp2px(36));
                params.setMargins(dp2px(2), dp2px(2), dp2px(2), dp2px(2));
                cell.setLayoutParams(params);

                int cellColor;
                if (count == 0) {
                    cellColor = Color.argb(60, 200, 200, 200);
                } else if (count <= maxCount / 3) {
                    cellColor = Color.argb(180, 142, 174, 139);
                } else if (count <= maxCount * 2 / 3) {
                    cellColor = Color.argb(220, 120, 160, 115);
                } else {
                    cellColor = Color.argb(255, 90, 140, 85);
                }

                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.RECTANGLE);
                bg.setCornerRadius(dp2px(6));
                bg.setColor(cellColor);
                cell.setBackground(bg);

                final String dateStr = displayFormat.format(dayCal.getTime());
                cell.setOnLongClickListener(v -> {
                    Toast.makeText(requireContext(), dateStr + " 完成" + count + "次", Toast.LENGTH_SHORT).show();
                    return true;
                });

                rowLayout.addView(cell);
            }
            layoutHeatmap.addView(rowLayout);
        }

        // 图例
        LinearLayout legendLayout = new LinearLayout(requireContext());
        legendLayout.setOrientation(LinearLayout.HORIZONTAL);
        legendLayout.setPadding(0, dp2px(12), 0, 0);
        legendLayout.setGravity(Gravity.CENTER);

        TextView legendText = new TextView(requireContext());
        legendText.setText("少 ");
        legendText.setTextSize(11);
        legendText.setTextColor(0xFF8C8380);
        legendLayout.addView(legendText);

        int[] legendAlphas = {60, 180, 220, 255};
        int[][] legendColors = {{200, 200, 200}, {142, 174, 139}, {120, 160, 115}, {90, 140, 85}};
        for (int i = 0; i < 4; i++) {
            View cell = new View(requireContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp2px(20), dp2px(20));
            params.setMargins(dp2px(3), 0, dp2px(3), 0);
            cell.setLayoutParams(params);
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(dp2px(4));
            bg.setColor(Color.argb(legendAlphas[i], legendColors[i][0], legendColors[i][1], legendColors[i][2]));
            cell.setBackground(bg);
            legendLayout.addView(cell);
        }

        TextView legendText2 = new TextView(requireContext());
        legendText2.setText(" 多");
        legendText2.setTextSize(11);
        legendText2.setTextColor(0xFF8C8380);
        legendLayout.addView(legendText2);

        layoutHeatmap.addView(legendLayout);
    }

    private void autoBackup() {
        long lastBackup = appPrefs.getLong("last_auto_backup", 0);
        long now = System.currentTimeMillis();
        if (now - lastBackup > 24 * 60 * 60 * 1000L) {
            SharedPreferences backupPrefs = requireActivity().getSharedPreferences("backup_prefs", Context.MODE_PRIVATE);
            backupPrefs.edit()
                    .putString("reminders_auto", reminderPrefs.getString("reminders", "[]"))
                    .putString("categories_auto", appPrefs.getString("categories", "[]"))
                    .putLong("auto_backup_time", now).apply();
            appPrefs.edit().putLong("last_auto_backup", now).apply();
        }
    }

    private void exportCSV() {
        StringBuilder csv = new StringBuilder("内容,时间,标签,重复,已完成\n");
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        try {
            JSONArray arr = new JSONArray(reminderPrefs.getString("reminders", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                csv.append(obj.getString("content")).append(",");
                csv.append(sdf.format(new Date(obj.getLong("triggerTimeMillis")))).append(",");
                csv.append(obj.optString("tag", "")).append(",");
                csv.append(obj.optString("repeatType", "none")).append(",");
                csv.append(obj.optBoolean("completed", false) ? "是" : "否").append("\n");
            }
        } catch (Exception e) { return; }

        String fileName = "到点了_数据_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date()) + ".csv";

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = requireContext().getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    try (java.io.OutputStream os = requireContext().getContentResolver().openOutputStream(uri)) {
                        if (os != null) {
                            os.write(csv.toString().getBytes("UTF-8"));
                            os.flush();
                        }
                    }
                    Toast.makeText(requireContext(), "已导出到下载文件夹", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(requireContext(), "导出失败", Toast.LENGTH_SHORT).show();
                }
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File file = new File(dir, fileName);
                FileWriter writer = new FileWriter(file);
                writer.write(csv.toString());
                writer.close();
                Toast.makeText(requireContext(), "已导出到 " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), "导出失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void manualBackup() {
        SharedPreferences backupPrefs = requireActivity().getSharedPreferences("backup_prefs", Context.MODE_PRIVATE);
        backupPrefs.edit()
                .putString("reminders_backup", reminderPrefs.getString("reminders", "[]"))
                .putString("categories_backup", appPrefs.getString("categories", "[]"))
                .putLong("backup_time", System.currentTimeMillis()).apply();
        Toast.makeText(requireContext(), "备份完成！", Toast.LENGTH_SHORT).show();
    }

    private void showRestoreDialog() {
        SharedPreferences backupPrefs = requireActivity().getSharedPreferences("backup_prefs", Context.MODE_PRIVATE);
        long backupTime = backupPrefs.getLong("backup_time", 0);
        long autoBackupTime = backupPrefs.getLong("auto_backup_time", 0);

        if (backupTime == 0 && autoBackupTime == 0) {
            Toast.makeText(requireContext(), "没有找到备份数据", Toast.LENGTH_SHORT).show();
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        List<String> optionList = new ArrayList<>();
        if (backupTime > 0) optionList.add("手动备份 (" + sdf.format(new Date(backupTime)) + ")");
        if (autoBackupTime > 0) optionList.add("自动备份 (" + sdf.format(new Date(autoBackupTime)) + ")");

        new AlertDialog.Builder(requireContext())
                .setTitle("选择要恢复的备份")
                .setItems(optionList.toArray(new String[0]), (d, w) -> {
                    boolean useManual = (backupTime > 0 && w == 0) || (backupTime == 0 && w == 0);
                    if (backupTime > 0 && autoBackupTime > 0) useManual = w == 0;
                    restoreBackup(useManual);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private int dp2px(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void restoreBackup(boolean useManual) {
        SharedPreferences backupPrefs = requireActivity().getSharedPreferences("backup_prefs", Context.MODE_PRIVATE);
        String remindersKey = useManual ? "reminders_backup" : "reminders_auto";
        String categoriesKey = useManual ? "categories_backup" : "categories_auto";

        String remindersJson = backupPrefs.getString(remindersKey, "");
        String categoriesJson = backupPrefs.getString(categoriesKey, "");

        if (remindersJson.isEmpty() && categoriesJson.isEmpty()) {
            Toast.makeText(requireContext(), "备份数据为空", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("确认恢复")
                .setMessage("恢复备份将覆盖当前所有数据，确定继续？")
                .setPositiveButton("恢复", (d, w) -> {
                    if (!remindersJson.isEmpty()) reminderPrefs.edit().putString("reminders", remindersJson).apply();
                    if (!categoriesJson.isEmpty()) appPrefs.edit().putString("categories", categoriesJson).apply();
                    Toast.makeText(requireContext(), "恢复成功！请重启APP", Toast.LENGTH_LONG).show();
                    loadStats();
                    loadHeatmap();
                    loadCategoryManagement();
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
