package com.enisoft.s2vision;

import android.accessibilityservice.*;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

public class AimAccessibilityService extends AccessibilityService {
    private static AimAccessibilityService instance;
    private static long lastAim = 0;

    @Override public void onServiceConnected() { instance = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    public static void aimAtNearest(Detector.Box[] boxes, int sw, int sh) {
        if (instance == null || boxes.length == 0) return;
        long now = System.currentTimeMillis();
        if (now - lastAim < 120) return;

        float cx = sw * 0.5f, cy = sh * 0.5f;
        Detector.Box best = null;
        float bestD = 1e9f;
        for (Detector.Box b : boxes) {
            float dx = b.cx - cx, dy = b.cy - cy;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < bestD) { bestD = d; best = b; }
        }
        if (best == null || bestD > sw * 0.45f) return;

        Path p = new Path();
        p.moveTo(cx, cy);
        p.lineTo(best.cx, best.cy);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(p, 0, 40);
        GestureDescription gd = new GestureDescription.Builder().addStroke(stroke).build();
        instance.dispatchGesture(gd, null, null);
        lastAim = now;
    }
}
