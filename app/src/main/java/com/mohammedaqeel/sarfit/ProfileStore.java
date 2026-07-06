package com.mohammedaqeel.sarfit;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Stores each account's profile photo as a small JPEG under this app's private storage. */
public class ProfileStore {

    private static File fileFor(Context context, String username) {
        String safeUser = username == null ? "guest" : username.replaceAll("[^a-zA-Z0-9_.-]", "_");
        File dir = new File(context.getFilesDir(), "profile_pics");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, safeUser + ".jpg");
    }

    /** Copies the picked image (from a content Uri) into our private storage, downscaled. */
    public static boolean savePictureFromUri(Context context, String username, Uri uri) {
        try {
            InputStream in = context.getContentResolver().openInputStream(uri);
            Bitmap original = BitmapFactory.decodeStream(in);
            if (in != null) in.close();
            if (original == null) return false;

            Bitmap scaled = scaleDown(original, 512);
            File out = fileFor(context, username);
            FileOutputStream fos = new FileOutputStream(out);
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos);
            fos.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean savePictureFromBase64(Context context, String username, String base64) {
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            File out = fileFor(context, username);
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(bytes);
            fos.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static Bitmap loadPicture(Context context, String username) {
        File f = fileFor(context, username);
        if (!f.exists()) return null;
        return BitmapFactory.decodeFile(f.getAbsolutePath());
    }

    public static boolean hasPicture(Context context, String username) {
        return fileFor(context, username).exists();
    }

    /** Base64-encodes the stored picture so it can travel inside a JSON backup file. */
    public static String toBase64(Context context, String username) {
        try {
            File f = fileFor(context, username);
            if (!f.exists()) return null;
            java.io.FileInputStream fis = new java.io.FileInputStream(f);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) != -1) baos.write(buf, 0, n);
            fis.close();
            return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private static Bitmap scaleDown(Bitmap bitmap, int maxDim) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= maxDim && height <= maxDim) return bitmap;
        float ratio = Math.min((float) maxDim / width, (float) maxDim / height);
        int newWidth = Math.round(width * ratio);
        int newHeight = Math.round(height * ratio);
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
    }
}
