package com.wonseok.piecontrol;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

/**
 * 좌→우 그라디언트 트랙을 드래그하는 슬라이더 (v1.1.0).
 * 색상 선택기의 밝기(검정→선택 색)와 투명도(투명→불투명) 조절에 쓴다.
 */
public class GradientSliderView extends View {

    public interface Listener {
        void onFractionChanged(float fraction);
    }

    private int startColor = Color.BLACK;
    private int endColor = Color.WHITE;
    private float fraction = 1f;
    private Listener listener;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbRing = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public GradientSliderView(Context context) {
        super(context);
        trackPaint.setStyle(Paint.Style.FILL);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(Ui.dp(getContext(), 1.2f));
        borderPaint.setColor(0x66FFFFFF);
        thumbFill.setStyle(Paint.Style.FILL);
        thumbRing.setStyle(Paint.Style.STROKE);
        thumbRing.setColor(Color.WHITE);
        thumbRing.setStrokeWidth(Ui.dp(getContext(), 2.6f));
    }

    public void setListener(Listener l) {
        this.listener = l;
    }

    public void setTrackColors(int start, int end) {
        startColor = start;
        endColor = end;
        invalidate();
    }

    public void setFraction(float f) {
        fraction = clamp01(f);
        invalidate();
    }

    private float thumbRadius() {
        return Ui.dp(getContext(), 10f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        float pad = thumbRadius();
        float cy = h / 2f;
        float trackH = Ui.dp(getContext(), 14f);
        float left = pad;
        float right = w - pad;
        if (right <= left) return;
        rect.set(left, cy - trackH / 2f, right, cy + trackH / 2f);
        trackPaint.setShader(new LinearGradient(left, cy, right, cy, startColor, endColor, Shader.TileMode.CLAMP));
        float rad = trackH / 2f;
        canvas.drawRoundRect(rect, rad, rad, trackPaint);
        canvas.drawRoundRect(rect, rad, rad, borderPaint);

        float x = left + (right - left) * fraction;
        thumbFill.setColor(blend(startColor, endColor, fraction));
        canvas.drawCircle(x, cy, thumbRadius() - Ui.dp(getContext(), 1f), thumbFill);
        canvas.drawCircle(x, cy, thumbRadius() - Ui.dp(getContext(), 1f), thumbRing);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                updateFromTouch(e.getX());
                return true;
            case MotionEvent.ACTION_MOVE:
                updateFromTouch(e.getX());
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

    private void updateFromTouch(float x) {
        float pad = thumbRadius();
        float left = pad;
        float right = getWidth() - pad;
        if (right <= left) return;
        float f = clamp01((x - left) / (right - left));
        if (Math.abs(f - fraction) < 0.0005f) return;
        fraction = f;
        invalidate();
        if (listener != null) listener.onFractionChanged(fraction);
    }

    private static int blend(int a, int b, float t) {
        int aa = Color.alpha(a);
        int ba = Color.alpha(b);
        int r = Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        int al = Math.round(aa + (ba - aa) * t);
        return Color.argb(al, r, g, bl);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
