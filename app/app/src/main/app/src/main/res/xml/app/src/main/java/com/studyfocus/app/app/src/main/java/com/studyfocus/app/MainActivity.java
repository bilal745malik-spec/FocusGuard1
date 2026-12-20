package com.studyfocus.app;

import android.app.Activity;
import android.app.AlertDialog;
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
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private TextView statusText, timerText, todayStatsText;
    private Button startStopBtn;
    private CountDownTimer countDownTimer;
    private int selectedMinutes = 50;

    private ScrollView mainScrollView;
    private LinearLayout studyYouTubeContainer;
    private LinearLayout channelChipsRow;
    private WebView studyWebView;

    private static final String[] AD_PATTERNS = {
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google", "/pagead/", "/api/stats/ads", "/ptracking",
            "/get_midroll_info", "youtube.com/youtubei/v1/log_event", "ad_break"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("FocusGuardPrefs", MODE_PRIVATE);

        FrameLayout outerRoot = new FrameLayout(this);
        outerRoot.setBackgroundColor(Color.parseColor("#0F172A"));

        // ================= MAIN DASHBOARD =================
        mainScrollView = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(36), dp(20), dp(36));
        mainScrollView.addView(root);

        // Header
        TextView title = new TextView(this);
        title.setText("FocusGuard");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Study Timer, Blocker & Ad-Free Study YouTube");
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

        // 2. Study YouTube Card
        LinearLayout ytCard = createCard();
        TextView ytTitle = new TextView(this);
        ytTitle.setText("Study YouTube (Ad-Free)");
        ytTitle.setTextColor(Color.WHITE);
        ytTitle.setTextSize(18);
        ytTitle.setTypeface(null, Typeface.BOLD);
        ytCard.addView(ytTitle);

        TextView ytDesc = new TextView(this);
        ytDesc.setText("Sirf aapke padhai wale channels — bina Ads, Shorts aur faltu videos ke.");
        ytDesc.setTextColor(Color.parseColor("#94A3B8"));
        ytDesc.setTextSize(13);
        ytDesc.setPadding(0, dp(4), 0, dp(12));
        ytCard.addView(ytDesc);

        Button openStudyYtBtn = createButton("Open Study YouTube", "#DC2626");
        openStudyYtBtn.setOnClickListener(v -> openStudyYouTube());
        ytCard.addView(openStudyYtBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(ytCard);

        // 3. Focus Timer Card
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

        // 4. Blocker Controls Card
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
        controlsCard.addView(createToggle("Block Main YouTube App (Focus)", "block_youtube", true));
        root.addView(controlsCard);

        outerRoot.addView(mainScrollView);

        // ================= STUDY YOUTUBE OVERLAY =================
        studyYouTubeContainer = new LinearLayout(this);
        studyYouTubeContainer.setOrientation(LinearLayout.VERTICAL);
        studyYouTubeContainer.setBackgroundColor(Color.parseColor("#0F172A"));
        studyYouTubeContainer.setVisibility(View.GONE);

        // Top Bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Color.parseColor("#1E293B"));
        topBar.setPadding(dp(10), dp(12), dp(10), dp(12));

        Button closeYtBtn = createButton("← Back", "#334155");
        closeYtBtn.setOnClickListener(v -> closeStudyYouTube());
        topBar.addView(closeYtBtn);

        TextView ytHeader = new TextView(this);
        ytHeader.setText("  Study YouTube (Ad-Free)");
        ytHeader.setTextColor(Color.WHITE);
        ytHeader.setTextSize(15);
        ytHeader.setTypeface(null, Typeface.BOLD);
        ytHeader.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        topBar.addView(ytHeader);

        Button addChannelBtn = createButton("+ Add", "#16A34A");
        addChannelBtn.setOnClickListener(v -> showAddChannelDialog());
        topBar.addView(addChannelBtn);

        studyYouTubeContainer.addView(topBar);

        // Channel Chips Row
        HorizontalScrollView chipsScroll = new HorizontalScrollView(this);
        chipsScroll.setBackgroundColor(Color.parseColor("#0F172A"));
        chipsScroll.setPadding(dp(8), dp(8), dp(8), dp(8));
        channelChipsRow = new LinearLayout(this);
        channelChipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsScroll.addView(channelChipsRow);
        studyYouTubeContainer.addView(chipsScroll);

        // WebView with Ad Blocker
        studyWebView = new WebView(this);
        WebSettings ws = studyWebView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        studyWebView.setWebChromeClient(new WebChromeClient());
        studyWebView.setWebViewClient(new WebViewClient() {

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString().toLowerCase(Locale.US);
                for (String pattern : AD_PATTERNS) {
                    if (url.contains(pattern)) {
                        return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
                    }
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString().toLowerCase(Locale.US);
                if (url.contains("/shorts/")) {
                    Toast.makeText(MainActivity.this, "Shorts Blocked!", Toast.LENGTH_SHORT).show();
                    return true;
                }
                if (url.equals("https://m.youtube.com/") || url.equals("https://www.youtube.com/")) {
                    Toast.makeText(MainActivity.this, "Home Feed Blocked! Upar se Study Channel chunein.", Toast.LENGTH_SHORT).show();
                    return true;
                }
                return false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Hide Shorts, Banner Ads + Auto-Skip Video Ads
                String js = "javascript:(function(){" +
                        "if(!document.getElementById('fg-adblock-style')){" +
                        "var s=document.createElement('style');" +
                        "s.id='fg-adblock-style';" +
                        "s.innerHTML='ytm-pivot-bar-renderer, ytm-reel-shelf-renderer, ytm-shorts-lockup-view-model, " +
                        "ytm-promoted-sparkles-web-renderer, ytm-ad-slot-renderer, ytm-companion-ad-renderer, " +
                        ".ad-interrupting .video-ads, .ytp-ad-overlay-container, .ytp-ad-message-container { display: none !important; }';" +
                        "document.head.appendChild(s);" +
                        "}" +
                        "if(!window.fgAdInterval){" +
                        "window.fgAdInterval=setInterval(function(){" +
                        "var skipBtn=document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');" +
                        "if(skipBtn){skipBtn.click();}" +
                        "var adPlaying=document.querySelector('.ad-showing, .ad-interrupting');" +
                        "var vid=document.querySelector('video');" +
                        "if(adPlaying && vid){" +
                        "vid.muted=true;" +
                        "if(isFinite(vid.duration) && vid.duration>0){vid.currentTime=vid.duration;}" +
                        "vid.playbackRate=16;" +
                        "} else if(vid && vid.playbackRate===16){" +
                        "vid.playbackRate=1; vid.muted=false;" +
                        "}" +
                        "}, 350);" +
                        "}" +
                        "})()";
                view.loadUrl(js);
            }
        });
        studyYouTubeContainer.addView(studyWebView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        outerRoot.addView(studyYouTubeContainer);
        setContentView(outerRoot);
    }

    private List<String> getSavedChannels() {
        String raw = prefs.getString("study_channels", "@PhysicsWallah,@NCERTWallahPW,@CompetitionWallah,@ALLENNEET");
        List<String> list = new ArrayList<>();
        for (String s : raw.split(",")) {
            if (!s.trim().isEmpty()) list.add(s.trim());
        }
        return list;
    }

    private void saveChannels(List<String> list) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(list.get(i));
        }
        prefs.edit().putString("study_channels", sb.toString()).apply();
    }

    private void refreshChannelChips() {
        channelChipsRow.removeAllViews();
        List<String> channels = getSavedChannels();
        for (String ch : channels) {
            Button chip = createButton(ch.replace("@", ""), "#334155");
            chip.setTextSize(13);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            chip.setOnClickListener(v -> loadChannel(ch));
            chip.setOnLongClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Channel Hatayein?")
                        .setMessage(ch + " ko list se delete karein?")
                        .setPositiveButton("Delete", (d, w) -> {
                            List<String> updated = getSavedChannels();
                            updated.remove(ch);
                            saveChannels(updated);
                            refreshChannelChips();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(4), 0, dp(4), 0);
            channelChipsRow.addView(chip, lp);
        }
    }

    private void loadChannel(String ch) {
        if (ch.startsWith("@")) {
            studyWebView.loadUrl("https://m.youtube.com/" + ch + "/videos");
        } else {
            studyWebView.loadUrl("https://m.youtube.com/results?search_query=" + ch.replace(" ", "+"));
        }
    }

    private void showAddChannelDialog() {
        EditText input = new EditText(this);
        input.setHint("Jaise: @PhysicsWallah ya channel naam");
        new AlertDialog.Builder(this)
                .setTitle("Naya Study Channel Add Karein")
                .setMessage("Channel ka @handle ya naam likhein (Delete karne ke liye kisi bhi channel par long-press karein):")
                .setView(input)
                .setPositiveButton("Add", (d, w) -> {
                    String val = input.getText().toString().trim();
                    if (!val.isEmpty()) {
                        List<String> list = getSavedChannels();
                        list.add(val);
                        saveChannels(list);
                        refreshChannelChips();
                        loadChannel(val);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openStudyYouTube() {
        mainScrollView.setVisibility(View.GONE);
        studyYouTubeContainer.setVisibility(View.VISIBLE);
        refreshChannelChips();
        List<String> channels = getSavedChannels();
        if (!channels.isEmpty() && studyWebView.getUrl() == null) {
            loadChannel(channels.get(0));
        }
    }

    private void closeStudyYouTube() {
        studyWebView.onPause();
        studyYouTubeContainer.setVisibility(View.GONE);
        mainScrollView.setVisibility(View.VISIBLE);
    }

    @Override
    public void onBackPressed() {
        if (studyYouTubeContainer.getVisibility() == View.VISIBLE) {
            if (studyWebView.canGoBack()) {
                studyWebView.goBack();
            } else {
                closeStudyYouTube();
            }
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (studyWebView != null) studyWebView.onResume();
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
