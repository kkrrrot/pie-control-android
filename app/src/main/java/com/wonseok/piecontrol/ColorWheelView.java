package com.wonseok.piecontrol;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.view.MotionEvent;
import android.view.View;

/**
 * HSV 색상 휠 (v1.1.0).
 * 각도 = 색상(Hue), 중심에서 바깥쪽 거리 = 채도(Saturation).
 * 휠 어디든 손가락으로 누르고 드래그하면 그 위치의 색을 고른다.
 */
public class ColorWheelView extends View {

    public interface Listener {
        void onHsvChanged(float hueDeg, float saturation);
    }

    private float hue = 0f;
    private float sat = 0f;
    private float value = 1f;
    private Listener listener;

    private final Paint wheelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint satPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbOutline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] hueColors = new int[7];
    private final float[] hueStops = {0f, 1f / 6f, 2f / 6f, 3f / 6f, 4f / 6f, 5f / 6f, 1f};
    private final float[] hsvTmp = new float[3];

    public ColorWheelView(Context context) {
        super(context);
        init();
    }

    private void init() {
        wheelPaint.setStyle(Paint.Style.FILL);
        satPaint.setStyle(Paint.Style.FILL);
        dimPaint.setStyle(Paint.Style.FILL);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(Ui.dp(getContext(), 1.5f));
        rimPaint.setColor(0x33FFFFFF);
        thumbFill.setStyle(Paint.Style.FILL);
        thumbRing.setStyle(Paint.Style.STROKE);
        thumbRing.setColor(Color.WHITE);
        thumbRing.setStrokeWidth(Ui.dp(getContext(), 3f));
        thumbOutline.setStyle(Paint.Style.STROKE);
        thumbOutline.setColor(0x99000000);
        thumbOutline.setStrokeWidth(Ui.dp(getContext(), 1.2f));
        for (int i = 0; i < 7; i++) {
            hsvTmp[0] = i * 60f;
            hsvTmp[1] = 1f;
            hsvTmp[2] = 1f;
            hueColors[i] = Color.HSVToColor(hsvTmp);
        }
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    public void setHsv(float hueDeg, float saturation, float brightness) {
        this.hue = ((hueDeg % 360f) + 360f) % 360f;
        this.sat = clamp01(saturation);
        this.value = clamp01(brightness);
        invalidate();
    }

    private float thumbRadius() {
        return Ui.dp(getContext(), 10f);
    }

    private float wheelRadius() {
        return Math.max(1f, Math.min(getWidth(), getHeight()) / 2f - thumbRadius());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        float cx = w / 2f;
        float cy = h / 2f;
        float r = wheelRadius();

        wheelPaint.setShader(new SweepGradient(cx, cy, hueColors, hueStops));
        canvas.drawCircle(cx, cy, r, wheelPaint);

        // 중심은 흰색(채도 0), 바깥은 투명(채도 1)
        satPaint.setShader(new RadialGradient(cx, cy, r, new int[]{0xFFFFFFFF, 0x00FFFFFF},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, r, satPaint);

        // 현재 밝기(Value)만큼 어둡게 덮는다
        if (value < 0.999f) {
            dimPaint.setColor(Color.argb(Math.round((1f - value) * 240f), 0, 0, 0));
            canvas.drawCircle(cx, cy, r, dimPaint);
        }
        canvas.drawCircle(cx, cy, r, rimPaint);

        // 선택 위치 표시(썸)
        double rad = Math.toRadians(hue);
        float tx = cx + (float) (Math.cos(rad) * sat * r);
        float ty = cy + (float) (Math.sin(rad) * sat * r);
        hsvTmp[0] = hue;
        hsvTmp[1] = sat;
        hsvTmp[2] = Math.max(0.2f, value);
        thumbFill.setColor(Color.HSVToColor(hsvTmp));
        float tr = thumbRadius() - Ui.dp(getContext(), 1f);
        canvas.drawCircle(tx, ty, tr, thumbFill);
        canvas.drawCircle(tx, ty, tr, thumbRing);
        canvas.drawCircle(tx, ty, tr + thumbRing.getStrokeWidth() / 2f, thumbOutline);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                handleTouch(e.getX(), e.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                handleTouch(e.getX(), e.getY());
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void handleTouch(float x, float y) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = wheelRadius();
        float dx = x - cx;
        float dy = y - cy;
        float dist = (float) Math.hypot(dx, dy);
        float newSat = clamp01(dist / r);
        float newHue = hue;
        if (dist > 1.5f) {
            newHue = (float) Math.toDegrees(Math.atan2(dy, dx));
            if (newHue < 0) newHue += 360f;
        }
        boolean changed = Math.abs(newHue - hue) > 0.01f || Math.abs(newSat - sat) > 0.001f;
        hue = newHue;
        sat = newSat;
        invalidate();
        if (changed && listener != null) listener.onHsvChanged(hue, sat);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
