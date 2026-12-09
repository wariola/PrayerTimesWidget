# Preserve AppWidgetProvider, WorkManager workers, and preference enums under R8
-keep class com.prayertimes.widget.widget.PrayerTimesWidgetProvider { *; }
-keep class com.prayertimes.widget.widget.PrayerUpdateWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclassmembers enum com.prayertimes.widget.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
