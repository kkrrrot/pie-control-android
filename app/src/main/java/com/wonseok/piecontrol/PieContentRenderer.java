package com.wonseok.piecontrol;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 파이 칸 내용(아이콘 / 아이콘+글자 / 글자)을 그리는 공용 렌더러.
 * 오버레이(PieMenuView)와 설정 미리보기(PiePreviewView)가 똑같은 결과를 내도록 둘 다 이 클래스를 쓴다.
 */
public final class PieContentRenderer {

    private final Paint iconStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Map<String, Bitmap> iconCache = new HashMap<>();
    private final RectF dst = new RectF();

    public PieContentRenderer() {
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        labelPaint.setStyle(Paint.Style.FILL);
        iconText.setTextAlign(Paint.Align.CENTER);
        iconText.setTypeface(Typeface.DEFAULT_BOLD);
        iconText.setStyle(Paint.Style.FILL);
        iconStroke.setStrokeCap(Paint.Cap.ROUND);
        iconStroke.setStrokeJoin(Paint.Join.ROUND);
    }

    /**
     * 보이는 모든 링의 칸 내용을 그린다.
     *
     * @param hoverRing 포커스된 링 인덱스(없으면 -1)
     * @param hoverSlot 포커스된 칸 인덱스(없으면 -1)
     */
    public void draw(Canvas canvas, Context ctx, PieConfig cfg, List<Integer> visibleRings,
                     PieGeometry.Band[] bands, float cx, float cy, int edge,
                     int hoverRing, int hoverSlot, int textColor, int focusColor, int normalColor,
                     float textSizePx, float density, boolean shadow) {
        if (cfg == null || bands == null || visibleRings == null || ctx == null) return;

        String mode = PieConfig.normalizeDisplayMode(cfg.appearance.slotDisplayMode);
        float start = PieGeometry.startDeg(edge);
        float span = PieGeometry.spanDeg(edge);
        float minIcon = 10f * density;
        float maxIcon = 38f * density;

        labelPaint.setTextSize(textSizePx);
        if (shadow) {
            labelPaint.setShadowLayer(2.5f * density, 0f, 1f, 0xAA000000);
        } else {
            labelPaint.clearShadowLayer();
        }

        for (int bi = 0; bi < bands.length && bi < visibleRings.size(); bi++) {
            int ringIdx = visibleRings.get(bi);
            PieConfig.Ring ring = cfg.rings[ringIdx];
            int count = ring.slotCount;
            if (count <= 0) continue;
            float sweep = span / count;
            float sweepRad = (float) Math.toRadians(sweep);
            float rIn = bands[bi].inner;
            float rOut = bands[bi].outer;
            float thick = rOut - rIn;
            float rMid = (rIn + rOut) * 0.5f;
            float arcLen = rMid * sweepRad * 0.80f;

            for (int i = 0; i < count; i++) {
                PieConfig.Slot slot = ring.slots[i];
                ActionSpec spec = slot == null ? null : slot.tap;
                if (spec == null || spec.isNone()) continue;

                boolean focused = (ringIdx == hoverRing && i == hoverSlot);
                int bg = focused ? focusColor : normalColor;
                int tint = pickTint(textColor, bg);

                double rad = Math.toRadians(start + (i + 0.5f) * sweep);
                float tx = cx + (float) (Math.cos(rad) * rMid);
                float ty = cy + (float) (Math.sin(rad) * rMid);

                if (PieConfig.MODE_ICON_ONLY.equals(mode)) {
                    float iconSize = Math.min(thick * 0.62f, arcLen * 0.78f);
                    iconSize = Math.max(minIcon, Math.min(maxIcon, iconSize));
                    drawSlotIcon(canvas, ctx, spec, tx, ty, iconSize, tint);
                } else if (PieConfig.MODE_TEXT_ONLY.equals(mode)) {
                    String label = spec.shortLabel(ctx);
                    if (label.isEmpty()) continue;
                    labelPaint.setTextSize(textSizePx);
                    float off = -(labelPaint.ascent() + labelPaint.descent()) / 2f;
                    labelPaint.setColor(tint);
                    canvas.drawText(label, tx, ty + off, labelPaint);
                } else {
                    // 아이콘 + 글자
                    float labelSize = Math.min(textSizePx, Math.max(8f * density, thick * 0.27f));
                    labelPaint.setTextSize(labelSize);
                    Paint.FontMetrics fm = labelPaint.getFontMetrics();
                    float textH = fm.descent - fm.ascent;
                    float iconSize = Math.min(thick * 0.50f, arcLen * 0.62f);
                    iconSize = Math.min(iconSize, thick * 0.90f - textH - 2f * density);
                    iconSize = Math.max(minIcon, Math.min(maxIcon, iconSize));
                    float gap = 1.5f * density;
                    float total = iconSize + gap + textH;
                    float top = ty - total / 2f;
                    drawSlotIcon(canvas, ctx, spec, tx, top + iconSize / 2f, iconSize, tint);
                    labelPaint.setColor(tint);
                    canvas.drawText(spec.shortLabel(ctx), tx, top + iconSize + gap - fm.ascent, labelPaint);
                }
            }
        }
    }

    private void drawSlotIcon(Canvas canvas, Context ctx, ActionSpec spec, float cx, float cy, float size, int tint) {
        if (ActionCatalog.ID_APP.equals(spec.id) && spec.param != null && !spec.param.isEmpty()) {
            Bitmap bmp = getAppIcon(ctx, spec.param);
            if (bmp != null) {
                dst.set(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f);
                canvas.drawBitmap(bmp, null, dst, bmpPaint);
                return;
            }
        }
        iconStroke.setColor(tint);
        iconFill.setColor(tint);
        iconText.setColor(tint);
        boolean drawn = PieIconRenderer.draw(canvas, spec.id, spec.param, cx, cy, size,
                iconStroke, iconFill, iconText);
        if (!drawn) {
            // 알 수 없는 동작 → 기본 앱 상자 아이콘
            PieIconRenderer.draw(canvas, ActionCatalog.ID_APP, "", cx, cy, size,
                    iconStroke, iconFill, iconText);
        }
    }

    private Bitmap getAppIcon(Context ctx, String pkg) {
        Bitmap cached = iconCache.get(pkg);
        if (cached != null) return cached;
        try {
            Drawable d = ctx.getPackageManager().getApplicationIcon(pkg);
            int sz = 128;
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

    /** 배경(칸 색)과 대비가 충분하면 사용자가 고른 글자/아이콘 색을, 부족하면 흰색/검정 중 잘 보이는 쪽을 쓴다. */
    public static int pickTint(int preferred, int background) {
        int pref = withAlpha(preferred, 255);
        if (contrast(pref, background) >= 2.4) return pref;
        int white = 0xFFFFFFFF;
        int black = 0xFF000000;
        return contrast(white, background) >= contrast(black, background) ? white : black;
    }

    private static double contrast(int a, int b) {
        double la = luminance(a);
        double lb = luminance(b);
        double hi = Math.max(la, lb);
        double lo = Math.min(la, lb);
        return (hi + 0.05) / (lo + 0.05);
    }

    private static double luminance(int color) {
        double r = linear(Color.red(color) / 255.0);
        double g = linear(Color.green(color) / 255.0);
        double b = linear(Color.blue(color) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linear(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(color), Color.green(color), Color.blue(color));
    }
}
