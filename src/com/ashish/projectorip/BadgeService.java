package com.ashish.projectorip;

import android.accessibilityservice.AccessibilityService;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.TextView;

import java.util.HashSet;
import java.util.Set;

/**
 * Shows a small "Phone Remote IP" tag in the top-right corner while the home screen is in front,
 * and hides it as soon as any other app (a movie, YouTube...) opens.
 *
 * It runs as an accessibility service because Android keeps those running and rebinds them if
 * they are killed, which a normal background service on this projector is not.
 *
 * Which app is in front comes from usage events (the usage-access grant): the projector sends no
 * accessibility event when an app already running in the background, like YouTube, is reopened.
 */
public class BadgeService extends AccessibilityService {
    private static final long REFRESH_MS = 1000;
    private static final long FIRST_LOOK_BACK_MS = 24 * 60 * 60 * 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<String> homePackages = new HashSet<>();
    private WindowManager wm;
    private TextView badge;
    private boolean onHome = true; // The service starts at boot, which lands on the home screen.
    private long lastEventTime;

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            update();
            handler.postDelayed(this, REFRESH_MS);
        }
    };

    @Override
    protected void onServiceConnected() {
        wm = getSystemService(WindowManager.class);
        // This projector has two home apps: a set-up screen that hands over to the real launcher.
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo info : getPackageManager().queryIntentActivities(home, 0)) {
            homePackages.add(info.activityInfo.packageName);
        }
        lastEventTime = System.currentTimeMillis() - FIRST_LOOK_BACK_MS;
        handler.post(refresh);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Only a hint to re-check straight away; update() decides from usage events.
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            handler.removeCallbacks(refresh);
            handler.postDelayed(refresh, 150);
        }
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        handler.removeCallbacks(refresh);
        hideBadge();
        super.onDestroy();
    }

    /** Replays usage events since the last check; the latest app opened is the one in front. */
    private void trackForegroundApp() {
        UsageStatsManager usm = getSystemService(UsageStatsManager.class);
        UsageEvents events = usm.queryEvents(lastEventTime, System.currentTimeMillis());
        if (events == null) return; // No usage access: keep the current guess.
        UsageEvents.Event e = new UsageEvents.Event();
        while (events.hasNextEvent()) {
            events.getNextEvent(e);
            lastEventTime = Math.max(lastEventTime, e.getTimeStamp() + 1);
            if (e.getEventType() != UsageEvents.Event.ACTIVITY_RESUMED) continue;
            // Any screen that isn't the launcher (an app, settings, a pop-up) hides the tag.
            onHome = homePackages.contains(e.getPackageName());
        }
    }

    private void update() {
        trackForegroundApp();
        String ip = NetInfo.localIp(this);
        if (onHome && ip != null) {
            showBadge("Phone Remote IP  " + ip + ":" + NetInfo.ADB_PORT);
        } else {
            hideBadge();
        }
    }

    private void showBadge(String text) {
        if (badge != null) {
            if (!text.contentEquals(badge.getText())) badge.setText(text);
            return;
        }
        badge = new TextView(this);
        badge.setText(text);
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(15);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(28, 12, 28, 12);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(190, 13, 17, 23));
        bg.setCornerRadius(40);
        badge.setBackground(bg);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        // Sits just under the launcher's clock in the top-right corner.
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = 60;
        lp.y = 150;
        try {
            wm.addView(badge, lp);
        } catch (RuntimeException e) {
            badge = null;
        }
    }

    private void hideBadge() {
        if (badge == null) return;
        try {
            wm.removeView(badge);
        } catch (RuntimeException ignored) {
        }
        badge = null;
    }
}
