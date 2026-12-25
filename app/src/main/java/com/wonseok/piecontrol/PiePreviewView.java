package com.wonseok.piecontrol;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** 설정 화면 안에서 현재 파이 모양을 왼쪽 엣지 기준으로 작게 보여 주는 미리보기 */
public class PiePreviewView extends View {

    private PieConfig cfg;
    private int highlightRing = -1;

    private final Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final Path path = new Path();

    public PiePreviewView(Context context) {
        super(context);
        init();
    }

    public PiePreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public PiePreviewView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        panelPaint.setStyle(Paint.Style.FILL);
        panelPaint.setColor(0xFF11141C);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeJoin(Paint.Join.ROUND);
        borderPaint.setStrokeCap(Paint.Cap.ROUND);
        outlinePaint.setStyle(Paint.Style.STROKE);
        outlinePaint.setStrokeCap(Paint.Cap.ROUND);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        clockPaint.setTextAlign(Paint.Align.CENTER);
        clockPaint.setTypeface(Typeface.DEFAULT_BOLD);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setConfig(PieConfig cfg) {
        this.cfg = cfg;
        invalidate();
    }

    public void setConfig(PieConfig cfg, int highlightRing) {
        this.cfg = cfg;
        this.highlightRing = highlightRing;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) return;

        float density = getResources().getDisplayMetrics().density;
        float panelRadius = 14f * density;
        canvas.drawRoundRect(0, 0, w, h, panelRadius, panelRadius, panelPaint);

        if (cfg == null) return;

        int edge = PieGeometry.EDGE_LEFT;
        float cx = 0f;
        float cy = h / 2f;
        float maxR = Math.min(w * 0.94f, h * 0.475f);
        // 120~300dp 설정값을 미리보기 크기(0.45~1.0 × 최대)에 비례해서 보여 준다.
        float rf = (cfg.appearance.pieRadiusDp - PieConfig.RADIUS_MIN)
                / (float) (PieConfig.RADIUS_MAX - PieConfig.RADIUS_MIN);
        rf = Math.max(0f, Math.min(1f, rf));
        float radiusPx = maxR * (0.45f + 0.55f * rf);

        List<Integer> visible = new ArrayList<>();
        for (int i = 0; i < PieConfig.RING_COUNT; i++) {
            if (cfg.rings[i].enabled && cfg.rings[i].slotCount > 0) visible.add(i);
        }
        PieGeometry.Band[] bands = PieGeometry.computeBands(radiusPx, visible.size());

        float start = PieGeometry.startDeg(edge);
        float span = PieGeometry.spanDeg(edge);
        int fillAlpha = Math.round(cfg.appearance.opacity * 255f / 100f);
        int normalColor = safeColor(cfg.appearance.normalColor, 0xFF2B2D3A);
        int focusColor = safeColor(cfg.appearance.focusColor, 0xFF3D8BFD);
        int borderColor = safeColor(cfg.appearance.borderColor, 0xFF5A637A);
        int textColor = safeColor(cfg.appearance.textColor, Color.WHITE);
        borderPaint.setColor(withAlpha(borderColor, 255));
        borderPaint.setStrokeWidth(1f * density);
        outlinePaint.setColor(withAlpha(focusColor, 255));
        outlinePaint.setStrokeWidth(2f * density);

        float textSize = Math.max(7f * density, Math.min(cfg.appearance.textSizeSp * getResources().getDisplayMetrics().scaledDensity, 15f * density));
        textPaint.setTextSize(textSize);
        float textOffset = -(textPaint.ascent() + textPaint.descent()) / 2f;
        float gapDeg = Math.min(2.4f, (span / 8f) * 0.18f);

        for (int bi = 0; bi < bands.length; bi++) {
            int ringIdx = visible.get(bi);
            PieConfig.Ring ring = cfg.rings[ringIdx];
            int count = ring.slotCount;
            float sweep = span / count;
            float rIn = bands[bi].inner;
            float rOut = bands[bi].outer;
            for (int i = 0; i < count; i++) {
                buildWedge(cx, cy, rIn, rOut, start + i * sweep + gapDeg * 0.5f, start + (i + 1) * sweep - gapDeg * 0.5f);
                fillPaint.setColor(withAlpha(normalColor, fillAlpha));
                canvas.drawPath(path, fillPaint);
                canvas.drawPath(path, borderPaint);
            }
            if (ringIdx == highlightRing) {
                oval.set(cx - rOut + 1f * density, cy - rOut + 1f * density, cx + rOut - 1f * density, cy + rOut - 1f * density);
                canvas.drawArc(oval, start, span, false, outlinePaint);
            }
            float rMid = (rIn + rOut) * 0.5f;
            for (int i = 0; i < count; i++) {
                ActionSpec spec = ring.slots[i].tap;
                if (spec == null || spec.isNone()) continue;
                String label = spec.shortLabel(getContext());
                if (label.isEmpty()) continue;
                double rad = Math.toRadians(start + (i + 0.5f) * sweep);
                float tx = cx + (float) (Math.cos(rad) * rMid);
                float ty = cy + (float) (Math.sin(rad) * rMid);
                textPaint.setColor(withAlpha(textColor, 255));
                canvas.drawText(label, tx, ty + textOffset, textPaint);
            }
        }

        if (cfg.appearance.showClockArc) {
            float rC = PieGeometry.holeRadius(bands, radiusPx);
            float arcR = rC * 0.96f;
            oval.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
            arcPaint.setStrokeWidth(2.5f * density);
            arcPaint.setColor(withAlpha(focusColor, 200));
            canvas.drawArc(oval, start + 6f, (span - 12f) * 0.8f, false, arcPaint);
            clockPaint.setTextSize(Math.max(9f * density, rC * 0.42f));
            clockPaint.setColor(0xFFFFFFFF);
            float tx = cx + rC * 0.56f;
            float ty = cy;
            canvas.drawText("19:03", tx, ty + 2f * density, clockPaint);
        }
    }

    private void buildWedge(float cx, float cy, float rIn, float rOut, float a0, float a1) {
        path.reset();
        oval.set(cx - rOut, cy - rOut, cx + rOut, cy + rOut);
        path.arcTo(oval, a0, a1 - a0, true);
        oval.set(cx - rIn, cy - rIn, cx + rIn, cy + rIn);
        path.arcTo(oval, a1, -(a1 - a0), false);
        path.close();
    }

    private static int safeColor(String hex, int fallback) {
        try {
            return Color.parseColor(hex);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(color), Color.green(color), Color.blue(color));
    }
}
