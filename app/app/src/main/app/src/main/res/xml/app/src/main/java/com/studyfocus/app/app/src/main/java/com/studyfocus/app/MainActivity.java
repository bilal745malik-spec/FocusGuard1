package com.studyfocus.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private TextView statusText, timerText, todayStatsText;
    private Button startStopBtn;
    private CountDownTimer countDownTimer;
    private int selectedMinutes = 50;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("FocusGuardPrefs", MODE_PRIVATE);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#0F172A"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(36), dp(20), dp(36));
        scrollView.addView(root);

        // Header
        TextView title = new TextView(this);
        title.setText("FocusGuard");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Study Timer & Reels/App Blocker");
        subtitle.setTextColor(Color.parseColor("#94A3B8"));
        subtitle.setTextSize(14);
        subtitle.setPadding(0, dp(4), 0, dp(20));
        root.addView(subtitle);

        // 1. Permission Status Card
        LinearLayout permCard = createCard();
        statusText = new TextView(this);
        statusText.setTextSize(15);
        statusText.setTypeface(null, Typeface.BOLD);
        permCard.addView(statusText);

        Button permBtn = createButton("Open Accessibility Settings", "#334155");
        permBtn.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            Toast.makeText(this, "List mein 'FocusGuard Study Blocker' ko ON karein", Toast.LENGTH_LONG).show();
        });
        LinearLayout.LayoutParams permBtnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        permBtnParams.topMargin = dp(12);
        permCard.addView(permBtn, permBtnParams);
        root.addView(permCard);

        // 2. Focus Timer Card
        LinearLayout timerCard = createCard();
        timerCard.setGravity(Gravity.CENTER_HORIZONTAL);

        todayStatsText = new TextView(this);
        todayStatsText.setTextColor(Color.parseColor("#38BDF8"));
        todayStatsText.setTextSize(14);
        todayStatsText.setTypeface(null, Typeface.BOLD);
        timerCard.addView(todayStatsText);

        timerText = new TextView(this);
        timerText.setText("50:00");
        timerText.setTextColor(Color.WHITE);
        timerText.setTextSize(54);
        timerText.setTypeface(null, Typeface.BOLD);
        timerText.setPadding(0, dp(12), 0, dp(16));
        timerCard.addView(timerText);

        // Preset Buttons Row
        LinearLayout presetsRow = new LinearLayout(this);
        presetsRow.setOrientation(LinearLayout.HORIZONTAL);
        presetsRow.setGravity(Gravity.CENTER);

        int[] presets = {25, 50, 90};
        for (int mins : presets) {
            Button b = createButton(mins + " min", "#334155");
            b.setOnClickListener(v -> {
                if (!isFocusActive()) {
                    selectedMinutes = mins;
                    timerText.setText(String.format(Locale.US, "%02d:00", mins));
                } else {
                    Toast.makeText(this, "Pehle current timer rokein", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
            lp.setMargins(dp(4), 0, dp(4), 0);
            presetsRow.addView(b, lp);
        }
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowParams.bottomMargin = dp(16);
        timerCard.addView(presetsRow, rowParams);

        startStopBtn = createButton("Start Focus Session", "#F97316");
        startStopBtn.setOnClickListener(v -> {
            if (isFocusActive()) {
                stopFocusSession();
            } else {
                startFocusSession(selectedMinutes);
            }
        });
        timerCard.addView(startStopBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(timerCard);

        // 3. Blocker Controls Card
        LinearLayout controlsCard = createCard();
        TextView ctrlTitle = new TextView(this);
        ctrlTitle.setText("Blocker Controls");
        ctrlTitle.setTextColor(Color.WHITE);
        ctrlTitle.setTextSize(18);
        ctrlTitle.setTypeface(null, Typeface.BOLD);
        ctrlTitle.setPadding(0, 0, 0, dp(10));
        controlsCard.addView(ctrlTitle);

        controlsCard.addView(createToggle("Block Reels & Shorts (24/7)", "block_reels", true));
        controlsCard.addView(createToggle("Block Instagram (during Focus)", "block_insta", true));
        controlsCard.addView(createToggle("Block Snapchat & Facebook (Focus)", "block_social", true));
        controlsCard.addView(createToggle("Block Games (during Focus)", "block_games", true));
        controlsCard.addView(createToggle("Block Full YouTube (during Focus)", "block_youtube", false));
        root.addView(controlsCard);

        setContentView(scrollView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionStatus();
        updateTodayStats();
        restoreTimerIfRunning();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
    }

    private void updatePermissionStatus() {
        if (isAccessibilityEnabled()) {
            statusText.setText("Blocker Status: ACTIVE (ON)");
            statusText.setTextColor(Color.parseColor("#22C55E"));
        } else {
            statusText.setText("Blocker Status: OFF (Permission Required)");
            statusText.setTextColor(Color.parseColor("#EF4444"));
        }
    }

    private boolean isAccessibilityEnabled() {
        String enabled = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled != null && enabled.contains(getPackageName());
    }

    private boolean isFocusActive() {
        boolean active = prefs.getBoolean("focus_active", false);
        long endTime = prefs.getLong("focus_end_time", 0);
        return active && System.currentTimeMillis() < endTime;
    }

    private void startFocusSession(int minutes) {
        long durationMs = minutes * 60L * 1000L;
        long endTime = System.currentTimeMillis() + durationMs;
        prefs.edit()
                .putBoolean("focus_active", true)
                .putLong("focus_end_time", endTime)
                .putInt("current_session_mins", minutes)
                .apply();
        runCountdown(durationMs);
        Toast.makeText(this, "Focus Mode Shuru! " + minutes + " min", Toast.LENGTH_SHORT).show();
    }

    private void stopFocusSession() {
        if (countDownTimer != null) countDownTimer.cancel();
        prefs.edit().putBoolean("focus_active", false).putLong("focus_end_time", 0).apply();
        timerText.setText(String.format(Locale.US, "%02d:00", selectedMinutes));
        startStopBtn.setText("Start Focus Session");
        setBtnColor(startStopBtn, "#F97316");
    }

    private void restoreTimerIfRunning() {
        if (isFocusActive()) {
            long remaining = prefs.getLong("focus_end_time", 0) - System.currentTimeMillis();
            runCountdown(remaining);
        } else {
            startStopBtn.setText("Start Focus Session");
            setBtnColor(startStopBtn, "#F97316");
        }
    }

    private void runCountdown(long millis) {
        if (countDownTimer != null) countDownTimer.cancel();
        startStopBtn.setText("Stop Focus Session");
        setBtnColor(startStopBtn, "#EF4444");

        countDownTimer = new CountDownTimer(millis, 1000) {
            @Override
            public void onTick(long msLeft) {
                long mins = (msLeft / 1000) / 60;
                long secs = (msLeft / 1000) % 60;
                timerText.setText(String.format(Locale.US, "%02d:%02d", mins, secs));
            }

            @Override
            public void onFinish() {
                int completed = prefs.getInt("current_session_mins", 50);
                addTodayMinutes(completed);
                stopFocusSession();
                updateTodayStats();
                Toast.makeText(MainActivity.this, "Shabaash! Session complete ho gaya!", Toast.LENGTH_LONG).show();
            }
        }.start();
    }

    private void addTodayMinutes(int mins) {
        String key = "study_" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        int current = prefs.getInt(key, 0);
        prefs.edit().putInt(key, current + mins).apply();
    }

    private void updateTodayStats() {
        String key = "study_" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        int total = prefs.getInt(key, 0);
        int hrs = total / 60;
        int remMins = total % 60;
        todayStatsText.setText("Aaj ki Padhai: " + hrs + "h " + remMins + "m");
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#1E293B"));
        bg.setCornerRadius(dp(16));
        card.setBackground(bg);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(16);
        card.setLayoutParams(params);
        return card;
    }

    private Button createButton(String text, String hexColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.WHITE);
        btn.setAllCaps(false);
        btn.setTextSize(15);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setPadding(dp(12), dp(12), dp(12), dp(12));
        setBtnColor(btn, hexColor);
        return btn;
    }

    private void setBtnColor(Button btn, String hexColor) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(hexColor));
        bg.setCornerRadius(dp(12));
        btn.setBackground(bg);
    }

    private View createToggle(String label, String prefKey, boolean defaultVal) {
        Switch sw = new Switch(this);
        sw.setText(label);
        sw.setTextColor(Color.parseColor("#E2E8F0"));
        sw.setTextSize(15);
        sw.setPadding(0, dp(10), 0, dp(10));
        sw.setChecked(prefs.getBoolean(prefKey, defaultVal));
        sw.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean(prefKey, isChecked).apply());
        return sw;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
