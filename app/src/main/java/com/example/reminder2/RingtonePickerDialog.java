package com.example.reminder2;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class RingtonePickerDialog {

    public interface OnRingtoneSelectedListener {
        void onRingtoneSelected(String uri, String name);
    }

    private Activity activity;
    private ReminderRingtoneManager ringtoneManager;
    private OnRingtoneSelectedListener listener;
    private AlertDialog currentDialog;

    public RingtonePickerDialog(Activity activity, OnRingtoneSelectedListener listener) {
        this.activity = activity;
        this.ringtoneManager = new ReminderRingtoneManager(activity);
        this.listener = listener;
    }

    public void show(String currentUri) {
        try {
            View dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_ringtone_picker, null);
            RecyclerView recyclerView = dialogView.findViewById(R.id.recyclerViewRingtones);
            Button btnAddCustom = dialogView.findViewById(R.id.btnAddCustomRingtone);
            ProgressBar progressBar = dialogView.findViewById(R.id.progressBarRingtones);
            TextView textLoading = dialogView.findViewById(R.id.textLoadingRingtones);
            recyclerView.setLayoutManager(new LinearLayoutManager(activity));

            // 显示加载状态
            if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
            if (textLoading != null) textLoading.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);

            currentDialog = new AlertDialog.Builder(activity)
                    .setTitle("选择铃声")
                    .setView(dialogView)
                    .setNegativeButton("取消", (d, w) -> ringtoneManager.stopPreview())
                    .create();
            currentDialog.show();

            // 后台加载铃声列表
            new Thread(() -> {
                List<ReminderRingtoneManager.RingtoneItem> allItems = new ArrayList<>();
                try {
                    allItems.addAll(ringtoneManager.getSystemRingtones());
                    allItems.addAll(ringtoneManager.getCustomRingtones());
                } catch (Exception e) { }

                List<ReminderRingtoneManager.RingtoneItem> finalItems = allItems;
                activity.runOnUiThread(() -> {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                    if (textLoading != null) textLoading.setVisibility(View.GONE);

                    if (finalItems.isEmpty()) {
                        Toast.makeText(activity, "未找到可用铃声", Toast.LENGTH_SHORT).show();
                        if (currentDialog != null && currentDialog.isShowing()) {
                            currentDialog.dismiss();
                        }
                        return;
                    }

                    recyclerView.setVisibility(View.VISIBLE);
                    RingtoneListAdapter adapter = new RingtoneListAdapter(finalItems, currentUri);
                    recyclerView.setAdapter(adapter);
                });
            }).start();

            btnAddCustom.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.setType("audio/*");
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    activity.startActivityForResult(intent, 1001);
                } catch (Exception e) {
                    Toast.makeText(activity, "无法打开文件选择器", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            Toast.makeText(activity, "加载铃声列表失败", Toast.LENGTH_SHORT).show();
        }
    }

    public void handleActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == 1001 && resultCode == Activity.RESULT_OK && data != null) {
            try {
                Uri uri = data.getData();
                if (uri != null) {
                    activity.getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    String name = ringtoneManager.getRingtoneName(uri.toString());
                    ringtoneManager.addCustomRingtone(uri.toString(), name);
                    Toast.makeText(activity, "已添加: " + name, Toast.LENGTH_SHORT).show();
                    if (currentDialog != null && currentDialog.isShowing()) {
                        currentDialog.dismiss();
                    }
                    show(uri.toString());
                }
            } catch (Exception e) {
                Toast.makeText(activity, "添加铃声失败", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private class RingtoneListAdapter extends RecyclerView.Adapter<RingtoneListAdapter.VH> {
        private List<ReminderRingtoneManager.RingtoneItem> items;
        private String selectedUri;

        RingtoneListAdapter(List<ReminderRingtoneManager.RingtoneItem> items, String selectedUri) {
            this.items = items;
            this.selectedUri = selectedUri;
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_ringtone, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH holder, int position) {
            try {
                ReminderRingtoneManager.RingtoneItem item = items.get(position);
                holder.textName.setText(item.name != null ? item.name : "铃声");
                holder.textTag.setVisibility(item.isCustom ? View.VISIBLE : View.GONE);

                boolean isSelected = item.uri != null && item.uri.equals(selectedUri);
                holder.textName.setTextColor(isSelected ? 0xFFD4956A : 0xFF4A4340);
                holder.itemView.setBackgroundColor(isSelected ? 0xFFF5F0EB : 0x00000000);

                holder.btnPlay.setOnClickListener(v -> {
                    try {
                        ringtoneManager.previewRingtone(item.uri, null);
                    } catch (Exception e) {
                        Toast.makeText(v.getContext(), "播放失败", Toast.LENGTH_SHORT).show();
                    }
                });

                holder.itemView.setOnClickListener(v -> {
                    if (listener != null && item.uri != null) {
                        listener.onRingtoneSelected(item.uri, item.name);
                    }
                    ringtoneManager.stopPreview();
                    if (currentDialog != null && currentDialog.isShowing()) {
                        currentDialog.dismiss();
                    }
                });
            } catch (Exception e) { }
        }

        @Override
        public int getItemCount() { return items != null ? items.size() : 0; }

        class VH extends RecyclerView.ViewHolder {
            TextView textName, textTag;
            ImageButton btnPlay;
            VH(View v) {
                super(v);
                textName = v.findViewById(R.id.textRingtoneName);
                textTag = v.findViewById(R.id.textRingtoneTag);
                btnPlay = v.findViewById(R.id.btnPlayRingtone);
            }
        }
    }
}
