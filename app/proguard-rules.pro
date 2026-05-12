# 保留行号信息，方便崩溃日志定位
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# 保留应用入口和四大组件
-keep class com.example.reminder2.MainActivity { *; }
-keep class com.example.reminder2.FullScreenReminderActivity { *; }
-keep class com.example.reminder2.AlarmReceiver { *; }
-keep class com.example.reminder2.BootReceiver { *; }

# 保留数据模型（JSON 序列化/反序列化）
-keep class com.example.reminder2.Reminder { *; }
-keep class com.example.reminder2.Category { *; }

# 保留自定义 View
-keep class com.example.reminder2.StepIndicatorView { *; }

# org.json 相关
-keep class org.json.** { *; }

# AndroidX
-keep class androidx.** { *; }
-keep interface androidx.** { *; }

# Material Design
-keep class com.google.android.material.** { *; }
