package com.wonseok.piecontrol;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 화면 전체를 덮는(터치는 통과시키는) 오버레이 뷰.
 * 최대 3겹 동심원 파이 메뉴를 그리고, 서비스가 넘겨 주는 손가락 위치로 포커스 칸을 계산한다.
 */
public class PieMenuView extends View {

    private PieConfig cfg;
    private int edge = PieGeometry.EDGE_LEFT;
    private float cx;
    private float cy;
    private float radiusPx;
    private final List<Integer> visibleRings = new ArrayList<>();
    private PieGeometry.Band[] bands = new PieGeometry.Band[0];
    private int hoverRing = -1;
    private int hoverSlot = -1;
    private int batteryPercent = -1;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final RectF safeArea = new RectF();
    private final Path path = new Path();
    private final PieContentRenderer contentRenderer = new PieContentRenderer();
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm", Locale.KOREA);
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("M/d (E)", Locale.KOREA);

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            invalidate();
            postDelayed(this, 15000L);
        }
    };

    public PieMenuView(Context context) {
        super(context);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeJoin(Paint.Join.ROUND);
        borderPaint.setStrokeCap(Paint.Cap.ROUND);
        clockPaint.setTextAlign(Paint.Align.CENTER);
        clockPaint.setTypeface(Typeface.DEFAULT_BOLD);
        clockPaint.setStyle(Paint.Style.FILL);
        datePaint.setTextAlign(Paint.Align.CENTER);
        datePaint.setStyle(Paint.Style.FILL);
        arcBgPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void bind(PieConfig cfg, int edge, float centerX, float centerY, int batteryPercent) {
        this.cfg = cfg;
        this.edge = edge;
        this.cx = centerX;
        this.cy = centerY;
        this.batteryPercent = batteryPercent;
        this.radiusPx = Ui.dp(getContext(), cfg.appearance.pieRadiusDp);
        this.hoverRing = -1;
        this.hoverSlot = -1;

        visibleRings.clear();
        for (int i = 0; i < PieConfig.RING_COUNT; i++) {
            if (cfg.rings[i].enabled && cfg.rings[i].slotCount > 0) visibleRings.add(i);
        }
        bands = PieGeometry.computeBands(radiusPx, visibleRings.size());

        float density = getResources().getDisplayMetrics().density;
        float scaled = getResources().getDisplayMetrics().scaledDensity;
        clockPaint.setTextSize(19f * scaled);
        datePaint.setTextSize(11f * scaled);
        borderPaint.setStrokeWidth(1.6f * density);
        arcBgPaint.setStrokeWidth(4f * density);
        arcPaint.setStrokeWidth(4f * density);
        invalidate();
    }

    public int getHoverRing() {
        return hoverRing;
    }

    public int getHoverSlot() {
        return hoverSlot;
    }

    /** 손가락 위치(뷰 로컬 좌표 = 화면 좌표)를 받아 포커스 칸을 갱신. 바뀌면 true */
    public boolean updatePointer(float x, float y) {
        if (cfg == null) return false;
        int newRing = -1;
        int newSlot = -1;
        float dx = x - cx;
        float dy = y - cy;
        float dist = (float) Math.hypot(dx, dy);
        int bandIdx = PieGeometry.bandIndexAt(dist, bands, radiusPx);
        if (bandIdx >= 0 && bandIdx < visibleRings.size()) {
            int ringIdx = visibleRings.get(bandIdx);
            int count = cfg.rings[ringIdx].slotCount;
            int slot = PieGeometry.slotIndexAt(
                    PieGeometry.angleDeg(dx, dy),
                    PieGeometry.startDeg(edge),
                    PieGeometry.spanDeg(edge),
                    count);
            if (slot >= 0) {
                newRing = ringIdx;
                newSlot = slot;
            }
        }
        boolean changed = newRing != hoverRing || newSlot != hoverSlot;
        hoverRing = newRing;
        hoverSlot = newSlot;
        if (changed) invalidate();
        return changed;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(ticker);
        postDelayed(ticker, 15000L);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(ticker);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (cfg == null) return;
        canvas.drawColor(0x55000000);

        float density = getResources().getDisplayMetrics().density;
        float scaled = getResources().getDisplayMetrics().scaledDensity;
        float start = PieGeometry.startDeg(edge);
        float span = PieGeometry.spanDeg(edge);

        int fillAlpha = Math.round(cfg.appearance.opacity * 255f / 100f);
        int normalColor = safeColor(cfg.appearance.normalColor, Color.parseColor(PieConfig.DEFAULT_NORMAL_COLOR));
        int focusColor = safeColor(cfg.appearance.focusColor, Color.parseColor(PieConfig.DEFAULT_FOCUS_COLOR));
        int borderColor = safeColor(cfg.appearance.borderColor, Color.parseColor(PieConfig.DEFAULT_BORDER_COLOR));
        int textColor = safeColor(cfg.appearance.textColor, Color.WHITE);

        if (!visibleRings.isEmpty()) {
            float gapDeg = Math.min(2.4f, (span / 8f) * 0.18f);
            // 1) 칸 채우기 + 테두리
            for (int bi = 0; bi < bands.length; bi++) {
                int ringIdx = visibleRings.get(bi);
                PieConfig.Ring ring = cfg.rings[ringIdx];
                int count = ring.slotCount;
                if (count <= 0) continue;
                float sweep = span / count;
                float rIn = bands[bi].inner;
                float rOut = bands[bi].outer;
                for (int i = 0; i < count; i++) {
                    boolean focused = (ringIdx == hoverRing && i == hoverSlot);
                    float a0 = start + i * sweep + gapDeg * 0.5f;
                    float a1 = start + (i + 1) * sweep - gapDeg * 0.5f;
                    buildWedge(rIn, rOut, a0, a1);

                    int base = focused ? focusColor : normalColor;
                    int alpha = focused ? Math.min(255, fillAlpha + 30) : fillAlpha;
                    alpha = Math.round(alpha * Color.alpha(base) / 255f);
                    fillPaint.setColor(withAlpha(base, alpha));
                    canvas.drawPath(path, fillPaint);

                    borderPaint.setStrokeWidth(1.6f * density);
                    int bAlpha = focused ? 255 : Math.min(200, alpha);
                    bAlpha = Math.round(bAlpha * Color.alpha(borderColor) / 255f);
                    borderPaint.setColor(withAlpha(borderColor, bAlpha));
                    canvas.drawPath(path, borderPaint);

                    if (focused) {
                        borderPaint.setStrokeWidth(2.8f * density);
                        borderPaint.setColor(focusColor);
                        canvas.drawPath(path, borderPaint);
                    }
                }
            }
            // 2) 칸 내용 (아이콘 / 아이콘+글자 / 글자)
            contentRenderer.draw(canvas, getContext(), cfg, visibleRings, bands, cx, cy, edge,
                    hoverRing, hoverSlot, textColor, focusColor, normalColor,
                    Math.max(8f, cfg.appearance.textSizeSp * scaled), density, true);
        }

        String pos = PieConfig.normalizeStatusPosition(cfg.appearance.statusPosition);
        if (PieConfig.STATUS_CENTER.equals(pos)) {
            drawClockArea(canvas, focusColor, density);
        } else if (PieStatusPill.isEdgePosition(pos)) {
            drawStatusPill(canvas, pos, focusColor, textColor, density);
        }
        // hidden 이면 아무것도 그리지 않는다
    }

    private void buildWedge(float rIn, float rOut, float a0, float a1) {
        path.reset();
        oval.set(cx - rOut, cy - rOut, cx + rOut, cy + rOut);
        path.arcTo(oval, a0, a1 - a0, true);
        oval.set(cx - rIn, cy - rIn, cx + rIn, cy + rIn);
        path.arcTo(oval, a1, -(a1 - a0), false);
        path.close();
    }

    private void drawClockArea(Canvas canvas, int focusColor, float density) {
        float rC = PieGeometry.holeRadius(bands, radiusPx);
        float dirX;
        float dirY;
        switch (edge) {
            case PieGeometry.EDGE_RIGHT:
                dirX = -1f;
                dirY = 0f;
                break;
            case PieGeometry.EDGE_BOTTOM:
                dirX = 0f;
                dirY = -1f;
                break;
            default:
                dirX = 1f;
                dirY = 0f;
                break;
        }

        if (batteryPercent >= 0) {
            float arcR = rC * 0.96f;
            oval.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR);
            float startA = PieGeometry.startDeg(edge) + 12f;
            float sweepA = PieGeometry.spanDeg(edge) - 24f;
            arcBgPaint.setColor(0x44FFFFFF);
            canvas.drawArc(oval, startA, sweepA, false, arcBgPaint);
            arcPaint.setColor(withAlpha(focusColor, Math.min(235, Color.alpha(focusColor))));
            canvas.drawArc(oval, startA, sweepA * Math.max(0, Math.min(100, batteryPercent)) / 100f, false, arcPaint);
        }

        float bx = cx + dirX * rC * 0.56f;
        float by = cy + dirY * rC * 0.56f;
        Date now = new Date();
        String time = timeFmt.format(now);
        String date = dateFmt.format(now) + (batteryPercent >= 0 ? " · " + batteryPercent + "%" : "");

        clockPaint.setColor(0xFFFFFFFF);
        clockPaint.setShadowLayer(3f * density, 0f, 1f, 0xCC000000);
        datePaint.setColor(0xFFE6EAF2);
        datePaint.setShadowLayer(3f * density, 0f, 1f, 0xCC000000);

        float timeOffset = -(clockPaint.ascent() + clockPaint.descent()) / 2f;
        canvas.drawText(time, bx, by + timeOffset - datePaint.getTextSize() * 0.55f, clockPaint);
        canvas.drawText(date, bx, by + datePaint.getTextSize() * 0.25f, datePaint);
    }

    private void drawStatusPill(Canvas canvas, String pos, int focusColor, int textColor, float density) {
        computeSafeArea();
        PieStatusPill.draw(canvas, pos, safeArea, timeFmt.format(new Date()), dateFmt.format(new Date()),
                batteryPercent, focusColor, textColor, density, 1f);
    }

    @SuppressWarnings("deprecation")
    private void computeSafeArea() {
        float w = getWidth();
        float h = getHeight();
        float top = 0f;
        float bottom = 0f;
        float left = 0f;
        float right = 0f;
        WindowInsets wi = getRootWindowInsets();
        if (wi != null) {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = wi.getInsets(WindowInsets.Type.statusBars() | WindowInsets.Type.displayCutout());
                top = bars.top;
                left = bars.left;
                right = bars.right;
                Insets nav = wi.getInsets(WindowInsets.Type.navigationBars());
                bottom = nav.bottom;
            } else {
                top = wi.getSystemWindowInsetTop();
                bottom = wi.getSystemWindowInsetBottom();
                left = wi.getSystemWindowInsetLeft();
                right = wi.getSystemWindowInsetRight();
            }
        }
        if (top <= 0f) top = dimenPx("status_bar_height", 26);
        if (bottom <= 0f) bottom = dimenPx("navigation_bar_height", 20);
        // 인셋이 0으로 보고되는 기기(제스처 내비게이션 등)에서도 최소 여백은 확보
        top = Math.max(top, Ui.dp(getContext(), 12));
        bottom = Math.max(bottom, Ui.dp(getContext(), 18));
        if (w <= 0f) w = getResources().getDisplayMetrics().widthPixels;
        if (h <= 0f) h = getResources().getDisplayMetrics().heightPixels;
        safeArea.set(left, top, w - right, h - bottom);
    }

    private float dimenPx(String name, int fallbackDp) {
        try {
            int id = getResources().getIdentifier(name, "dimen", "android");
            if (id > 0) return getResources().getDimensionPixelSize(id);
        } catch (Exception ignored) {
        }
        return Ui.dp(getContext(), fallbackDp);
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
