package com.mohammedaqeel.sarfit;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Feature 5: "save my login so it survives clearing app data / uninstalling".
 *
 * How it works:
 *  1. AUTOMATIC: every time accounts/streaks change, we silently write a JSON snapshot into the
 *     device's public Downloads collection via MediaStore. That collection is *not* deleted when
 *     the app is uninstalled, and because Android tracks file ownership by package name (which
 *     stays the same on reinstall), SARFIT can find and read that file again after a fresh install
 *     without asking for any extra permission.
 *  2. MANUAL (guaranteed): the "Backup my data" / "Restore backup" buttons on the You page use the
 *     Storage Access Framework so the user can explicitly save/load the file anywhere they want
 *     (e.g. a folder in their Files app, Drive, etc.) — this always works, on every Android version.
 *
 * Note: Android's own Auto Backup (already enabled via android:allowBackup="true") also backs this
 * SharedPreferences data up to the user's Google account automatically in the background.
 */
public class BackupManager {

    private static final String BACKUP_DISPLAY_NAME = "sarfit_backup.json";

    // ---------- building / reading the JSON snapshot ----------

    private static JSONObject buildSnapshot(Context context) {
        JSONObject root = new JSONObject();
        try {
            SharedPreferences users = context.getSharedPreferences(LoginActivity.PREFS_USERS, Context.MODE_PRIVATE);
            JSONObject usersJson = new JSONObject();
            for (String user : users.getAll().keySet()) {
                Object pass = users.getAll().get(user);
                usersJson.put(user, String.valueOf(pass));
            }
            root.put("users", usersJson);

            JSONArray accountsJson = new JSONArray();
            for (String user : users.getAll().keySet()) {
                JSONObject acct = new JSONObject();
                acct.put("username", user);
                StreakManager.Stats stats = StreakManager.getStats(context, user);
                acct.put("currentStreak", stats.currentStreak);
                acct.put("bestStreak", stats.bestStreak);
                acct.put("workoutDays", stats.workoutDays);
                String pic = ProfileStore.toBase64(context, user);
                if (pic != null) acct.put("profilePicBase64", pic);
                accountsJson.put(acct);
            }
            root.put("accounts", accountsJson);
            root.put("savedAt", System.currentTimeMillis());
        } catch (JSONException e) {
            // ignore, best-effort backup
        }
        return root;
    }

    private static void restoreSnapshot(Context context, JSONObject root) {
        try {
            SharedPreferences.Editor usersEditor = context
                    .getSharedPreferences(LoginActivity.PREFS_USERS, Context.MODE_PRIVATE).edit();
            JSONObject usersJson = root.optJSONObject("users");
            if (usersJson != null) {
                java.util.Iterator<String> keys = usersJson.keys();
                while (keys.hasNext()) {
                    String user = keys.next();
                    usersEditor.putString(user, usersJson.getString(user));
                }
            }
            usersEditor.apply();

            JSONArray accounts = root.optJSONArray("accounts");
            if (accounts != null) {
                for (int i = 0; i < accounts.length(); i++) {
                    JSONObject acct = accounts.getJSONObject(i);
                    String user = acct.optString("username", null);
                    if (user == null) continue;

                    SharedPreferences.Editor streakEditor = context
                            .getSharedPreferences("sarfit_streak_" + user, Context.MODE_PRIVATE).edit();
                    streakEditor.putInt("current_streak", acct.optInt("currentStreak", 0));
                    streakEditor.putInt("best_streak", acct.optInt("bestStreak", 0));
                    streakEditor.putInt("workout_days", acct.optInt("workoutDays", 0));
                    streakEditor.apply();

                    String pic = acct.optString("profilePicBase64", null);
                    if (pic != null && pic.length() > 0) {
                        ProfileStore.savePictureFromBase64(context, user, pic);
                    }
                }
            }
        } catch (JSONException e) {
            // ignore, best-effort restore
        }
    }

    // ---------- automatic silent backup/restore via MediaStore (survives uninstall) ----------

