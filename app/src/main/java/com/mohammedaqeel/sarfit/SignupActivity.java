package com.mohammedaqeel.sarfit;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SignupActivity extends AppCompatActivity {

    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        final EditText etUser = findViewById(R.id.etNewUsername);
        final EditText etPass = findViewById(R.id.etNewPassword);
        final TextView tvError = findViewById(R.id.tvSignupError);
        final TextView tvToggle = findViewById(R.id.tvToggleNewPassword);
        Button btnSignup = findViewById(R.id.btnSignup);

        tvToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                passwordVisible = !passwordVisible;
                if (passwordVisible) {
                    etPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                    tvToggle.setText("\uD83D\uDD75");
                } else {
                    etPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                    tvToggle.setText("\uD83D\uDC41");
                }
                etPass.setSelection(etPass.getText().length());
            }
        });

        btnSignup.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String user = etUser.getText().toString().trim();
                String pass = etPass.getText().toString();

                if (TextUtils.isEmpty(user) || TextUtils.isEmpty(pass)) {
                    tvError.setText("Please fill in both fields.");
                    return;
                }
                if (pass.length() < 4) {
                    tvError.setText("Password must be at least 4 characters.");
                    return;
                }

                SharedPreferences users = getSharedPreferences(LoginActivity.PREFS_USERS, MODE_PRIVATE);
                if (users.contains(user)) {
                    tvError.setText("Username already taken.");
                    return;
                }

                users.edit().putString(user, pass).apply();
                tvError.setText("");

                // Feature 5: keep a backup snapshot so this account survives cleared data / reinstall.
                BackupManager.autoBackup(getApplicationContext());

                finish(); // back to Login to sign in
            }
        });

        Fonts.apply(this, findViewById(android.R.id.content));
    }
}
