package com.example.reminder2;

import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class HomeFragment extends Fragment {

    private EditText editTextSearch;
    private TextView buttonCategoryAll;
    private Button buttonBatchMode;
    private Button buttonBatchComplete, buttonBatchDelete, buttonBatchExit;
    private LinearLayout layoutBatchBar, layoutEmptyState;
    private RecyclerView recyclerView, recyclerViewCategories;
    private FloatingActionButton fabAdd;

    private ReminderAdapter adapter;
    private CategoryAdapter categoryAdapter;
    private List<Reminder> reminderList = new ArrayList<>();
    private List<Reminder> allReminderList = new ArrayList<>();
    private List<Category> categoryList = new ArrayList<>();

    private String selectedCategoryId = "";
    private SharedPreferences sharedPreferences;
    private SharedPreferences appPrefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        editTextSearch = view.findViewById(R.id.editTextSearch);
        buttonCategoryAll = view.findViewById(R.id.buttonCategoryAll);
        buttonBatchMode = view.findViewById(R.id.buttonBatchMode);
        buttonBatchComplete = view.findViewById(R.id.buttonBatchComplete);
        buttonBatchDelete = view.findViewById(R.id.buttonBatchDelete);
        buttonBatchExit = view.findViewById(R.id.buttonBatchExit);
        layoutBatchBar = view.findViewById(R.id.layoutBatchBar);
        recyclerView = view.findViewById(R.id.recyclerViewReminders);
        recyclerViewCategories = view.findViewById(R.id.recyclerViewCategories);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);
        fabAdd = view.findViewById(R.id.fab_add);

        sharedPreferences = requireActivity().getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE);
        appPrefs = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ReminderAdapter(
                this::deleteReminder,
                this::toggleComplete,
                this::showItemMenu);
        recyclerView.setAdapter(adapter);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(RecyclerView rv, RecyclerView.ViewHolder vh, RecyclerView.ViewHolder target) { return false; }

            @Override
            public void onSwiped(RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getAdapterPosition();
                if (pos < 0 || pos >= reminderList.size()) return;
                Reminder r = reminderList.get(pos);
                if (direction == ItemTouchHelper.LEFT) {
                    deleteReminder(r);
                    Toast.makeText(requireContext(), "已删除", Toast.LENGTH_SHORT).show();
                } else {
                    toggleComplete(r);
                    Toast.makeText(requireContext(), r.isCompleted() ? "已完成" : "已取消完成", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onChildDraw(Canvas c, RecyclerView rv, RecyclerView.ViewHolder vh, float dX, float dY, int actionState, boolean isCurrentlyActive) {
                if (dX > 0) {
                    ColorDrawable bg = new ColorDrawable(0xFF8EAE8B);
                    bg.setBounds(0, vh.itemView.getTop(), (int) dX, vh.itemView.getBottom());
                    bg.draw(c);
                } else if (dX < 0) {
                    ColorDrawable bg = new ColorDrawable(0xFFC48B7C);
                    bg.setBounds(vh.itemView.getRight() + (int) dX, vh.itemView.getTop(), vh.itemView.getRight(), vh.itemView.getBottom());
                    bg.draw(c);
                }
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
            }
        }).attachToRecyclerView(recyclerView);

        recyclerViewCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        categoryAdapter = new CategoryAdapter(
                category -> { selectedCategoryId = category.getId(); highlightCategoryButton(); filterReminders(); },
                this::showCategoryManageDialog);
        recyclerViewCategories.setAdapter(categoryAdapter);

        loadCategories();
        adapter.setCategoryList(categoryList);
        loadAllReminders();
        cleanupOldReminders();
        filterReminders();
        checkSkippedReminder();

        boolean showSearch = appPrefs.getBoolean("show_search", false);
        editTextSearch.setVisibility(showSearch ? View.VISIBLE : View.GONE);

        editTextSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { filterReminders(); }
            public void afterTextChanged(Editable s) {}
        });

        buttonCategoryAll.setOnClickListener(v -> { selectedCategoryId = ""; highlightCategoryButton(); filterReminders(); });
        buttonBatchMode.setOnClickListener(v -> enterBatchMode());
        buttonBatchComplete.setOnClickListener(v -> batchComplete());
        buttonBatchDelete.setOnClickListener(v -> batchDelete());
        buttonBatchExit.setOnClickListener(v -> exitBatchMode());
        fabAdd.setOnClickListener(v -> ((MainActivity) requireActivity()).switchToCreateTab());
    }

    @Override
    public void onResume() {
        super.onResume();
        // 从设置页删除分类后回来，自动刷新分类列表
        loadCategories();
        filterReminders();
    }

    public void refreshData() {
        loadCategories();
        loadAllReminders();
        filterReminders();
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
                    saveCategories();
                    categoryAdapter.setCategoryList(categoryList);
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
            saveCategories();
            categoryAdapter.setCategoryList(categoryList);
        }).show();
    }

    private void moveToTop(Category category) {
        categoryList.remove(category);
        categoryList.add(0, category);
        for (int i = 0; i < categoryList.size(); i++) categoryList.get(i).setSortOrder(i);
        saveCategories();
        categoryAdapter.setCategoryList(categoryList);
    }

    private void showDeleteConfirmDialog(Category category) {
        AlertDialog dlg = new AlertDialog.Builder(requireContext()).setTitle("删除分类")
                .setMessage("删除分类「" + category.getName() + "」后，关联任务将变为未分类。")
                .setPositiveButton("删除", (d, w) -> {
                    for (Reminder r : allReminderList) {
                        if (category.getId().equals(r.getCategoryId())) {
                            r.setCategoryId("");
                        }
                    }
                    saveReminders();
                    categoryList.remove(category);
                    if (selectedCategoryId.equals(category.getId())) {
                        selectedCategoryId = "";
                        highlightCategoryButton();
                    }
                    saveCategories();
                    categoryAdapter.setCategoryList(categoryList);
                    filterReminders();
                }).setNegativeButton("取消", null).create();
        dlg.setOnShowListener(d -> {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xFF4A4340);
            dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xFF4A4340);
        });
        dlg.show();
    }

    private void highlightCategoryButton() {
        if (selectedCategoryId.isEmpty()) {
            buttonCategoryAll.setTextColor(0xFFFFFFFF);
            buttonCategoryAll.setBackgroundResource(R.drawable.morandi_button_selected_bg);
        } else {
            buttonCategoryAll.setTextColor(0xFF4A4340);
            buttonCategoryAll.setBackgroundResource(R.drawable.morandi_button_unselected_bg);
        }
        categoryAdapter.setSelectedCategoryId(selectedCategoryId);
    }

    private void loadCategories() {
        categoryList = DataHelper.loadCategories(appPrefs);
        categoryAdapter.setCategoryList(categoryList);
        adapter.setCategoryList(categoryList);
    }

    private void saveCategories() {
        DataHelper.saveCategories(appPrefs, categoryList);
        adapter.setCategoryList(categoryList);
    }

    private void loadAllReminders() {
        allReminderList = DataHelper.loadReminders(sharedPreferences);
    }

    private void saveReminders() {
        DataHelper.saveReminders(sharedPreferences, allReminderList);
    }

    private void cleanupOldReminders() {
        long now = System.currentTimeMillis();
        long sevenDays = 7 * 24 * 60 * 60 * 1000L;
        long threeDays = 3 * 24 * 60 * 60 * 1000L;
        boolean changed = false;
        for (int i = allReminderList.size() - 1; i >= 0; i--) {
            Reminder r = allReminderList.get(i);
            long age = now - r.getTriggerTimeMillis();
            if (r.isCompleted() && age > sevenDays) {
                allReminderList.remove(i);
                changed = true;
            } else if (!r.isCompleted() && r.getRepeatType().equals("none") && age > threeDays) {
                allReminderList.remove(i);
                changed = true;
            }
        }
        if (changed) saveReminders();
    }

    private void filterReminders() {
        String search = editTextSearch.getText().toString().trim().toLowerCase();
        reminderList.clear();
        for (Reminder r : allReminderList) {
            if ((selectedCategoryId.isEmpty() || selectedCategoryId.equals(r.getCategoryId()))
                    && (search.isEmpty() || r.getContent().toLowerCase().contains(search)
                    || (r.getNote() != null && r.getNote().toLowerCase().contains(search)))) {
                reminderList.add(r);
            }
        }
        Collections.sort(reminderList, (a, b) -> {
            if (a.isCompleted() != b.isCompleted()) return a.isCompleted() ? 1 : -1;
            int pa = a.getPriority(), pb = b.getPriority();
            int paOrder = pa == 1 ? 0 : pa == 0 ? 1 : 2;
            int pbOrder = pb == 1 ? 0 : pb == 0 ? 1 : 2;
            if (paOrder != pbOrder) return Integer.compare(paOrder, pbOrder);
            return Long.compare(a.getTriggerTimeMillis(), b.getTriggerTimeMillis());
        });
        adapter.setReminderList(reminderList);
        layoutEmptyState.setVisibility(reminderList.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(reminderList.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void deleteReminder(Reminder r) {
        AlarmHelper.cancelAlarm(requireContext(), r);
        allReminderList.remove(r);
        saveReminders();
        filterReminders();
    }

    private void toggleComplete(Reminder r) {
        r.setCompleted(!r.isCompleted());
        saveReminders();
        updateStreak();
        filterReminders();
    }

    private void updateStreak() {
        SharedPreferences sp = requireActivity().getSharedPreferences("streak_prefs", Context.MODE_PRIVATE);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd", Locale.getDefault());
        String today = sdf.format(new java.util.Date());
        String lastDate = sp.getString("last_complete_date", "");
        int streak = sp.getInt("streak", 0);
        int total = sp.getInt("total_completes", 0) + 1;
        if (!today.equals(lastDate)) {
            String yday = sdf.format(new java.util.Date(System.currentTimeMillis() - 86400000L));
            if (lastDate.equals(yday)) { streak++; }
            else if (!lastDate.isEmpty() && !lastDate.equals(today)) { streak = 1; }
            else if (lastDate.isEmpty()) { streak = 1; }
            sp.edit().putString("last_complete_date", today).apply();
        }
        sp.edit().putInt("streak", streak).putInt("total_completes", total)
                .putLong("last_complete_time", System.currentTimeMillis()).apply();
    }

    private void enterBatchMode() {
        adapter.setBatchMode(true);
        layoutBatchBar.setVisibility(View.VISIBLE);
    }

    private void exitBatchMode() {
        adapter.setBatchMode(false);
        layoutBatchBar.setVisibility(View.GONE);
    }

    private void batchComplete() {
        Set<String> selected = adapter.getSelectedUuids();
        for (Reminder r : allReminderList) if (selected.contains(r.getUuid())) r.setCompleted(true);
        saveReminders();
        filterReminders();
        exitBatchMode();
    }

    private void batchDelete() {
        Set<String> selected = adapter.getSelectedUuids();
        for (Reminder r : new ArrayList<>(allReminderList)) {
            if (selected.contains(r.getUuid())) AlarmHelper.cancelAlarm(requireContext(), r);
        }
        allReminderList.removeIf(r -> selected.contains(r.getUuid()));
        saveReminders();
        filterReminders();
        exitBatchMode();
    }

    private void showItemMenu(Reminder r) {
        new AlertDialog.Builder(requireContext()).setTitle(r.getContent())
                .setItems(new String[]{"编辑", "延后30分钟", "添加备注", "删除"}, (d, w) -> {
                    switch (w) {
                        case 0: showEditDialog(r); break;
                        case 1: postponeReminder(r); break;
                        case 2: showNoteDialog(r); break;
                        case 3: deleteReminder(r); break;
                    }
                }).setNegativeButton("取消", null).show();
    }

    private void showEditDialog(Reminder r) {
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 32, 48, 32);

        // Content
        TextView tvContentLabel = new TextView(requireContext());
        tvContentLabel.setText("待办内容");
        tvContentLabel.setTextSize(12);
        tvContentLabel.setTextColor(0xFF8C8380);
        layout.addView(tvContentLabel);

        EditText inputContent = new EditText(requireContext());
        inputContent.setText(r.getContent());
        inputContent.setTextSize(16);
        inputContent.setTextColor(0xFF4A4340);
        inputContent.setHintTextColor(0xFFB5ADA8);
        inputContent.setBackgroundResource(R.drawable.edittext_bg);
        inputContent.setPadding(16, 16, 16, 16);
        layout.addView(inputContent);

        // Category selector
        TextView tvCatLabel = new TextView(requireContext());
        tvCatLabel.setText("分类");
        tvCatLabel.setTextSize(12);
        tvCatLabel.setTextColor(0xFF8C8380);
        tvCatLabel.setPadding(0, 24, 0, 8);
        layout.addView(tvCatLabel);

        final String[] editCategoryId = {r.getCategoryId() != null ? r.getCategoryId() : ""};
        LinearLayout catLayout = new LinearLayout(requireContext());
        catLayout.setOrientation(LinearLayout.HORIZONTAL);
        Button btnNoCat = new Button(requireContext());
        btnNoCat.setText("无");
        btnNoCat.setTextSize(10);
        LinearLayout.LayoutParams catLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        catLp.setMargins(4, 0, 4, 0);
        btnNoCat.setLayoutParams(catLp);
        catLayout.addView(btnNoCat);
        Button[] catButtons = new Button[categoryList.size()];
        for (int i = 0; i < categoryList.size(); i++) {
            Category cat = categoryList.get(i);
            catButtons[i] = new Button(requireContext());
            catButtons[i].setText(cat.getName());
            catButtons[i].setTextSize(10);
            catButtons[i].setLayoutParams(new LinearLayout.LayoutParams(catLp));
            catLayout.addView(catButtons[i]);
        }
        layout.addView(catLayout);

        Runnable updateCatHighlight = () -> {
            if (editCategoryId[0].isEmpty()) {
                btnNoCat.setTextColor(0xFFFFFFFF);
                btnNoCat.setBackgroundColor(0xFF4A4340);
            } else {
                btnNoCat.setTextColor(0xFF4A4340);
                btnNoCat.setBackgroundResource(R.drawable.button_outline_bg);
            }
            for (int i = 0; i < categoryList.size(); i++) {
                if (editCategoryId[0].equals(categoryList.get(i).getId())) {
                    catButtons[i].setTextColor(0xFFFFFFFF);
                    catButtons[i].setBackgroundColor(0xFF4A4340);
                } else {
                    catButtons[i].setTextColor(0xFF4A4340);
                    catButtons[i].setBackgroundResource(R.drawable.button_outline_bg);
                }
            }
        };
        btnNoCat.setOnClickListener(v -> { editCategoryId[0] = ""; updateCatHighlight.run(); });
        for (int i = 0; i < categoryList.size(); i++) {
            final int idx = i;
            catButtons[i].setOnClickListener(v -> { editCategoryId[0] = categoryList.get(idx).getId(); updateCatHighlight.run(); });
        }
        updateCatHighlight.run();

        // Time
        TextView tvTimeLabel = new TextView(requireContext());
        tvTimeLabel.setText("提醒时间");
        tvTimeLabel.setTextSize(12);
        tvTimeLabel.setTextColor(0xFF8C8380);
        tvTimeLabel.setPadding(0, 24, 0, 8);
        layout.addView(tvTimeLabel);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        final Calendar editCal = Calendar.getInstance();
        editCal.setTimeInMillis(r.getTriggerTimeMillis());

        Button btnPickTime = new Button(requireContext());
        btnPickTime.setText(sdf.format(editCal.getTime()));
        btnPickTime.setBackgroundResource(R.drawable.button_outline_bg);
        btnPickTime.setOnClickListener(v -> {
            View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_datetime_picker, null);
            DatePicker dp = dialogView.findViewById(R.id.datePicker);
            TimePicker tp = dialogView.findViewById(R.id.timePicker);
            TextView preview = dialogView.findViewById(R.id.textPreview);
            Button cancelBtn = dialogView.findViewById(R.id.btnCancel);
            Button confirmBtn = dialogView.findViewById(R.id.btnConfirm);

            tp.setIs24HourView(true);
            tp.setCurrentHour(editCal.get(Calendar.HOUR_OF_DAY));
            tp.setCurrentMinute(editCal.get(Calendar.MINUTE));
            dp.init(editCal.get(Calendar.YEAR), editCal.get(Calendar.MONTH), editCal.get(Calendar.DAY_OF_MONTH),
                    (view, y, mo, d) -> preview.setText(String.format("%d-%02d-%02d  %02d:%02d",
                            y, mo + 1, d, tp.getCurrentHour(), tp.getCurrentMinute())));
            tp.setOnTimeChangedListener((view, h, min) -> preview.setText(String.format("%d-%02d-%02d  %02d:%02d",
                    dp.getYear(), dp.getMonth() + 1, dp.getDayOfMonth(), h, min)));
            preview.setText(String.format("%d-%02d-%02d  %02d:%02d",
                    dp.getYear(), dp.getMonth() + 1, dp.getDayOfMonth(), tp.getCurrentHour(), tp.getCurrentMinute()));

            AlertDialog dlg = new AlertDialog.Builder(requireContext())
                    .setTitle("修改提醒时间")
                    .setView(dialogView)
                    .setCancelable(true)
                    .create();

            cancelBtn.setOnClickListener(vv -> dlg.dismiss());
            confirmBtn.setOnClickListener(vv -> {
                editCal.set(dp.getYear(), dp.getMonth(), dp.getDayOfMonth(),
                        tp.getCurrentHour(), tp.getCurrentMinute(), 0);
                btnPickTime.setText(sdf.format(editCal.getTime()));
                dlg.dismiss();
            });
            dlg.show();
        });
        layout.addView(btnPickTime);

        // Repeat type
        TextView tvRepeatLabel = new TextView(requireContext());
        tvRepeatLabel.setText("重复类型");
        tvRepeatLabel.setTextSize(12);
        tvRepeatLabel.setTextColor(0xFF8C8380);
        tvRepeatLabel.setPadding(0, 24, 0, 8);
        layout.addView(tvRepeatLabel);

        String[] repeatNames = {"仅一次", "每天", "工作日", "休息日", "每周", "每月", "间隔N天"};
        String[] repeatValues = {"none", "daily", "workday", "rest", "weekly", "monthly", "interval"};
        final String[] editRepeatType = {r.getRepeatType()};
        Button[] repeatButtons = new Button[repeatNames.length];

        LinearLayout repeatLayout = new LinearLayout(requireContext());
        repeatLayout.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            repeatButtons[i] = new Button(requireContext());
            repeatButtons[i].setText(repeatNames[i]);
            repeatButtons[i].setTextSize(10);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.setMargins(2, 0, 2, 0);
            repeatButtons[i].setLayoutParams(lp);
            repeatButtons[i].setOnClickListener(v -> {
                editRepeatType[0] = repeatValues[idx];
                updateEditRepeatButtons(repeatButtons, repeatValues, editRepeatType[0]);
            });
            repeatLayout.addView(repeatButtons[i]);
        }
        layout.addView(repeatLayout);

        LinearLayout repeatLayout2 = new LinearLayout(requireContext());
        repeatLayout2.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 4; i < repeatNames.length; i++) {
            final int idx = i;
            repeatButtons[i] = new Button(requireContext());
            repeatButtons[i].setText(repeatNames[i]);
            repeatButtons[i].setTextSize(10);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.setMargins(2, 0, 2, 0);
            repeatButtons[i].setLayoutParams(lp);
            repeatButtons[i].setOnClickListener(v -> {
                if (idx == 6) {
                    EditText intervalInput = new EditText(requireContext());
                    intervalInput.setHint("输入间隔天数");
                    intervalInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                    intervalInput.setPadding(32, 32, 32, 32);
                    new AlertDialog.Builder(requireContext())
                            .setTitle("间隔N天重复")
                            .setView(intervalInput)
                            .setPositiveButton("确定", (dd, ww) -> {
                                String days = intervalInput.getText().toString().trim();
                                if (!days.isEmpty()) {
                                    editRepeatType[0] = "interval:" + days;
                                    updateEditRepeatButtons(repeatButtons, repeatValues, editRepeatType[0]);
                                }
                            }).setNegativeButton("取消", null).show();
                } else {
                    editRepeatType[0] = repeatValues[idx];
                    updateEditRepeatButtons(repeatButtons, repeatValues, editRepeatType[0]);
                }
            });
            repeatLayout2.addView(repeatButtons[i]);
        }
        layout.addView(repeatLayout2);
        updateEditRepeatButtons(repeatButtons, repeatValues, editRepeatType[0]);

        // Priority
        TextView tvPriorityLabel = new TextView(requireContext());
        tvPriorityLabel.setText("优先级");
        tvPriorityLabel.setTextSize(12);
        tvPriorityLabel.setTextColor(0xFF8C8380);
        tvPriorityLabel.setPadding(0, 24, 0, 8);
        layout.addView(tvPriorityLabel);

        String[] priorityNames = {"紧急", "普通", "低"};
        int[] priorityValues = {1, 0, 2};
        final int[] editPriority = {r.getPriority()};
        Button[] priorityButtons = new Button[3];

        LinearLayout priorityLayout = new LinearLayout(requireContext());
        priorityLayout.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            priorityButtons[i] = new Button(requireContext());
            priorityButtons[i].setText(priorityNames[i]);
            priorityButtons[i].setTextSize(11);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.setMargins(4, 0, 4, 0);
            priorityButtons[i].setLayoutParams(lp);
            priorityButtons[i].setOnClickListener(v -> {
                editPriority[0] = priorityValues[idx];
                updateEditPriorityButtons(priorityButtons, priorityValues, editPriority[0]);
            });
            priorityLayout.addView(priorityButtons[i]);
        }
        layout.addView(priorityLayout);
        updateEditPriorityButtons(priorityButtons, priorityValues, editPriority[0]);

        new AlertDialog.Builder(requireContext())
                .setTitle("编辑任务")
                .setView(layout)
                .setPositiveButton("保存", (d, w) -> {
                    String newContent = inputContent.getText().toString().trim();
                    if (!newContent.isEmpty()) r.setContent(newContent);
                    r.setTriggerTimeMillis(editCal.getTimeInMillis());
                    r.setRepeatType(editRepeatType[0]);
                    r.setPriority(editPriority[0]);
                    r.setCategoryId(editCategoryId[0]);
                    AlarmHelper.cancelAlarm(requireContext(), r);
                    AlarmHelper.setAlarm(requireContext(), r);
                    saveReminders();
                    filterReminders();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void updateEditRepeatButtons(Button[] buttons, String[] values, String currentType) {
        for (int i = 0; i < buttons.length; i++) {
            boolean selected = values[i].equals(currentType) ||
                    (values[i].equals("interval") && currentType.startsWith("interval"));
            buttons[i].setTextColor(selected ? 0xFFFFFFFF : 0xFF4A4340);
            buttons[i].setBackgroundResource(selected ? R.drawable.morandi_button_selected_bg : R.drawable.morandi_button_unselected_bg);
        }
    }

    private void updateEditPriorityButtons(Button[] buttons, int[] values, int currentPriority) {
        for (int i = 0; i < buttons.length; i++) {
            boolean selected = values[i] == currentPriority;
            buttons[i].setTextColor(selected ? 0xFFFFFFFF : 0xFF4A4340);
            buttons[i].setBackgroundResource(selected ? R.drawable.morandi_button_selected_bg : R.drawable.morandi_button_unselected_bg);
        }
    }

    private void postponeReminder(Reminder r) {
        r.setTriggerTimeMillis(r.getTriggerTimeMillis() + 30 * 60000L);
        AlarmHelper.cancelAlarm(requireContext(), r);
        AlarmHelper.setAlarm(requireContext(), r);
        saveReminders();
        filterReminders();
        Toast.makeText(requireContext(), "已延后30分钟", Toast.LENGTH_SHORT).show();
    }

    private void showNoteDialog(Reminder r) {
        EditText input = new EditText(requireContext());
        input.setText(r.getNote());
        input.setHint("输入备注...");
        input.setTextColor(0xFF4A4340);
        input.setHintTextColor(0xFFB5ADA8);
        input.setBackgroundResource(R.drawable.edittext_bg);
        input.setPadding(32, 32, 32, 32);
        input.setMinHeight(120);
        new AlertDialog.Builder(requireContext()).setTitle("打卡备注").setView(input)
                .setPositiveButton("保存", (d, w) -> {
                    r.setNote(input.getText().toString().trim());
                    saveReminders();
                }).setNegativeButton("取消", null).show();
    }

    private void checkSkippedReminder() {
        SharedPreferences prefs = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        long lastAlarm = prefs.getLong("last_alarm_time", 0);
        long lastClose = prefs.getLong("last_close_time", 0);
        if (lastAlarm > 0 && lastAlarm > lastClose) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("提醒确认")
                    .setMessage("你刚才跳过了提醒，是否标记为已完成？")
                    .setPositiveButton("已完成", (d, w) -> prefs.edit().putLong("last_close_time", System.currentTimeMillis()).apply())
                    .setNegativeButton("未完成", (d, w) -> prefs.edit().putLong("last_close_time", System.currentTimeMillis()).apply())
                    .setCancelable(false)
                    .show();
        }
    }
}
