package com.mohammedaqeel.sarfit;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class ProfileActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_PICK_PHOTO = 601;
    private static final int REQUEST_CODE_BACKUP_EXPORT = 602;
    private static final int REQUEST_CODE_BACKUP_IMPORT = 603;

    private ObjectAnimator pulseAnimator;
    private String username;
    private TextView tvProfileAvatar;
    private ImageView ivProfilePicture;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        username = getIntent().getStringExtra("username");
        if (username == null || username.trim().isEmpty()) {
            username = "Athlete";
        }

        TextView tvName = findViewById(R.id.tvProfileName);
        tvProfileAvatar = findViewById(R.id.tvProfileAvatar);
        ivProfilePicture = findViewById(R.id.ivProfilePicture);
        tvName.setText(username);
        tvProfileAvatar.setText(username.substring(0, 1).toUpperCase());

        // circular clip for the picked photo
        ivProfilePicture.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        ivProfilePicture.setClipToOutline(true);

        loadProfilePicture();

        pulseAnimator = ObjectAnimator.ofFloat(tvProfileAvatar, "scaleX", 1f, 1.08f, 1f);
        ObjectAnimator pulseY = ObjectAnimator.ofFloat(tvProfileAvatar, "scaleY", 1f, 1.08f, 1f);
        pulseAnimator.setDuration(1400);
        pulseY.setDuration(1400);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseY.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setInterpolator(new LinearInterpolator());
        pulseY.setInterpolator(new LinearInterpolator());
        pulseAnimator.start();
        pulseY.start();

        // Feature 4: tap the avatar (or "Change photo") to set a profile picture.
        View.OnClickListener pickPhotoListener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("image/*");
                startActivityForResult(intent, REQUEST_CODE_PICK_PHOTO);
            }
        };
        findViewById(R.id.tvChangePhoto).setOnClickListener(pickPhotoListener);
        findViewById(R.id.tvEditPictureBadge).setOnClickListener(pickPhotoListener);
        tvProfileAvatar.setOnClickListener(pickPhotoListener);
        ivProfilePicture.setOnClickListener(pickPhotoListener);

        // Feature 6: streak + workout day stats
        StreakManager.Stats stats = StreakManager.getStats(this, username);
        TextView tvStatStreak = findViewById(R.id.tvStatStreak);
        TextView tvStatWorkoutDays = findViewById(R.id.tvStatWorkoutDays);
        TextView tvStatBest = findViewById(R.id.tvStatBest);
        tvStatStreak.setText(String.valueOf(stats.currentStreak));
        tvStatWorkoutDays.setText(String.valueOf(stats.workoutDays));
        tvStatBest.setText("Best streak: " + stats.bestStreak + " days");

        // Feature 5: manual backup / restore (guaranteed path via Storage Access Framework)
        findViewById(R.id.tvBackupData).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                intent.putExtra(Intent.EXTRA_TITLE, "sarfit_backup.json");
                startActivityForResult(intent, REQUEST_CODE_BACKUP_EXPORT);
            }
        });
        findViewById(R.id.tvRestoreData).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                startActivityForResult(intent, REQUEST_CODE_BACKUP_IMPORT);
            }
        });

        TextView tvLogout = findViewById(R.id.tvLogout);
        tvLogout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getSharedPreferences(LoginActivity.PREFS_SESSION, MODE_PRIVATE).edit().clear().apply();
                startActivity(new Intent(ProfileActivity.this, LoginActivity.class));
                finish();
            }
        });

        Fonts.apply(this, findViewById(android.R.id.content));
    }

    private void loadProfilePicture() {
        Bitmap bmp = ProfileStore.loadPicture(this, username);
        if (bmp != null) {
            ivProfilePicture.setImageBitmap(bmp);
            ivProfilePicture.setVisibility(View.VISIBLE);
            tvProfileAvatar.setVisibility(View.GONE);
        } else {
            ivProfilePicture.setVisibility(View.GONE);
            tvProfileAvatar.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQUEST_CODE_PICK_PHOTO) {
            boolean ok = ProfileStore.savePictureFromUri(this, username, uri);
            if (ok) {
                loadProfilePicture();
                BackupManager.autoBackup(getApplicationContext()); // keep backup in sync with new photo
            }
        } else if (requestCode == REQUEST_CODE_BACKUP_EXPORT) {
            BackupManager.exportToUri(this, uri);
        } else if (requestCode == REQUEST_CODE_BACKUP_IMPORT) {
            BackupManager.importFromUri(this, uri);
            // refresh stats/avatar shown on screen after a restore
            recreate();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (pulseAnimator != null) pulseAnimator.cancel();
    }
}
