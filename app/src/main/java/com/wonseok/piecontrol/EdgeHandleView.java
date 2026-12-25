package com.wonseok.piecontrol;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;

import java.util.Collections;

/**
 * 화면 가장자리에 붙는 작은 손잡이. 터치를 잡고(제스처가 끝날 때까지) 파이 메뉴를 조종한다.
 */
public class EdgeHandleView extends View {

    public interface Listener {
        void onHandleDown(int edge, float rawX, float rawY);

        void onHandleMove(int edge, float rawX, float rawY);

        void onHandleUp(int edge, float rawX, float rawY);

        void onHandleCancel(int edge);
    }

    private final int edge;
    private final Listener listener;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int lineColor;

    public EdgeHandleView(Context context, int edge, String focusColorHex, int hintOpacity, Listener listener) {
        super(context);
        this.edge = edge;
        this.listener = listener;
        int focus;
        try {
            focus = Color.parseColor(focusColorHex);
        } catch (Exception e) {
            focus = 0xFF3D8BFD;
        }
        int alpha = Math.round(Math.max(0, Math.min(100, hintOpacity)) * 255f / 100f);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Color.argb(alpha, Color.red(focus), Color.green(focus), Color.blue(focus)));
        float density = getResources().getDisplayMetrics().density;
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2f * density);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        lineColor = Color.argb(Math.min(255, alpha + 70), Color.red(focus), Color.green(focus), Color.blue(focus));
        linePaint.setColor(lineColor);
        setClickable(true);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) updateGestureExclusion(w, h);
    }

    /** Android 10+ 뒤로 가기 제스처가 엣지 손잡이 터치를 가져가지 않도록 제스처 제외 영역을 등록 */
    private void updateGestureExclusion(int w, int h) {
        if (Build.VERSION.SDK_INT < 29) return;
        try {
            float density = getResources().getDisplayMetrics().density;
            int cap = Math.round(200f * density); // 시스템 최대 200dp
            Rect rect;
            if (edge == PieGeometry.EDGE_BOTTOM) {
                int ew = Math.min(w, cap);
                rect = new Rect((w - ew) / 2, 0, (w + ew) / 2, h);
            } else {
                int eh = Math.min(h, cap);
                rect = new Rect(0, (h - eh) / 2, w, (h + eh) / 2);
            }
            setSystemGestureExclusionRects(Collections.singletonList(rect));
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        float r = Math.min(w, h) * 0.5f;
        // 화면 가장자리에 붙은 쪽은 둥근 모서리를 화면 밖으로 밀어 평평하게 보이게 한다.
        if (edge == PieGeometry.EDGE_LEFT) {
            canvas.drawRoundRect(-r, 0, w, h, r, r, fillPaint);
        } else if (edge == PieGeometry.EDGE_RIGHT) {
            canvas.drawRoundRect(0, 0, w + r, h, r, r, fillPaint);
        } else {
            canvas.drawRoundRect(0, -r, w, h, r, r, fillPaint);
        }

        float density = getResources().getDisplayMetrics().density;
        float pad = 5f * density;
        if (w > pad * 4 && h > pad * 6) {
            if (edge == PieGeometry.EDGE_BOTTOM) {
                float y = h * 0.30f;
                canvas.drawLine(pad * 2f, y, w - pad * 2f, y, linePaint);
            } else if (edge == PieGeometry.EDGE_LEFT) {
                float x = w * 0.70f;
                canvas.drawLine(x, pad * 2f, x, h - pad * 2f, linePaint);
            } else {
                float x = w * 0.30f;
                canvas.drawLine(x, pad * 2f, x, h - pad * 2f, linePaint);
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float rx = e.getRawX();
        float ry = e.getRawY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (listener != null) listener.onHandleDown(edge, rx, ry);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (listener != null) listener.onHandleMove(edge, rx, ry);
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                if (listener != null) listener.onHandleUp(edge, rx, ry);
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (listener != null) listener.onHandleCancel(edge);
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
