package com.enisoft.s2vision;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;

public class MainActivity extends Activity {
    private static final int REQ_CAPTURE = 1001;
    private MediaProjectionManager mpm;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);

        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(48, 48, 48, 48);

        Button overlayBtn = new Button(this);
        overlayBtn.setText("1. Grant overlay permission");
        overlayBtn.setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));

        Button accBtn = new Button(this);
        accBtn.setText("2. Enable accessibility service");
        accBtn.setOnClickListener(v -> startActivity(
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button startBtn = new Button(this);
        startBtn.setText("3. Start cheat");
        startBtn.setOnClickListener(v -> startActivityForResult(
                mpm.createScreenCaptureIntent(), REQ_CAPTURE));

        ll.addView(overlayBtn);
        ll.addView(accBtn);
        ll.addView(startBtn);
        setContentView(ll);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_CAPTURE && res == RESULT_OK && data != null) {
            Intent svc = new Intent(this, CaptureService.class);
            svc.putExtra("resultCode", res);
            svc.putExtra("data", data);
            startForegroundService(svc);
        }
    }
}
