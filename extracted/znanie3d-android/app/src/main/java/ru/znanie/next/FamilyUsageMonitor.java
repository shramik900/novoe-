package ru.znanie.next;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Counts foreground time across every child-app Activity and enforces the family daily limit. */
public final class FamilyUsageMonitor extends Application implements Application.ActivityLifecycleCallbacks {
    private static final String PREFS = "znayka_family_usage";
    private static final String KEY_DAY = "usage_day";
    private static final String KEY_MILLIS = "usage_millis";
    private static final String KEY_LIMIT = "daily_limit_minutes";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Activity activeActivity;
    private long sessionStartedAt;
    private boolean limitDialogShown;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (activeActivity == null || sessionStartedAt == 0L) return;
            persistUsage();
            enforceLimit();
            if (activeActivity != null) handler.postDelayed(this, 15000L);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(this);
    }

    public static void setDailyLimit(Context context, int minutes) {
        int safeMinutes = Math.max(0, Math.min(1440, minutes));
        context.getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putInt(KEY_LIMIT, safeMinutes).apply();
        if (context.getApplicationContext() instanceof FamilyUsageMonitor) {
            FamilyUsageMonitor monitor = (FamilyUsageMonitor) context.getApplicationContext();
            monitor.enforceLimit();
        }
    }

    private SharedPreferences usagePrefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    private long storedUsage() {
        SharedPreferences p = usagePrefs();
        String day = today();
        if (!day.equals(p.getString(KEY_DAY, ""))) {
            p.edit().putString(KEY_DAY, day).putLong(KEY_MILLIS, 0L).apply();
            return 0L;
        }
        return Math.max(0L, p.getLong(KEY_MILLIS, 0L));
    }

    private long currentUsage() {
        long elapsed = sessionStartedAt == 0L ? 0L : Math.max(0L, System.currentTimeMillis() - sessionStartedAt);
        return storedUsage() + elapsed;
    }

    private void persistUsage() {
        SharedPreferences p = usagePrefs();
        long total = currentUsage();
        p.edit().putString(KEY_DAY, today()).putLong(KEY_MILLIS, total).apply();
        if (sessionStartedAt != 0L) sessionStartedAt = System.currentTimeMillis();
    }

    private void enforceLimit() {
        if (activeActivity == null || activeActivity.isFinishing()) return;
        int limitMinutes = usagePrefs().getInt(KEY_LIMIT, 0);
        if (limitMinutes <= 0 || currentUsage() < limitMinutes * 60000L || limitDialogShown) return;
        persistUsage();
        limitDialogShown = true;
        new AlertDialog.Builder(activeActivity)
            .setTitle("Время занятий на сегодня завершено")
            .setMessage("Родитель установил дневной лимит использования Знайки. Можно продолжить завтра.")
            .setCancelable(false)
            .setPositiveButton("Закрыть приложение", (dialog, which) -> activeActivity.finishAffinity())
            .show();
    }

    @Override public void onActivityResumed(Activity activity) {
        activeActivity = activity;
        if (sessionStartedAt == 0L) sessionStartedAt = System.currentTimeMillis();
        enforceLimit();
        handler.removeCallbacks(ticker);
        handler.postDelayed(ticker, 15000L);
    }

    @Override public void onActivityPaused(Activity activity) {
        if (activeActivity == activity) {
            persistUsage();
            sessionStartedAt = 0L;
            activeActivity = null;
            handler.removeCallbacks(ticker);
            limitDialogShown = false;
        }
    }

    @Override public void onActivityCreated(Activity activity, android.os.Bundle state) {}
    @Override public void onActivityStarted(Activity activity) {}
    @Override public void onActivityStopped(Activity activity) {}
    @Override public void onActivitySaveInstanceState(Activity activity, android.os.Bundle state) {}
    @Override public void onActivityDestroyed(Activity activity) {}
}
