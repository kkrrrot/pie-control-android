package com.wonseok.piecontrol;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint clockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final RectF iconDst = new RectF();
    private final Path path = new Path();
    private final Map<String, Bitmap> iconCache = new HashMap<>();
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
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setStyle(Paint.Style.FILL);
        clockPaint.setTextAlign(Paint.Align.CENTER);
        clockPaint.setTypeface(Typeface.DEFAULT_BOLD);
        clockPaint.setStyle(Paint.Style.FILL);
        datePaint.setTextAlign(Paint.Align.CENTER);
        datePaint.setStyle(Paint.Style.FILL);
        arcBgPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStyle(Paint.Style.FILL);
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
        textPaint.setTextSize(Math.max(8f, cfg.appearance.textSizeSp * scaled));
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
                    fillPaint.setColor(withAlpha(base, alpha));
                    canvas.drawPath(path, fillPaint);

                    borderPaint.setStrokeWidth(1.6f * density);
                    borderPaint.setColor(withAlpha(borderColor, focused ? 255 : Math.min(200, alpha)));
                    canvas.drawPath(path, borderPaint);

                    if (focused) {
                        borderPaint.setStrokeWidth(2.8f * density);
                        borderPaint.setColor(withAlpha(focusColor, 255));
                        canvas.drawPath(path, borderPaint);
                    }
                }
            }
            // 2) 칸 내용 (라벨 / 앱 아이콘)
            float textOffset = -(textPaint.ascent() + textPaint.descent()) / 2f;
            for (int bi = 0; bi < bands.length; bi++) {
                int ringIdx = visibleRings.get(bi);
                PieConfig.Ring ring = cfg.rings[ringIdx];
                int count = ring.slotCount;
                if (count <= 0) continue;
                float sweep = span / count;
                float rMid = (bands[bi].inner + bands[bi].outer) * 0.5f;
                for (int i = 0; i < count; i++) {
                    ActionSpec spec = ring.slots[i].tap;
                    if (spec == null || spec.isNone()) continue;
                    float midDeg = start + (i + 0.5f) * sweep;
                    double rad = Math.toRadians(midDeg);
                    float tx = cx + (float) (Math.cos(rad) * rMid);
                    float ty = cy + (float) (Math.sin(rad) * rMid);

                    if (ActionCatalog.ID_APP.equals(spec.id) && spec.param != null && !spec.param.isEmpty()) {
                        Bitmap bmp = getAppIcon(spec.param);
                        if (bmp != null) {
                            float size = textPaint.getTextSize() * 1.9f;
                            iconDst.set(tx - size / 2f, ty - size / 2f, tx + size / 2f, ty + size / 2f);
                            canvas.drawBitmap(bmp, null, iconDst, iconPaint);
                            continue;
                        }
                    }
                    String label = spec.shortLabel(getContext());
                    if (label.isEmpty()) continue;
                    textPaint.setColor(withAlpha(textColor, 255));
                    textPaint.setShadowLayer(2.5f * density, 0f, 1f, 0xAA000000);
                    canvas.drawText(label, tx, ty + textOffset, textPaint);
                }
            }
        }

        if (cfg.appearance.showClockArc) drawClockArea(canvas, focusColor, density);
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
            float startA = PieGeometry.startDeg(edge) + 6f;
            float sweepA = PieGeometry.spanDeg(edge) - 12f;
            arcBgPaint.setColor(0x44FFFFFF);
            canvas.drawArc(oval, startA, sweepA, false, arcBgPaint);
            arcPaint.setColor(withAlpha(focusColor, 235));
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

    private Bitmap getAppIcon(String pkg) {
        Bitmap cached = iconCache.get(pkg);
        if (cached != null) return cached;
        try {
            Drawable d = getContext().getPackageManager().getApplicationIcon(pkg);
            int sz = 96;
            Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            d.setBounds(0, 0, sz, sz);
            d.draw(c);
            if (iconCache.size() > 64) iconCache.clear();
            iconCache.put(pkg, bmp);
            return bmp;
        } catch (Exception e) {
            return null;
        }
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
