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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 설정 화면 안에서 현재 파이 모양을 왼쪽 엣지 기준으로 작게 보여 주는 미리보기 */
public class PiePreviewView extends View {

    private PieConfig cfg;
    private int highlightRing = -1;

    private final Paint panelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final RectF safeArea = new RectF();
    private final Path path = new Path();
    private final PieContentRenderer contentRenderer = new PieContentRenderer();
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.KOREA);
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("M/d (E)", Locale.KOREA);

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
        arcBgPaint.setStyle(Paint.Style.STROKE);
        arcBgPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        clockPaint.setTextAlign(Paint.Align.CENTER);
        clockPaint.setTypeface(Typeface.DEFAULT_BOLD);
        datePaint.setTextAlign(Paint.Align.CENTER);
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
        float scaled = getResources().getDisplayMetrics().scaledDensity;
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
        borderPaint.setColor(borderColor);
        borderPaint.setStrokeWidth(1f * density);
        outlinePaint.setColor(focusColor);
        outlinePaint.setStrokeWidth(2f * density);

        float textSize = Math.max(7f * density, Math.min(cfg.appearance.textSizeSp * scaled, 15f * density));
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
                fillPaint.setColor(withAlpha(normalColor, Math.round(fillAlpha * Color.alpha(normalColor) / 255f)));
                canvas.drawPath(path, fillPaint);
                canvas.drawPath(path, borderPaint);
            }
            if (ringIdx == highlightRing) {
                oval.set(cx - rOut + 1f * density, cy - rOut + 1f * density, cx + rOut - 1f * density, cy + rOut - 1f * density);
                canvas.drawArc(oval, start, span, false, outlinePaint);
            }
        }

        // 칸 내용 (실제 오버레이와 같은 렌더러 사용)
        contentRenderer.draw(canvas, getContext(), cfg, visible, bands, cx, cy, edge,
                -1, -1, textColor, focusColor, normalColor, textSize, density, false);

        String pos = PieConfig.normalizeStatusPosition(cfg.appearance.statusPosition);
        int battery = PieStatusPill.readBatteryPercent(getContext());
        if (battery < 0) battery = 82;
        String time = timeFmt.format(new Date());
        String date = dateFmt.format(new Date());

        if (PieConfig.STATUS_CENTER.equals(pos)) {
            float rC = PieGeometry.holeRadius(bands, radiusPx);
            float arcR = rC * 0.96f;
            oval.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
            arcBgPaint.setStrokeWidth(2f * density);
            arcBgPaint.setColor(0x44FFFFFF);
            canvas.drawArc(oval, start + 12f, span - 24f, false, arcBgPaint);
            arcPaint.setStrokeWidth(2.5f * density);
            arcPaint.setColor(withAlpha(focusColor, 210));
            canvas.drawArc(oval, start + 12f, (span - 24f) * battery / 100f, false, arcPaint);

            clockPaint.setTextSize(Math.max(9f * density, rC * 0.40f));
            clockPaint.setColor(0xFFFFFFFF);
            datePaint.setTextSize(Math.max(6.5f * density, rC * 0.20f));
            datePaint.setColor(0xFFE6EAF2);
            float tx = cx + rC * 0.60f;
            float ty = cy;
            float tOff = -(clockPaint.ascent() + clockPaint.descent()) / 2f;
            canvas.drawText(time, tx, ty + tOff - datePaint.getTextSize() * 0.45f, clockPaint);
            canvas.drawText(date + " · " + battery + "%", tx, ty + datePaint.getTextSize() * 1.15f, datePaint);
        } else if (PieStatusPill.isEdgePosition(pos)) {
            float inset = 5f * density;
            safeArea.set(inset, inset, w - inset, h - inset);
            PieStatusPill.draw(canvas, pos, safeArea, time, date, battery, focusColor, textColor, density, 0.6f);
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
