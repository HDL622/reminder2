package com.example.reminder2;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.RingtoneManager;
import android.os.Bundle;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class CreateFragment extends Fragment {

    private StepIndicatorView stepIndicator;
    private View step1, step2, step3, step4;
    private Button buttonBack, buttonNext;
    private int currentStep = 0;

    private EditText editTextContent, editTextAdvance;
    private TextView textSelectedTime, textSummary;
    private Button buttonPickDateTime, buttonPickRingtone, buttonConfirm;
    private Button buttonRepeatNone, buttonRepeatDaily, buttonRepeatWorkday, buttonRepeatWeekly;
    private Button buttonRepeatRest, buttonRepeatMonthly, buttonRepeatInterval;
    private Button buttonPriorityLow, buttonPriorityMid, buttonPriorityHigh;
    private CheckBox checkBoxVibrate;
    private RecyclerView recyclerViewCreateCategories;

    private Calendar selectedCalendar;
    private String selectedRepeatType = "none";
    private int selectedPriority = 0;
    private String selectedCategoryId = "";
    private String selectedRingtoneUri = "";
    private boolean selectedVibrate = true;

    private CategoryAdapter createCategoryAdapter;
    private List<Category> categoryList = new ArrayList<>();
    private SharedPreferences appPrefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_create, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        appPrefs = requireActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        selectedRingtoneUri = appPrefs.getString("default_ringtone",
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM).toString());
        selectedVibrate = appPrefs.getBoolean("default_vibrate", true);

        stepIndicator = view.findViewById(R.id.stepIndicator);
        step1 = view.findViewById(R.id.step1);
        step2 = view.findViewById(R.id.step2);
        step3 = view.findViewById(R.id.step3);
        step4 = view.findViewById(R.id.step4);
        buttonBack = view.findViewById(R.id.buttonBack);
        buttonNext = view.findViewById(R.id.buttonNext);

        editTextContent = view.findViewById(R.id.editTextContent);
        editTextAdvance = view.findViewById(R.id.editTextAdvance);
        textSelectedTime = view.findViewById(R.id.textSelectedTime);
        textSummary = view.findViewById(R.id.textSummary);
        buttonPickDateTime = view.findViewById(R.id.buttonPickDateTime);
        buttonPickRingtone = view.findViewById(R.id.buttonPickRingtone);
        buttonConfirm = view.findViewById(R.id.buttonConfirm);
        checkBoxVibrate = view.findViewById(R.id.checkBoxVibrate);
        recyclerViewCreateCategories = view.findViewById(R.id.recyclerViewCreateCategories);

        buttonRepeatNone = view.findViewById(R.id.buttonRepeatNone);
        buttonRepeatDaily = view.findViewById(R.id.buttonRepeatDaily);
        buttonRepeatWorkday = view.findViewById(R.id.buttonRepeatWorkday);
        buttonRepeatWeekly = view.findViewById(R.id.buttonRepeatWeekly);
        buttonRepeatRest = view.findViewById(R.id.buttonRepeatRest);
        buttonRepeatMonthly = view.findViewById(R.id.buttonRepeatMonthly);
        buttonRepeatInterval = view.findViewById(R.id.buttonRepeatInterval);

        buttonPriorityLow = view.findViewById(R.id.buttonPriorityLow);
        buttonPriorityMid = view.findViewById(R.id.buttonPriorityMid);
        buttonPriorityHigh = view.findViewById(R.id.buttonPriorityHigh);

        checkBoxVibrate.setChecked(selectedVibrate);

        recyclerViewCreateCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        createCategoryAdapter = new CategoryAdapter(
                category -> { selectedCategoryId = category.getId(); createCategoryAdapter.setSelectedCategoryId(selectedCategoryId); },
                category -> {});
        recyclerViewCreateCategories.setAdapter(createCategoryAdapter);

        loadCategories();
        setupRepeatButtons();
        setupPriorityButtons();
        highlightCreateCategoryButton();

        buttonPickDateTime.setOnClickListener(v -> showDateTimePicker());
        buttonPickRingtone.setOnClickListener(v -> showRingtonePicker());
        buttonConfirm.setOnClickListener(v -> addReminder());

        buttonNext.setOnClickListener(v -> nextStep());
        buttonBack.setOnClickListener(v -> prevStep());

        showStep(0);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (appPrefs != null) {
            loadCategories();
        }
    }

    public void refreshCategories() {
        if (appPrefs != null) {
            loadCategories();
        }
    }

    private void loadCategories() {
        categoryList = DataHelper.loadCategories(appPrefs);
        createCategoryAdapter.setCategoryList(categoryList);
    }

    private void highlightCreateCategoryButton() {
        createCategoryAdapter.setSelectedCategoryId(selectedCategoryId);
    }

    private void showStep(int step) {
        currentStep = step;
        step1.setVisibility(step == 0 ? View.VISIBLE : View.GONE);
        step2.setVisibility(step == 1 ? View.VISIBLE : View.GONE);
        step3.setVisibility(step == 2 ? View.VISIBLE : View.GONE);
        step4.setVisibility(step == 3 ? View.VISIBLE : View.GONE);
        stepIndicator.setCurrentStep(step);
        buttonBack.setVisibility(step > 0 ? View.VISIBLE : View.GONE);
        buttonNext.setText(step < 3 ? "下一步" : "下一步");
        if (step == 3) {
            updateSummary();
            buttonNext.setVisibility(View.GONE);
            buttonConfirm.setVisibility(View.VISIBLE);
        } else {
            buttonNext.setVisibility(View.VISIBLE);
            buttonConfirm.setVisibility(View.GONE);
        }
    }

    private void nextStep() {
        if (currentStep == 0) {
            String content = editTextContent.getText().toString().trim();
            if (content.isEmpty()) {
                Toast.makeText(requireContext(), "请输入待办内容", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        if (currentStep == 1) {
            if (selectedCalendar == null) {
                Toast.makeText(requireContext(), "请选择提醒时间", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        if (currentStep < 3) {
            showStep(currentStep + 1);
        }
    }

    private void prevStep() {
        if (currentStep > 0) {
            showStep(currentStep - 1);
        }
    }

    private void setupRepeatButtons() {
        Button[] buttons = {buttonRepeatNone, buttonRepeatDaily, buttonRepeatWorkday, buttonRepeatWeekly,
                buttonRepeatRest, buttonRepeatMonthly, buttonRepeatInterval};
        String[] values = {"none", "daily", "workday", "weekly", "rest", "monthly", "interval"};

        for (int i = 0; i < buttons.length; i++) {
            final int idx = i;
            buttons[i].setOnClickListener(v -> {
                if (idx == 6) {
                    showIntervalDialog(buttons, values);
                } else {
                    selectedRepeatType = values[idx];
                    updateRepeatButtons(buttons, values);
                }
            });
        }
        updateRepeatButtons(buttons, values);
    }

    private void showIntervalDialog(Button[] buttons, String[] values) {
        EditText input = new EditText(requireContext());
        input.setHint("输入间隔天数");
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        input.setTextColor(0xFF4A4340);
        input.setHintTextColor(0xFFB5ADA8);
        input.setBackgroundResource(R.drawable.edittext_bg);
        input.setPadding(32, 32, 32, 32);
        new AlertDialog.Builder(requireContext())
                .setTitle("间隔N天重复")
                .setView(input)
                .setPositiveButton("确定", (d, w) -> {
                    String days = input.getText().toString().trim();
                    if (!days.isEmpty()) {
                        selectedRepeatType = "interval:" + days;
                        updateRepeatButtons(buttons, values);
                    }
                }).setNegativeButton("取消", null).show();
    }

    private void updateRepeatButtons(Button[] buttons, String[] values) {
        for (int i = 0; i < buttons.length; i++) {
            boolean selected = values[i].equals(selectedRepeatType) ||
                    (values[i].equals("interval") && selectedRepeatType.startsWith("interval"));
            buttons[i].setTextColor(selected ? 0xFFFFFFFF : 0xFF4A4340);
            buttons[i].setBackgroundResource(selected ? R.drawable.morandi_button_selected_bg : R.drawable.morandi_button_unselected_bg);
        }
    }

    private void setupPriorityButtons() {
        Button[] buttons = {buttonPriorityHigh, buttonPriorityMid, buttonPriorityLow};
        int[] values = {1, 0, 2};
        for (int i = 0; i < buttons.length; i++) {
            final int val = values[i];
            buttons[i].setOnClickListener(v -> {
                selectedPriority = val;
                updatePriorityButtons(buttons, values);
            });
        }
        updatePriorityButtons(buttons, values);
    }

    private void updatePriorityButtons(Button[] buttons, int[] values) {
        for (int i = 0; i < buttons.length; i++) {
            boolean selected = values[i] == selectedPriority;
            buttons[i].setTextColor(selected ? 0xFFFFFFFF : 0xFF4A4340);
            buttons[i].setBackgroundResource(selected ? R.drawable.morandi_button_selected_bg : R.drawable.morandi_button_unselected_bg);
        }
    }

    private void showDateTimePicker() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_datetime_picker, null);
        DatePicker datePicker = dialogView.findViewById(R.id.datePicker);
        TimePicker timePicker = dialogView.findViewById(R.id.timePicker);
        TextView textPreview = dialogView.findViewById(R.id.textPreview);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);
        Button btnConfirm = dialogView.findViewById(R.id.btnConfirm);

        Calendar now = Calendar.getInstance();
        timePicker.setIs24HourView(true);
        timePicker.setCurrentHour(now.get(Calendar.HOUR_OF_DAY));
        timePicker.setCurrentMinute(now.get(Calendar.MINUTE));

        // 实时预览
        Runnable updatePreview = () -> {
            int y = datePicker.getYear();
            int m = datePicker.getMonth() + 1;
            int d = datePicker.getDayOfMonth();
            int h = timePicker.getCurrentHour();
            int min = timePicker.getCurrentMinute();
            textPreview.setText(String.format("%d-%02d-%02d  %02d:%02d", y, m, d, h, min));
        };
        updatePreview.run();

        datePicker.init(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH),
                (view, year, monthOfYear, dayOfMonth) -> updatePreview.run());
        timePicker.setOnTimeChangedListener((view, hourOfDay, minute) -> updatePreview.run());

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("设置提醒时间")
                .setView(dialogView)
                .setCancelable(true)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnConfirm.setOnClickListener(v -> {
            int y = datePicker.getYear();
            int mo = datePicker.getMonth();
            int d = datePicker.getDayOfMonth();
            int h = timePicker.getCurrentHour();
            int mi = timePicker.getCurrentMinute();

            selectedCalendar = Calendar.getInstance();
            selectedCalendar.set(y, mo, d, h, mi, 0);
            textSelectedTime.setText(String.format("%d-%02d-%02d %02d:%02d", y, mo + 1, d, h, mi));
            dialog.dismiss();
        });

        dialog.show();
    }

    private void showRingtonePicker() {
        RingtonePickerDialog picker = new RingtonePickerDialog(requireActivity(), (uri, name) -> {
            selectedRingtoneUri = uri;
            Toast.makeText(requireContext(), "已选择: " + name, Toast.LENGTH_SHORT).show();
        });
        picker.show(selectedRingtoneUri);
    }

    private void updateSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("内容: ").append(editTextContent.getText().toString().trim()).append("\n\n");

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        sb.append("时间: ").append(selectedCalendar != null ? sdf.format(selectedCalendar.getTime()) : "未设置").append("\n\n");

        String repeatText;
        switch (selectedRepeatType) {
            case "daily": repeatText = "每天"; break;
            case "workday": repeatText = "工作日"; break;
            case "rest": repeatText = "休息日"; break;
            case "weekly": repeatText = "每周"; break;
            case "monthly": repeatText = "每月"; break;
            default:
                if (selectedRepeatType.startsWith("interval")) {
                    repeatText = "每" + selectedRepeatType.replace("interval:", "") + "天";
                } else {
                    repeatText = "仅一次";
                }
        }
        sb.append("重复: ").append(repeatText).append("\n\n");

        String priorityText = selectedPriority == 1 ? "紧急" : selectedPriority == 2 ? "低" : "普通";
        sb.append("优先级: ").append(priorityText).append("\n\n");

        String advance = editTextAdvance.getText().toString().trim();
        if (!advance.isEmpty() && !advance.equals("0")) {
            sb.append("提前: ").append(advance).append(" 分钟\n\n");
        }

        if (!selectedCategoryId.isEmpty()) {
            for (Category c : categoryList) {
                if (c.getId().equals(selectedCategoryId)) {
                    sb.append("分类: ").append(c.getName()).append("\n");
                    break;
                }
            }
        }

        textSummary.setText(sb.toString());
    }

    private void addReminder() {
        String content = editTextContent.getText().toString().trim();
        if (content.isEmpty()) {
            Toast.makeText(requireContext(), "请输入待办内容", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedCalendar == null) {
            Toast.makeText(requireContext(), "请选择提醒时间", Toast.LENGTH_SHORT).show();
            return;
        }
        long triggerTime = selectedCalendar.getTimeInMillis();
        int advance = 0;
        try { advance = Integer.parseInt(editTextAdvance.getText().toString().trim()); } catch (Exception e) { }

        if (triggerTime <= System.currentTimeMillis() && selectedRepeatType.equals("none")) {
            Toast.makeText(requireContext(), "提醒时间必须晚于当前时间", Toast.LENGTH_SHORT).show();
            return;
        }

        selectedVibrate = checkBoxVibrate.isChecked();
        long id = System.currentTimeMillis() + (long) (Math.random() * 1000);
        Reminder r = new Reminder(id, content, triggerTime);
        r.setRepeatType(selectedRepeatType);
        r.setAdvanceMinutes(advance);
        r.setPriority(selectedPriority);
        r.setCategoryId(selectedCategoryId);
        r.setRingtoneUri(selectedRingtoneUri);
        r.setVibrateEnabled(selectedVibrate);

        SharedPreferences sp = requireActivity().getSharedPreferences("reminder_prefs", Context.MODE_PRIVATE);
        List<Reminder> all = DataHelper.loadReminders(sp);
        all.add(r);
        DataHelper.saveReminders(sp, all);
        AlarmHelper.setAlarm(requireContext(), r);

        if (advance > 0) {
            Reminder ar = new Reminder(id + 1, "【提前提醒】" + content, triggerTime - advance * 60000L);
            ar.setRingtoneUri(selectedRingtoneUri);
            ar.setVibrateEnabled(selectedVibrate);
            all.add(ar);
            DataHelper.saveReminders(sp, all);
            AlarmHelper.setAlarm(requireContext(), ar);
        }

        Toast.makeText(requireContext(), "提醒已创建", Toast.LENGTH_SHORT).show();
        resetForm();
        ((MainActivity) requireActivity()).onReminderCreated();
        ((MainActivity) requireActivity()).switchToHomeTab();
    }

    private void resetForm() {
        editTextContent.setText("");
        editTextAdvance.setText("");
        textSelectedTime.setText("暂未选择时间");
        selectedCalendar = null;
        selectedRepeatType = "none";
        selectedPriority = 0;
        selectedCategoryId = "";
        createCategoryAdapter.setSelectedCategoryId("");

        Button[] repeatBtns = {buttonRepeatNone, buttonRepeatDaily, buttonRepeatWorkday, buttonRepeatWeekly,
                buttonRepeatRest, buttonRepeatMonthly, buttonRepeatInterval};
        String[] repeatVals = {"none", "daily", "workday", "weekly", "rest", "monthly", "interval"};
        updateRepeatButtons(repeatBtns, repeatVals);

        Button[] priorityBtns = {buttonPriorityHigh, buttonPriorityMid, buttonPriorityLow};
        int[] priorityVals = {1, 0, 2};
        updatePriorityButtons(priorityBtns, priorityVals);

        showStep(0);
    }
}
