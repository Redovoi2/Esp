package com.enisoft.s2vision;

import android.content.Context;
import android.graphics.*;
import android.view.View;

public class OverlayView extends View {
    private Detector.Box[] boxes = new Detector.Box[0];
    private final Paint paint = new Paint();

    public OverlayView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4f);
    }

    public void setBoxes(Detector.Box[] b) {
        boxes = b;
        postInvalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setColor(Color.rgb(0, 255, 80));
        for (Detector.Box b : boxes) {
            canvas.drawRect(b.x, b.y, b.x + b.w, b.y + b.h, paint);
            paint.setColor(Color.YELLOW);
            canvas.drawCircle(b.cx, b.cy, 6f, paint);
            paint.setColor(Color.rgb(0, 255, 80));
        }
    }
}
