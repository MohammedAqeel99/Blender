package com.mohammedaqeel.sarfit;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.TranslateAnimation;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private String username;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        username = getIntent().getStringExtra("username");
        TextView tvWelcome = findViewById(R.id.tvWelcome);
        // Feature 7: no developer credit on the main workout page.
        tvWelcome.setText("Welcome back, " + (username != null ? username : "Athlete"));

        // Feature 6: streak tracking — counts this as today's app open.
        StreakManager.Stats stats = StreakManager.recordAppOpen(this, username);
        TextView tvStreak = findViewById(R.id.tvStreakBadge);
        if (tvStreak != null) {
            tvStreak.setText("\uD83D\uDD25 " + stats.currentStreak + " day streak");
        }

        TextView tvYou = findViewById(R.id.tvYouButton);
        tvYou.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                intent.putExtra("username", username);
                startActivity(intent);
            }
        });

        LinearLayout container = findViewById(R.id.dayListContainer);
        List<WorkoutDay> days = WorkoutData.getSchedule();

        for (int idx = 0; idx < days.size(); idx++) {
            View card = buildDayCard(days.get(idx), idx);
            container.addView(card);
            animateCardIn(card, idx);
        }

        Fonts.apply(this, findViewById(android.R.id.content));
    }

    private void animateCardIn(View view, int index) {
        AnimationSet set = new AnimationSet(true);
        TranslateAnimation translate = new TranslateAnimation(
                Animation.RELATIVE_TO_SELF, 0f, Animation.RELATIVE_TO_SELF, 0f,
                Animation.RELATIVE_TO_SELF, 0.25f, Animation.RELATIVE_TO_SELF, 0f);
        AlphaAnimation alpha = new AlphaAnimation(0f, 1f);
        set.addAnimation(translate);
        set.addAnimation(alpha);
        set.setDuration(320);
        set.setStartOffset(index * 60L);
        view.startAnimation(set);
    }

    private View buildDayCard(final WorkoutDay day, final int index) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 14);
        card.setLayoutParams(lp);
        card.setPadding(24, 22, 24, 22);
        card.setBackgroundResource(day.isRest ? R.drawable.bg_gradient_card_rest : R.drawable.bg_gradient_card);
        card.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvDay = new TextView(this);
        tvDay.setText(day.dayName);
        tvDay.setTextColor(Color.WHITE);
        tvDay.setTextSize(19);
        tvDay.setTypeface(Fonts.bold(this), android.graphics.Typeface.BOLD);
        card.addView(tvDay);

        TextView tvFocus = new TextView(this);
        tvFocus.setText(day.focus);
        tvFocus.setTextColor(Color.parseColor(day.isRest ? "#777777" : accentFor(day.bodyHighlight)));
        tvFocus.setTextSize(14);
        tvFocus.setTypeface(Fonts.medium(this));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = 4;
        tvFocus.setLayoutParams(flp);
        card.addView(tvFocus);

        if (!day.isRest) {
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent intent = new Intent(MainActivity.this, DayDetailActivity.class);
                    intent.putExtra("dayIndex", index);
                    intent.putExtra("username", username);
                    startActivity(intent);
                }
            });
        }

        return card;
    }

    private String accentFor(String group) {
        switch (group) {
            case "chest_delts": return "#39FF14";
            case "back_rear_delts": return "#00F0FF";
            case "arms_legs_core": return "#FF2E9F";
            case "cardio": return "#FFD700";
            default: return "#777777";
        }
    }
}
