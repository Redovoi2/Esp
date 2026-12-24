package com.enisoft.s2vision;

import android.app.*;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.*;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.nio.ByteBuffer;

public class CaptureService extends Service {
    private MediaProjection projection;
    private VirtualDisplay vdisplay;
    private ImageReader reader;
    private OverlayView overlay;
    private final Detector detector = new Detector();
    private int w, h, dpi;

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        int code = intent.getIntExtra("resultCode", 0);
        Intent data = intent.getParcelableExtra("data");
        startForeground(1, buildNotification());

        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        DisplayMetrics dm = new DisplayMetrics();
        wm.getDefaultDisplay().getMetrics(dm);
        w = dm.widthPixels; h = dm.heightPixels; dpi = dm.densityDpi;

        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        projection = mpm.getMediaProjection(code, data);
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 3);
        vdisplay = projection.createVirtualDisplay("s2v", w, h, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(), null, null);

        overlay = new OverlayView(this);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        wm.addView(overlay, lp);

        reader.setOnImageAvailableListener(r -> {
            Image img = r.acquireLatestImage();
            if (img == null) return;
            try {
                Image.Plane p = img.getPlanes()[0];
                ByteBuffer buf = p.getBuffer();
                byte[] px = new byte[buf.remaining()];
                buf.get(px);
                Detector.Box[] boxes = detector.detect(px, w, h, p.getRowStride());
                overlay.setBoxes(boxes);
                // AimAccessibilityService.aimAtNearest(boxes, w, h);
            } finally { img.close(); }
        }, null);
        return START_STICKY;
    }

    private Notification buildNotification() {
        String ch = "s2v";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(ch, "S2Vision",
                    NotificationManager.IMPORTANCE_LOW));
        }
        return new Notification.Builder(this, ch)
                .setContentTitle("S2Vision running")
                .setSmallIcon(android.R.drawable.ic_menu_view).build();
    }

    @Override public void onDestroy() {
        if (vdisplay != null) vdisplay.release();
        if (projection != null) projection.stop();
        if (overlay != null) ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(overlay);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
