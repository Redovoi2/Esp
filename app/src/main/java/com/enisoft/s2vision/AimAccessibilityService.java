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
        if (now - lastAim < 250) return; // мягкий кулдаун — 4 раза в секунду

        float cx = sw * 0.5f, cy = sh * 0.5f;
        Detector.Box best = null;
        float bestD = 1e9f;
        for (Detector.Box b : boxes) {
            float dx = b.cx - cx, dy = b.cy - cy;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < bestD) { bestD = d; best = b; }
        }
        // не трогаем прицел, если цель слишком далеко от центра
        if (best == null || bestD > sw * 0.25f) return;

        // мягкий свайп: только 30% от расстояния к цели
        float tx = cx + (best.cx - cx) * 0.3f;
        float ty = cy + (best.cy - cy) * 0.3f;

        Path p = new Path();
        p.moveTo(cx, cy);
        p.lineTo(tx, ty);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(p, 0, 80);
        GestureDescription gd = new GestureDescription.Builder().addStroke(stroke).build();
        instance.dispatchGesture(gd, null, null);
        lastAim = now;
    }
}
