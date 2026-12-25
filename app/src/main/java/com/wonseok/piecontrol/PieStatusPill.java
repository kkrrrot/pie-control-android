package com.wonseok.piecontrol;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.BatteryManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 시간·날짜·배터리 표시 (v1.1.0).
 * statusPosition 이 top_* / bottom_* 일 때 화면 가장자리에 둥근 반투명 알약을 그리고,
 * center 일 때는 파이 중앙(구멍) 영역에, hidden 일 때는 아무것도 그리지 않는다.
 * 오버레이(PieMenuView)와 미리보기(PiePreviewView)가 같은 draw() 를 공유한다.
 */
public final class PieStatusPill {

    private PieStatusPill() {
    }

    public static boolean isEdgePosition(String pos) {
        if (pos == null) return false;
        switch (PieConfig.normalizeStatusPosition(pos)) {
            case PieConfig.STATUS_TOP_LEFT:
            case PieConfig.STATUS_TOP_CENTER:
            case PieConfig.STATUS_TOP_RIGHT:
            case PieConfig.STATUS_BOTTOM_LEFT:
            case PieConfig.STATUS_BOTTOM_CENTER:
            case PieConfig.STATUS_BOTTOM_RIGHT:
                return true;
            default:
                return false;
        }
    }

    public static String currentTime() {
        return new SimpleDateFormat("HH:mm", Locale.KOREA).format(new Date());
    }

    public static String currentDate() {
        return new SimpleDateFormat("M/d (E)", Locale.KOREA).format(new Date());
    }

    /** 현재 배터리 잔량(%). 읽지 못하면 -1 */
    public static int readBatteryPercent(Context ctx) {
        if (ctx == null) return -1;
        try {
            Intent battery = ctx.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery == null) return -1;
            int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level < 0 || scale <= 0) return -1;
            return Math.round(level * 100f / scale);
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * 알약(pill) 모양의 시간·날짜·배터리 표시를 area(안전 영역)의 지정된 모서리/가장자리에 그린다.
     *
     * @param area  상태바·내비게이션바를 제외한 안전 영역 (화면 좌표)
     * @param scale 미리보기에서는 1보다 작게(예: 0.6), 실제 오버레이에서는 1
     */
    public static void draw(Canvas canvas, String position, RectF area, String time, String date, int batteryPercent,
                            int accentColor, int textColor, float density, float scale) {
        String pos = PieConfig.normalizeStatusPosition(position);
        if (!isEdgePosition(pos)) return;
        if (area == null || area.width() <= 0 || area.height() <= 0) return;
        if (time == null) time = currentTime();
        if (date == null) date = currentDate();

        float u = density * scale;
        float edgeMargin = 8f * u;
        float padH = 12f * u;

        Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        timePaint.setTypeface(Typeface.DEFAULT_BOLD);
        timePaint.setTextSize(14.5f * u);
        timePaint.setColor(withAlpha(textColor, 255));

        Paint datePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        datePaint.setTextSize(10.5f * u);
        datePaint.setColor(withAlpha(textColor, 215));

        Paint battTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        battTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        battTextPaint.setTextSize(11f * u);
        battTextPaint.setColor(withAlpha(textColor, 255));

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(0xE611141C);

        float gap = 7f * u;
        float battIconW = 17f * u;
        float battIconH = 9.5f * u;
        float battCapW = 2.8f * u;
        String battStr = batteryPercent >= 0 ? batteryPercent + "%" : "";
        float wBatt = batteryPercent >= 0 ? battIconW + battCapW + 3.5f * u + battTextPaint.measureText(battStr) : 0f;

        float wTime = timePaint.measureText(time);
        float wDate = datePaint.measureText(date);
        float pillW = padH * 2f + wTime + gap + wDate + (batteryPercent >= 0 ? gap + wBatt : 0f);
        float pillH = 30f * u;

        // 화면(영역)이 너무 좁으면 알약 폭을 줄인다 (미리보기 등)
        boolean top = pos.startsWith("top_");
        float x;
        if (pos.endsWith("_left")) {
            x = area.left + edgeMargin;
        } else if (pos.endsWith("_right")) {
            x = area.right - edgeMargin - pillW;
        } else {
            x = area.centerX() - pillW / 2f;
        }
        float y = top ? area.top + edgeMargin : area.bottom - edgeMargin - pillH;
        // 영역 밖으로 벗어나지 않게 보정
        if (x < area.left) x = area.left;
        if (x + pillW > area.right) x = Math.max(area.left, area.right - pillW);
        if (y < area.top) y = area.top;
        if (y + pillH > area.bottom) y = Math.max(area.top, area.bottom - pillH);

        RectF pill = new RectF(x, y, x + pillW, y + pillH);
        float rad = pillH / 2f;
        canvas.drawRoundRect(pill, rad, rad, bgPaint);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(1.1f * u);
        stroke.setColor(withAlpha(accentColor, 170));
        canvas.drawRoundRect(pill, rad, rad, stroke);

        float cy = pill.centerY();
        float cur = x + padH;

        float timeBase = cy - (timePaint.ascent() + timePaint.descent()) / 2f;
        canvas.drawText(time, cur, timeBase, timePaint);
        cur += wTime + gap;

        float dateBase = cy - (datePaint.ascent() + datePaint.descent()) / 2f + 0.5f * u;
        canvas.drawText(date, cur, dateBase, datePaint);
        cur += wDate;

        if (batteryPercent >= 0) {
            cur += gap;
            float bx = cur;
            float by = cy - battIconH / 2f;
            Paint bodyStroke = new Paint(stroke);
            bodyStroke.setStrokeWidth(1.3f * u);
            bodyStroke.setColor(withAlpha(textColor, 225));
            RectF body = new RectF(bx, by, bx + battIconW, by + battIconH);
            canvas.drawRoundRect(body, 2.2f * u, 2.2f * u, bodyStroke);

            Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            capPaint.setColor(withAlpha(textColor, 225));
            float capH = battIconH * 0.42f;
            canvas.drawRoundRect(new RectF(bx + battIconW + 0.6f * u, cy - capH / 2f,
                    bx + battIconW + 0.6f * u + battCapW * 0.8f, cy + capH / 2f), 0.8f * u, 0.8f * u, capPaint);

            int pct = Math.max(0, Math.min(100, batteryPercent));
            float innerW = (battIconW - 3f * u) * pct / 100f;
            if (innerW > 0.4f * u) {
                Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                fillPaint.setColor(pct <= 15 ? 0xFFFF6B6B : withAlpha(accentColor, 255));
                canvas.drawRoundRect(new RectF(bx + 1.5f * u, by + 1.5f * u,
                        bx + 1.5f * u + innerW, by + battIconH - 1.5f * u), 0.9f * u, 0.9f * u, fillPaint);
            }
            cur += battIconW + battCapW;
            cur += 3.5f * u;
            float bBase = cy - (battTextPaint.ascent() + battTextPaint.descent()) / 2f;
            canvas.drawText(battStr, cur, bBase, battTextPaint);
        }
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(color), Color.green(color), Color.blue(color));
    }
}
