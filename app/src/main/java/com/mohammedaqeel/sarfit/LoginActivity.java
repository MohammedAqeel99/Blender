package com.mohammedaqeel.sarfit;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    public static final String PREFS_USERS = "sarfit_users";
    public static final String PREFS_SESSION = "sarfit_session";
    private static final int REQUEST_CODE_RESTORE_BACKUP = 501;

    private EditText etUsername, etPassword;
    private TextView tvError;
    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Feature 5: if this is a fresh install / cleared data, silently try to pull back a
        // previously saved account snapshot before anything else happens.
        BackupManager.tryAutoRestore(this);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        tvError = findViewById(R.id.tvError);
        Button btnLogin = findViewById(R.id.btnLogin);
        TextView tvGoSignup = findViewById(R.id.tvGoSignup);
        TextView tvRestoreBackup = findViewById(R.id.tvRestoreBackup);
        final TextView tvToggle = findViewById(R.id.tvTogglePassword);

        TextView tvAppName = findViewById(R.id.tvAppName);
        ObjectAnimator pulseX = ObjectAnimator.ofFloat(tvAppName, "scaleX", 1f, 1.05f, 1f);
        ObjectAnimator pulseY = ObjectAnimator.ofFloat(tvAppName, "scaleY", 1f, 1.05f, 1f);
        pulseX.setDuration(1600);
        pulseY.setDuration(1600);
        pulseX.setRepeatCount(ValueAnimator.INFINITE);
        pulseY.setRepeatCount(ValueAnimator.INFINITE);
        pulseX.setInterpolator(new LinearInterpolator());
        pulseY.setInterpolator(new LinearInterpolator());
        pulseX.start();
        pulseY.start();

        // Auto-login if a session already exists
        SharedPreferences session = getSharedPreferences(PREFS_SESSION, MODE_PRIVATE);
        String loggedInUser = session.getString("current_user", null);
        if (loggedInUser != null) {
            goToMain(loggedInUser);
            return;
        }

        // Feature 6: eye icon toggles password visibility (tap again to hide).
        tvToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                passwordVisible = !passwordVisible;
                int cursor = etPassword.getSelectionStart();
                if (passwordVisible) {
                    etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                    tvToggle.setText("\uD83D\uDD75");
                    tvToggle.setContentDescription("Hide password");
                } else {
                    etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                    tvToggle.setText("\uD83D\uDC41");
                    tvToggle.setContentDescription("Show password");
                }
                if (cursor >= 0) etPassword.setSelection(cursor);
            }
        });

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });

        tvGoSignup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, SignupActivity.class));
            }
        });

        tvRestoreBackup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("application/json");
                try {
                    startActivityForResult(intent, REQUEST_CODE_RESTORE_BACKUP);
                } catch (Exception e) {
                    Toast.makeText(LoginActivity.this, "No file picker available", Toast.LENGTH_SHORT).show();
                }
            }
        });

        Fonts.apply(this, findViewById(android.R.id.content));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_RESTORE_BACKUP && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                BackupManager.importFromUri(this, uri);
            }
        }
    }

    private void attemptLogin() {
        String user = etUsername.getText().toString().trim();
        String pass = etPassword.getText().toString();

        if (TextUtils.isEmpty(user) || TextUtils.isEmpty(pass)) {
            tvError.setText("Please enter username and password.");
            return;
        }

        SharedPreferences users = getSharedPreferences(PREFS_USERS, MODE_PRIVATE);
        String storedPass = users.getString(user, null);

        if (storedPass == null) {
            tvError.setText("No account found. Please sign up first.");
            return;
        }

        if (!storedPass.equals(pass)) {
            tvError.setText("Incorrect password.");
            return;
        }

        tvError.setText("");
        getSharedPreferences(PREFS_SESSION, MODE_PRIVATE)
                .edit()
                .putString("current_user", user)
                .apply();

        // Feature 5: refresh the backup snapshot on every successful login.
        BackupManager.autoBackup(getApplicationContext());

        goToMain(user);
    }

    private void goToMain(String username) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("username", username);
        startActivity(intent);
        finish();
    }
}
