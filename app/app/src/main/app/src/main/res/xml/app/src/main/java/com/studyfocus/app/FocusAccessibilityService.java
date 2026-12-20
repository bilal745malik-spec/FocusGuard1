package com.studyfocus.app;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.List;

public class FocusAccessibilityService extends AccessibilityService {

    private long lastBlockTime = 0;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;

        String pkg = event.getPackageName().toString();
        if (pkg.equals(getPackageName())) return;

        SharedPreferences prefs = getSharedPreferences("FocusGuardPrefs", MODE_PRIVATE);
        boolean blockReels = prefs.getBoolean("block_reels", true);
        boolean focusActive = prefs.getBoolean("focus_active", false);
        long focusEndTime = prefs.getLong("focus_end_time", 0);

        if (focusActive && System.currentTimeMillis() > focusEndTime) {
            prefs.edit().putBoolean("focus_active", false).apply();
            focusActive = false;
        }

        // 1. Focus Mode ke dauran distracting apps block karein
        if (focusActive) {
            boolean shouldBlockApp = false;

            if (prefs.getBoolean("block_insta", true) && pkg.equals("com.instagram.android")) {
                shouldBlockApp = true;
            } else if (prefs.getBoolean("block_social", true) &&
                    (pkg.equals("com.snapchat.android") || pkg.equals("com.facebook.katana") || pkg.equals("com.facebook.lite"))) {
                shouldBlockApp = true;
            } else if (prefs.getBoolean("block_games", true) &&
                    (pkg.contains("freefire") || pkg.contains("pubg") || pkg.contains("bgmi") || pkg.contains("supercell"))) {
                shouldBlockApp = true;
            } else if (prefs.getBoolean("block_youtube", false) && pkg.equals("com.google.android.youtube")) {
                shouldBlockApp = true;
            }

            if (shouldBlockApp) {
                triggerBlock(GLOBAL_ACTION_HOME, "Focus Mode ON hai! Padhai par dhyan do.");
                return;
            }
        }

        // 2. YouTube Shorts & Instagram Reels Blocker (24/7)
        if (blockReels) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) return;

            if (pkg.equals("com.google.android.youtube")) {
                if (hasViewId(root, "com.google.android.youtube:id/reel_recycler") ||
                    hasViewId(root, "com.google.android.youtube:id/reel_player_page_container") ||
                    hasViewId(root, "com.google.android.youtube:id/reel_watch_fragment_root")) {
                    triggerBlock(GLOBAL_ACTION_BACK, "YouTube Shorts Blocked!");
                }
            } else if (pkg.equals("com.instagram.android")) {
                if (hasViewId(root, "com.instagram.android:id/clips_viewer_view_pager") ||
                    hasViewId(root, "com.instagram.android:id/clips_video_container")) {
                    triggerBlock(GLOBAL_ACTION_BACK, "Instagram Reels Blocked!");
                }
            } else if (pkg.equals("com.snapchat.android")) {
                if (hasViewId(root, "com.snapchat.android:id/spotlight_view")) {
                    triggerBlock(GLOBAL_ACTION_BACK, "Snapchat Spotlight Blocked!");
                }
            }
        }
    }

    private boolean hasViewId(AccessibilityNodeInfo root, String viewId) {
        try {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(viewId);
            return nodes != null && !nodes.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    private void triggerBlock(int action, String message) {
        long now = System.currentTimeMillis();
        if (now - lastBlockTime < 1200) return;
        lastBlockTime = now;

        performGlobalAction(action);
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onInterrupt() {
    }
}