    /** Call after signup, login, streak updates, or profile picture changes. Silent, best-effort. */
    public static void autoBackup(final Context context) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String json = buildSnapshot(context).toString();

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ContentResolver resolver = context.getContentResolver();
                        Uri existing = findExistingBackupUri(context);
                        Uri target;
                        if (existing != null) {
                            target = existing;
                        } else {
                            ContentValues values = new ContentValues();
                            values.put(MediaStore.MediaColumns.DISPLAY_NAME, BACKUP_DISPLAY_NAME);
                            values.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
                            values.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/SARFIT");
                            target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                        }
                        if (target == null) return;
                        OutputStream os = resolver.openOutputStream(target, "wt");
                        if (os != null) {
                            os.write(json.getBytes(StandardCharsets.UTF_8));
                            os.close();
                        }
                    } else {
                        // Pre-Android 10: fall back to a classic public Downloads file.
                        // Best-effort — if the device denies the write (no storage permission),
                        // we simply skip it silently; the manual SAF backup on the You page still works.
                        java.io.File dir = android.os.Environment.getExternalStoragePublicDirectory(
                                android.os.Environment.DIRECTORY_DOWNLOADS);
                        java.io.File sarfitDir = new java.io.File(dir, "SARFIT");
                        if (!sarfitDir.exists()) sarfitDir.mkdirs();
                        java.io.File out = new java.io.File(sarfitDir, BACKUP_DISPLAY_NAME);
                        java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                        fos.write(json.getBytes(StandardCharsets.UTF_8));
                        fos.close();
                    }
                } catch (Exception e) {
                    // best-effort only; manual export via SAF is the guaranteed path
                }
            }
        }).start();
    }

    private static Uri findExistingBackupUri(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null;
        try {
            ContentResolver resolver = context.getContentResolver();
            String[] projection = {MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME};
            String selection = MediaStore.MediaColumns.DISPLAY_NAME + "=?";
            String[] args = {BACKUP_DISPLAY_NAME};
            android.database.Cursor cursor = resolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, projection, selection, args, null);
            if (cursor != null) {
                try {
                    if (cursor.moveToFirst()) {
                        long id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID));
                        return Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, String.valueOf(id));
                    }
                } finally {
                    cursor.close();
                }
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }

    /**
     * Tries to silently pull back a previously saved snapshot (e.g. right after a fresh install)
     * if there is no local account data yet. Returns true if it restored something.
     */
    public static boolean tryAutoRestore(Context context) {
        SharedPreferences users = context.getSharedPreferences(LoginActivity.PREFS_USERS, Context.MODE_PRIVATE);
        if (!users.getAll().isEmpty()) return false; // local data already present, nothing to do

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Uri uri = findExistingBackupUri(context);
                if (uri == null) return false;
                String json = readUri(context, uri);
                if (json == null) return false;
                restoreSnapshot(context, new JSONObject(json));
                return true;
            } else {
                java.io.File dir = android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_DOWNLOADS);
                java.io.File in = new java.io.File(new java.io.File(dir, "SARFIT"), BACKUP_DISPLAY_NAME);
                if (!in.exists()) return false;
                java.io.FileInputStream fis = new java.io.FileInputStream(in);
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = fis.read(buf)) != -1) baos.write(buf, 0, n);
                fis.close();
                restoreSnapshot(context, new JSONObject(baos.toString("UTF-8")));
                return true;
            }
        } catch (Exception e) {
            return false;
        }
    }

    // ---------- manual, guaranteed export/import via Storage Access Framework ----------

    public static void exportToUri(Context context, Uri uri) {
        try {
            String json = buildSnapshot(context).toString();
            OutputStream os = context.getContentResolver().openOutputStream(uri, "wt");
            if (os != null) {
                os.write(json.getBytes(StandardCharsets.UTF_8));
                os.close();
                Toast.makeText(context, "Backup saved", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(context, "Couldn't save backup", Toast.LENGTH_SHORT).show();
        }
    }

    public static void importFromUri(Context context, Uri uri) {
        try {
            String json = readUri(context, uri);
            if (json == null) {
                Toast.makeText(context, "Couldn't read that file", Toast.LENGTH_SHORT).show();
                return;
            }
            restoreSnapshot(context, new JSONObject(json));
            Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(context, "That file isn't a valid SARFIT backup", Toast.LENGTH_SHORT).show();
        }
    }

    private static String readUri(Context context, Uri uri) {
        try {
            InputStream is = context.getContentResolver().openInputStream(uri);
            if (is == null) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();
            is.close();
            return sb.toString();
        } catch (IOException e) {
            return null;
        }
    }
}
