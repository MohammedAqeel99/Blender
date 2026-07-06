package com.mohammedaqeel.sarfit;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Keeps two simple, motivating stats per account:
 *  - "streak"      -> consecutive calendar days the app has been opened
 *  - "workoutDays"  -> total number of (non-rest) workout days ever completed/opened
 * Both are tied to the logged-in username, so they follow the account, not the device.
 */
public class StreakManager {

    private static final String PREFS_PREFIX = "sarfit_streak_";
    private static final String KEY_LAST_OPEN_DATE = "last_open_date";
    private static final String KEY_CURRENT_STREAK = "current_streak";
    private static final String KEY_BEST_STREAK = "best_streak";
    private static final String KEY_WORKOUT_DAYS = "workout_days";
    private static final String KEY_LAST_WORKOUT_DATE = "last_workout_date";

    private static final SimpleDateFormat DAY_FORMAT = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    public static class Stats {
        public int currentStreak;
        public int bestStreak;
        public int workoutDays;
    }

    private static SharedPreferences prefs(Context context, String username) {
        String safeUser = username == null ? "guest" : username;
        return context.getSharedPreferences(PREFS_PREFIX + safeUser, Context.MODE_PRIVATE);
    }

    private static String today() {
        return DAY_FORMAT.format(new Date());
    }

    private static long daysBetween(String isoA, String isoB) {
        try {
            Date a = DAY_FORMAT.parse(isoA);
            Date b = DAY_FORMAT.parse(isoB);
            long diffMs = b.getTime() - a.getTime();
            return Math.round(diffMs / 86400000.0);
        } catch (Exception e) {
            return Long.MAX_VALUE;
        }
    }

    /** Call once when the app is opened (e.g. MainActivity onCreate) after a user is known. */
    public static Stats recordAppOpen(Context context, String username) {
        SharedPreferences p = prefs(context, username);
        String today = today();
        String lastOpen = p.getString(KEY_LAST_OPEN_DATE, null);
        int streak = p.getInt(KEY_CURRENT_STREAK, 0);
        int best = p.getInt(KEY_BEST_STREAK, 0);

        if (lastOpen == null) {
            streak = 1;
        } else if (lastOpen.equals(today)) {
            // already counted today, no change
        } else {
            long gap = daysBetween(lastOpen, today);
            if (gap == 1) {
                streak = streak + 1;
            } else if (gap > 1) {
                streak = 1;
            }
        }
        if (streak > best) best = streak;

        p.edit()
                .putString(KEY_LAST_OPEN_DATE, today)
                .putInt(KEY_CURRENT_STREAK, streak)
                .putInt(KEY_BEST_STREAK, best)
                .apply();

        return getStats(context, username);
    }

    /** Call when the user opens/completes a real workout day (not a rest day). Counts one per calendar day. */
    public static void recordWorkoutDay(Context context, String username) {
        SharedPreferences p = prefs(context, username);
        String today = today();
        String lastWorkout = p.getString(KEY_LAST_WORKOUT_DATE, null);
        if (today.equals(lastWorkout)) return; // already logged today

        int count = p.getInt(KEY_WORKOUT_DAYS, 0) + 1;
        p.edit()
                .putString(KEY_LAST_WORKOUT_DATE, today)
                .putInt(KEY_WORKOUT_DAYS, count)
                .apply();
    }

    public static Stats getStats(Context context, String username) {
        SharedPreferences p = prefs(context, username);
        Stats s = new Stats();
        s.currentStreak = p.getInt(KEY_CURRENT_STREAK, 0);
        s.bestStreak = p.getInt(KEY_BEST_STREAK, 0);
        s.workoutDays = p.getInt(KEY_WORKOUT_DAYS, 0);
        return s;
    }
}
