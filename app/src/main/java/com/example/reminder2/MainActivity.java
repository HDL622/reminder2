package com.example.reminder2;

import android.Manifest;
import android.app.AlarmManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;
    private HomeFragment homeFragment;
    private CreateFragment createFragment;
    private SettingsFragment settingsFragment;
    private Fragment activeFragment;
    private SharedPreferences appPrefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        appPrefs = getSharedPreferences("app_prefs", MODE_PRIVATE);

        int themeMode = appPrefs.getInt("theme_mode", 0);
        switch (themeMode) {
            case 1: setTheme(androidx.appcompat.R.style.Theme_AppCompat_NoActionBar); break;
            case 2: setTheme(androidx.appcompat.R.style.Theme_AppCompat_DayNight_NoActionBar); break;
            default: setTheme(R.style.Theme_Reminder2);
        }

        super.onCreate(savedInstanceState);

        // 沉浸式状态栏
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        setContentView(R.layout.activity_main);

        // 处理状态栏和导航栏安全区
        View rootView = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            int navBarHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            // fragment_container 需要为底部导航栏留出空间
            findViewById(R.id.fragment_container).setPadding(0, statusBarHeight, 0, dp2px(56) + navBarHeight);

            // BottomNavigationView 底部增加导航栏高度
            View bottomNav = findViewById(R.id.bottom_navigation);
            bottomNav.setPadding(0, 0, 0, navBarHeight);
            ViewGroup.LayoutParams lp = bottomNav.getLayoutParams();
            lp.height = dp2px(56) + navBarHeight;
            bottomNav.setLayoutParams(lp);

            return insets;
        });

        bottomNavigation = findViewById(R.id.bottom_navigation);

        homeFragment = new HomeFragment();
        createFragment = new CreateFragment();
        settingsFragment = new SettingsFragment();

        FragmentManager fm = getSupportFragmentManager();
        fm.beginTransaction()
                .add(R.id.fragment_container, settingsFragment, "settings").hide(settingsFragment)
                .add(R.id.fragment_container, createFragment, "create").hide(createFragment)
                .add(R.id.fragment_container, homeFragment, "home")
                .commit();
        activeFragment = homeFragment;

        bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                switchFragment(homeFragment);
                return true;
            } else if (id == R.id.nav_create) {
                switchFragment(createFragment);
                return true;
            } else if (id == R.id.nav_settings) {
                switchFragment(settingsFragment);
                return true;
            }
            return false;
        });

        checkAndRequestPermissions();
        showPrivacyDialog();
        checkExactAlarmPermission();
    }

    private int dp2px(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void switchFragment(Fragment target) {
        if (target == activeFragment) return;
        getSupportFragmentManager().beginTransaction()
                .hide(activeFragment)
                .show(target)
                .commit();
        activeFragment = target;
    }

    public void switchToCreateTab() {
        bottomNavigation.setSelectedItemId(R.id.nav_create);
    }

    public void switchToHomeTab() {
        bottomNavigation.setSelectedItemId(R.id.nav_home);
    }

    public void onReminderCreated() {
        if (homeFragment != null) {
            homeFragment.refreshData();
        }
    }

    public void onCategoryChanged() {
        if (homeFragment != null) {
            homeFragment.refreshData();
        }
        if (createFragment != null) {
            createFragment.refreshCategories();
        }
    }

    private void checkAndRequestPermissions() {
        // Android 13+ 通知权限
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1001);
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            if (!pm.isIgnoringBatteryOptimizations(getPackageName())) {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("需要后台运行权限")
                        .setMessage("为了确保提醒准时弹出，需要允许APP在后台运行。")
                        .setPositiveButton("去设置", (d, w) -> startActivity(
                                new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                        .setData(Uri.parse("package:" + getPackageName()))))
                        .setNegativeButton("稍后", null)
                        .show();
                return;
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !android.provider.Settings.canDrawOverlays(this)) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("需要悬浮窗权限")
                    .setMessage("为了在锁屏时弹出全屏提醒，需要开启悬浮窗权限。")
                    .setPositiveButton("去设置", (d, w) -> startActivity(
                            new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                                    .setData(Uri.parse("package:" + getPackageName()))))
                    .setNegativeButton("稍后", null)
                    .show();
        }
    }

    private void showPrivacyDialog() {
        if (!appPrefs.getBoolean("privacy_agreed", false)) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("隐私政策")
                    .setMessage("本APP为纯本地工具，不收集任何个人隐私数据。")
                    .setPositiveButton("同意", (d, w) -> appPrefs.edit().putBoolean("privacy_agreed", true).apply())
                    .setNegativeButton("退出", (d, w) -> finish())
                    .setCancelable(false)
                    .show();
        }
    }

    private void checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (!am.canScheduleExactAlarms()) {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("需要精确闹钟权限")
                        .setMessage("为了确保提醒准时弹出，请允许精确闹钟权限。")
                        .setPositiveButton("去设置", (d, w) -> startActivity(
                                new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                        .setData(Uri.parse("package:" + getPackageName()))))
                        .setNegativeButton("稍后", null)
                        .show();
            }
        }
    }
}
