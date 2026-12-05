# Keep Room entities and database classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep ML Kit Text Recognition
-keep class com.google.mlkit.vision.text.** { *; }
-dontwarn com.google.mlkit.**

# Keep WorkManager Workers
-keep class com.autopulse.app.core.notifications.ReminderCheckWorker { *; }
-keep class com.autopulse.app.core.backup.AutoBackupWorker { *; }

# Keep enums used in Room / JSON / Navigation
-keepclassmembers enum com.autopulse.app.core.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
