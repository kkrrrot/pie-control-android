package com.wonseok.piecontrol;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * 파이 칸에 그리는 벡터 아이콘 모음 (v1.1.0).
 * 모든 아이콘을 24×24 좌표계에 미리 정의해 두고, 요청한 크기로 확대/축소해서 그리므로
 * 어떤 해상도·파이 반지름에서도 선이 또렷하다. 색은 넘겨받은 Paint 의 color 로 입힌다(틴트).
 */
public final class PieIconRenderer {

    private static final RectF RECT = new RectF();

    private PieIconRenderer() {
    }

    /**
     * actionId 에 해당하는 아이콘을 (cx, cy) 중심, sizePx 크기 정사각형 안에 그린다.
     * stroke / fill / text 세 개의 Paint 는 내부에서 스타일·굵기를 바꿔 쓰므로 이 아이콘 전용 Paint 여야 한다.
     *
     * @return 이 id 에 맞는 아이콘을 그렸으면 true
     */
    public static boolean draw(Canvas canvas, String actionId, String param, float cx, float cy, float sizePx,
                               Paint stroke, Paint fill, Paint text) {
        if (actionId == null || actionId.isEmpty() || ActionSpec.NONE.equals(actionId)) return false;
        if (sizePx <= 0f) return false;
        float s = sizePx / 24f;
        canvas.save();
        canvas.translate(cx - sizePx / 2f, cy - sizePx / 2f);
        canvas.scale(s, s);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        stroke.setStrokeWidth(2f);
        fill.setStyle(Paint.Style.FILL);
        boolean known = drawGlyph(canvas, actionId, param, stroke, fill, text);
        canvas.restore();
        return known;
    }

    /** 24×24 좌표계 기준 stroke 굵기(2f)로 그린다. */
    private static boolean drawGlyph(Canvas c, String id, String param, Paint s, Paint f, Paint t) {
        switch (id) {
            // ------------------------------------------------ 직접 토글
            case ActionCatalog.ID_FLASHLIGHT:
                poly(c, s, true, 8f, 3f, 16f, 3f, 14.4f, 7.6f, 9.6f, 7.6f);
                rr(c, s, 9.6f, 7.6f, 14.4f, 20.4f, 2.2f);
                line(c, s, 12f, 10.6f, 12f, 13.4f);
                line(c, s, 10.2f, 5.3f, 13.8f, 5.3f);
                return true;

            case ActionCatalog.ID_AUTO_ROTATE:
                c.save();
                c.rotate(-35f, 11.6f, 13.4f);
                rr(c, s, 8.2f, 7.2f, 15.0f, 19.6f, 2f);
                c.restore();
                arc(c, s, 12f, 12f, 9.3f, 205f, 85f);
                arrowHead(c, s, 15.18f, 3.26f, 20f, 3.0f);
                arc(c, s, 12f, 12f, 9.3f, 25f, 85f);
                arrowHead(c, s, 8.82f, 20.74f, 200f, 3.0f);
                return true;

            case ActionCatalog.ID_RINGER_CYCLE:
                arc(c, s, 12f, 12f, 8.4f, -50f, 130f);
                arrowHead(c, s, 13.46f, 20.27f, 170f, 3.2f);
                arc(c, s, 12f, 12f, 8.4f, 130f, 130f);
                arrowHead(c, s, 10.54f, 3.73f, 350f, 3.2f);
                return true;

            case ActionCatalog.ID_RINGER_NORMAL:
                drawBell(c, s, 12f, 11.5f, 1f);
                return true;

            case ActionCatalog.ID_RINGER_VIBRATE:
                rr(c, s, 8f, 3.8f, 16f, 20.2f, 2.2f);
                line(c, s, 10.6f, 6.4f, 13.4f, 6.4f);
                line(c, s, 5.0f, 9f, 5.0f, 15f);
                line(c, s, 19.0f, 9f, 19.0f, 15f);
                line(c, s, 2.6f, 10.4f, 2.6f, 13.6f);
                line(c, s, 21.4f, 10.4f, 21.4f, 13.6f);
                return true;

            case ActionCatalog.ID_RINGER_SILENT:
                drawBell(c, s, 12f, 11.5f, 0.92f);
                line(c, s, 4.5f, 4f, 19.5f, 20f);
                return true;

            case ActionCatalog.ID_DND_TOGGLE:
                c.drawCircle(12f, 12f, 8.6f, s);
                line(c, s, 7.4f, 12f, 16.6f, 12f);
                return true;

            case ActionCatalog.ID_BRIGHTNESS_CYCLE:
                c.drawCircle(12f, 12f, 4.2f, f);
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    float cos = (float) Math.cos(a);
                    float sin = (float) Math.sin(a);
                    line(c, s, 12f + cos * 6.2f, 12f + sin * 6.2f, 12f + cos * 9.2f, 12f + sin * 9.2f);
                }
                return true;

            case ActionCatalog.ID_VOLUME_UI:
                poly(c, s, true, 3.6f, 9.4f, 6.4f, 9.4f, 10.2f, 6f, 10.2f, 18f, 6.4f, 14.6f, 3.6f, 14.6f);
                arc(c, s, 10.4f, 12f, 3.8f, -50f, 100f);
                arc(c, s, 10.4f, 12f, 6.8f, -50f, 100f);
                return true;

            case ActionCatalog.ID_VOLUME_PANEL:
                rr(c, s, 3.4f, 4.8f, 20.6f, 19.2f, 2.6f);
                rr(c, f, 7f, 12.2f, 9f, 16.4f, 1f);
                rr(c, f, 11f, 8.6f, 13f, 16.4f, 1f);
                rr(c, f, 15f, 10.6f, 17f, 16.4f, 1f);
                return true;

            case ActionCatalog.ID_NOTIFICATIONS_SHADE:
                line(c, s, 4f, 5.4f, 20f, 5.4f);
                line(c, s, 12f, 8f, 12f, 19.4f);
                poly(c, s, false, 8f, 15.4f, 12f, 19.4f, 16f, 15.4f);
                return true;

            case ActionCatalog.ID_QUICK_SETTINGS:
                line(c, s, 4f, 6.6f, 6.6f, 6.6f);
                line(c, s, 11.4f, 6.6f, 20f, 6.6f);
                c.drawCircle(9f, 6.6f, 2.3f, f);
                line(c, s, 4f, 12f, 12.6f, 12f);
                line(c, s, 17.4f, 12f, 20f, 12f);
                c.drawCircle(15f, 12f, 2.3f, f);
                line(c, s, 4f, 17.4f, 7.6f, 17.4f);
                line(c, s, 12.4f, 17.4f, 20f, 17.4f);
                c.drawCircle(10f, 17.4f, 2.3f, f);
                return true;

            case ActionCatalog.ID_PANEL_INTERNET:
                c.drawCircle(12f, 12f, 8.8f, s);
                oval(c, s, 12f, 12f, 4.2f, 8.8f);
                line(c, s, 3.4f, 12f, 20.6f, 12f);
                return true;

            case ActionCatalog.ID_PANEL_WIFI:
                drawWifi(c, s, f, 12f, 17.6f, 11f, 1.9f);
                return true;

            case ActionCatalog.ID_PANEL_NFC:
                poly(c, s, false, 3.4f, 18f, 3.4f, 6f, 10.2f, 18f, 10.2f, 6f);
                arc(c, s, 10.2f, 12f, 4.4f, -45f, 90f);
                arc(c, s, 10.2f, 12f, 8.6f, -45f, 90f);
                return true;

            // ------------------------------------------------ 설정 화면 바로가기
            case ActionCatalog.ID_SETTINGS_WIFI:
                drawWifi(c, s, f, 9.2f, 16.4f, 8.2f, 1.8f);
                drawGear(c, s, f, 19.1f, 18.5f, 0.52f);
                return true;

            case ActionCatalog.ID_SETTINGS_BLUETOOTH:
                c.save();
                c.translate(0.6f, 0f);
                Path bt = new Path();
                bt.moveTo(17.71f, 7.71f);
                bt.lineTo(12f, 2f);
                bt.lineTo(11f, 2f);
                bt.lineTo(11f, 9.59f);
                bt.lineTo(6.41f, 5f);
                bt.lineTo(5f, 6.41f);
                bt.lineTo(10.59f, 12f);
                bt.lineTo(5f, 17.59f);
                bt.lineTo(6.41f, 19f);
                bt.lineTo(11f, 14.41f);
                bt.lineTo(11f, 22f);
                bt.lineTo(12f, 22f);
                bt.lineTo(17.71f, 16.29f);
                bt.lineTo(13.41f, 12f);
                bt.close();
                c.drawPath(bt, f);
                c.restore();
                return true;

            case ActionCatalog.ID_SETTINGS_MOBILE_DATA:
                rr(c, f, 4f, 16f, 6.6f, 20.4f, 1f);
                rr(c, f, 8f, 12f, 10.6f, 20.4f, 1f);
                rr(c, f, 12f, 8f, 14.6f, 20.4f, 1f);
                rr(c, f, 16f, 4f, 18.6f, 20.4f, 1f);
                return true;

            case ActionCatalog.ID_SETTINGS_AIRPLANE:
                Path plane = new Path();
                plane.moveTo(21f, 16f);
                plane.lineTo(21f, 14f);
                plane.lineTo(13f, 9f);
                plane.lineTo(13f, 3.5f);
                plane.cubicTo(13f, 2.67f, 12.33f, 2f, 11.5f, 2f);
                plane.cubicTo(10.67f, 2f, 10f, 2.67f, 10f, 3.5f);
                plane.lineTo(10f, 9f);
                plane.lineTo(2f, 14f);
                plane.lineTo(2f, 16f);
                plane.lineTo(10f, 13.5f);
                plane.lineTo(10f, 19f);
                plane.lineTo(8f, 20.5f);
                plane.lineTo(8f, 22f);
                plane.lineTo(11.5f, 21f);
                plane.lineTo(15f, 22f);
                plane.lineTo(15f, 20.5f);
                plane.lineTo(13f, 19f);
                plane.lineTo(13f, 13.5f);
                plane.close();
                c.drawPath(plane, f);
                return true;

            case ActionCatalog.ID_SETTINGS_HOTSPOT:
                c.drawCircle(12f, 12f, 2.2f, f);
                arc(c, s, 12f, 12f, 5.0f, -55f, 110f);
                arc(c, s, 12f, 12f, 5.0f, 125f, 110f);
                arc(c, s, 12f, 12f, 8.8f, -55f, 110f);
                arc(c, s, 12f, 12f, 8.8f, 125f, 110f);
                return true;

            case ActionCatalog.ID_SETTINGS_LOCATION:
                c.drawCircle(12f, 9.4f, 5.2f, s);
                line(c, s, 8.5f, 13.2f, 12f, 21.4f);
                line(c, s, 15.5f, 13.2f, 12f, 21.4f);
                c.drawCircle(12f, 9.4f, 2f, f);
                return true;

            case ActionCatalog.ID_SETTINGS_DISPLAY:
                rr(c, s, 3.4f, 5f, 20.6f, 16.6f, 2.2f);
                line(c, s, 12f, 16.6f, 12f, 20.4f);
                line(c, s, 8.6f, 20.4f, 15.4f, 20.4f);
                c.drawCircle(12f, 10.8f, 3f, s);
                RECT.set(9f, 7.8f, 15f, 13.8f);
                c.drawArc(RECT, 90f, 180f, true, f);
                return true;

            case ActionCatalog.ID_SETTINGS_SOUND:
                poly(c, s, true, 3.4f, 9.4f, 5.8f, 9.4f, 9.2f, 6.2f, 9.2f, 17.8f, 5.8f, 14.6f, 3.4f, 14.6f);
                arc(c, s, 9.4f, 12f, 3.4f, -50f, 100f);
                drawGear(c, s, f, 19.0f, 18.4f, 0.56f);
                return true;

            case ActionCatalog.ID_SETTINGS_BATTERY:
                rr(c, s, 3.4f, 7f, 18.4f, 17f, 2.2f);
                rr(c, f, 19.6f, 10f, 21.6f, 14f, 1f);
                rr(c, f, 5.8f, 9.4f, 13f, 14.6f, 1f);
                return true;

            case ActionCatalog.ID_SETTINGS_APPS:
                rr(c, f, 4f, 4f, 10.6f, 10.6f, 2.2f);
                rr(c, s, 4f, 4f, 10.6f, 10.6f, 2.2f);
                rr(c, s, 13.4f, 4f, 20f, 10.6f, 2.2f);
                rr(c, s, 4f, 13.4f, 10.6f, 20f, 2.2f);
                rr(c, f, 13.4f, 13.4f, 20f, 20f, 2.2f);
                rr(c, s, 13.4f, 13.4f, 20f, 20f, 2.2f);
                return true;

            case ActionCatalog.ID_SETTINGS_NOTIFICATIONS:
                drawBell(c, s, 9.0f, 9.6f, 0.72f);
                drawGear(c, s, f, 19.2f, 18.9f, 0.52f);
                return true;

            case ActionCatalog.ID_SETTINGS_DATETIME:
                c.drawCircle(12f, 12f, 8.6f, s);
                line(c, s, 12f, 12f, 12f, 7.2f);
                line(c, s, 12f, 12f, 15.8f, 14.2f);
                return true;

            case ActionCatalog.ID_SETTINGS_ACCESSIBILITY:
                c.drawCircle(12f, 5f, 2.2f, f);
                line(c, s, 4.4f, 9f, 19.6f, 9f);
                line(c, s, 12f, 9f, 12f, 14.4f);
                line(c, s, 12f, 14.4f, 8.4f, 20.6f);
                line(c, s, 12f, 14.4f, 15.6f, 20.6f);
                return true;

            case ActionCatalog.ID_SETTINGS_DEVELOPER:
                poly(c, s, false, 8.4f, 7f, 3.4f, 12f, 8.4f, 17f);
                poly(c, s, false, 15.6f, 7f, 20.6f, 12f, 15.6f, 17f);
                line(c, s, 13.6f, 5.4f, 10.4f, 18.6f);
                return true;

            case ActionCatalog.ID_SETTINGS_MAIN:
                drawGear(c, s, f, 12f, 12f, 1f);
                return true;

            // ------------------------------------------------ 내비게이션
            case ActionCatalog.ID_NAV_BACK:
                line(c, s, 19f, 12f, 5.6f, 12f);
                poly(c, s, false, 11.8f, 5.6f, 5.4f, 12f, 11.8f, 18.4f);
                return true;

            case ActionCatalog.ID_NAV_HOME:
                poly(c, s, true, 3.4f, 11.6f, 12f, 4f, 20.6f, 11.6f);
                poly(c, s, false, 5.6f, 10.2f, 5.6f, 20f, 18.4f, 20f, 18.4f, 10.2f);
                poly(c, s, false, 10f, 20f, 10f, 14.6f, 14f, 14.6f, 14f, 20f);
                return true;

            case ActionCatalog.ID_NAV_RECENTS:
                rr(c, s, 8f, 4f, 20f, 15.6f, 2.4f);
                rr(c, s, 4f, 8.4f, 16f, 20f, 2.4f);
                return true;

            case ActionCatalog.ID_NAV_LOCK:
                rr(c, s, 5.4f, 10.8f, 18.6f, 20.2f, 2.6f);
                arc(c, s, 12f, 10.6f, 4.2f, 180f, 180f);
                c.drawCircle(12f, 14.6f, 1.4f, f);
                line(c, s, 12f, 15.4f, 12f, 17.6f);
                return true;

            case ActionCatalog.ID_NAV_POWER:
                arc(c, s, 12f, 12.8f, 7.2f, -50f, 280f);
                line(c, s, 12f, 3f, 12f, 11.8f);
                return true;

            case ActionCatalog.ID_NAV_SPLIT:
                rr(c, s, 3.4f, 5f, 11.2f, 19f, 2f);
                rr(c, s, 12.8f, 5f, 20.6f, 19f, 2f);
                return true;

            case ActionCatalog.ID_NAV_SCREENSHOT:
                poly(c, s, false, 4f, 9f, 4f, 4f, 9f, 4f);
                poly(c, s, false, 15f, 4f, 20f, 4f, 20f, 9f);
                poly(c, s, false, 20f, 15f, 20f, 20f, 15f, 20f);
                poly(c, s, false, 9f, 20f, 4f, 20f, 4f, 15f);
                c.drawCircle(12f, 12f, 2.6f, s);
                return true;

            // ------------------------------------------------ 카카오톡
            case ActionCatalog.ID_KAKAO_ROOM: {
                rr(c, s, 3.4f, 4.4f, 20.6f, 16.2f, 4f);
                line(c, s, 8.6f, 16.2f, 7.2f, 20.2f);
                line(c, s, 7.2f, 20.2f, 12.4f, 16.2f);
                String initial = firstChar(param);
                if (initial != null) {
                    t.setTextAlign(Paint.Align.CENTER);
                    t.setTypeface(Typeface.DEFAULT_BOLD);
                    t.setTextSize(8.6f);
                    float off = -(t.ascent() + t.descent()) / 2f;
                    c.drawText(initial, 12f, 10.4f + off, t);
                } else {
                    c.drawCircle(8f, 10.3f, 1.25f, f);
                    c.drawCircle(12f, 10.3f, 1.25f, f);
                    c.drawCircle(16f, 10.3f, 1.25f, f);
                }
                return true;
            }

            case ActionCatalog.ID_KAKAO_URL: {
                // 체인 링크 (머티리얼 link 글리프)
                Path left = new Path();
                left.moveTo(3.9f, 12f);
                left.cubicTo(3.9f, 10.29f, 5.29f, 8.9f, 7f, 8.9f);
                left.lineTo(11f, 8.9f);
                left.lineTo(11f, 7f);
                left.lineTo(7f, 7f);
                left.cubicTo(4.24f, 7f, 2f, 9.24f, 2f, 12f);
                left.cubicTo(2f, 14.76f, 4.24f, 17f, 7f, 17f);
                left.lineTo(11f, 17f);
                left.lineTo(11f, 15.1f);
                left.lineTo(7f, 15.1f);
                left.cubicTo(5.29f, 15.1f, 3.9f, 13.71f, 3.9f, 12f);
                left.close();
                c.drawPath(left, f);
                Path right = new Path();
                right.moveTo(13f, 8.9f);
                right.lineTo(17f, 8.9f);
                right.cubicTo(18.71f, 8.9f, 20.1f, 10.29f, 20.1f, 12f);
                right.cubicTo(20.1f, 13.71f, 18.71f, 15.1f, 17f, 15.1f);
                right.lineTo(13f, 15.1f);
                right.lineTo(13f, 17f);
                right.lineTo(17f, 17f);
                right.cubicTo(19.76f, 17f, 22f, 14.76f, 22f, 12f);
                right.cubicTo(22f, 9.24f, 19.76f, 7f, 17f, 7f);
                right.lineTo(13f, 7f);
                right.close();
                c.drawPath(right, f);
                c.drawRect(8f, 11.1f, 16f, 12.9f, f);
                return true;
            }

            case ActionCatalog.ID_KAKAO_APP: {
                Path bubble = new Path();
                RECT.set(3.4f, 4.4f, 20.6f, 16.2f);
                bubble.addRoundRect(RECT, 4f, 4f, Path.Direction.CW);
                bubble.moveTo(8.6f, 15.6f);
                bubble.lineTo(7.2f, 20.4f);
                bubble.lineTo(12.6f, 15.6f);
                bubble.close();
                c.drawPath(bubble, f);
                return true;
            }

            // ------------------------------------------------ 웹 / 앱
            case ActionCatalog.ID_WEB:
                rr(c, s, 3f, 4.6f, 21f, 19.4f, 2.6f);
                line(c, s, 3.4f, 9f, 20.6f, 9f);
                c.drawCircle(6.2f, 6.8f, 0.9f, f);
                c.drawCircle(9f, 6.8f, 0.9f, f);
                line(c, s, 6.2f, 13.2f, 15.4f, 13.2f);
                line(c, s, 6.2f, 16.2f, 12.2f, 16.2f);
                return true;

            case ActionCatalog.ID_APP:
                rr(c, s, 4f, 4f, 20f, 20f, 4.4f);
                line(c, s, 10.4f, 13.6f, 16.6f, 7.4f);
                poly(c, s, false, 12.2f, 7.4f, 16.6f, 7.4f, 16.6f, 11.8f);
                return true;

            default:
                return false;
        }
    }

    // ------------------------------------------------------------ 공용 글리프 조각

    private static void drawBell(Canvas c, Paint s, float cx, float cy, float scale) {
        c.save();
        c.translate(cx, cy);
        c.scale(scale, scale);
        c.translate(-12f, -11.5f);
        float oldW = s.getStrokeWidth();
        s.setStrokeWidth(2f / scale);
        arc(c, s, 12f, 8.4f, 4.6f, 180f, 180f);
        poly(c, s, false, 7.4f, 8.4f, 7.4f, 12.4f, 4.6f, 17f, 19.4f, 17f, 16.6f, 12.4f, 16.6f, 8.4f);
        line(c, s, 12f, 3.4f, 12f, 3.9f);
        arc(c, s, 12f, 17.1f, 2.3f, 0f, 180f);
        s.setStrokeWidth(oldW);
        c.restore();
    }

    private static void drawWifi(Canvas c, Paint s, Paint f, float cx, float baseY, float rBig, float dotR) {
        arc(c, s, cx, baseY, rBig, 225f, 90f);
        arc(c, s, cx, baseY, rBig * 0.58f, 225f, 90f);
        c.drawCircle(cx, baseY, dotR, f);
    }

    private static void drawGear(Canvas c, Paint s, Paint f, float cx, float cy, float scale) {
        for (int i = 0; i < 8; i++) {
            c.save();
            c.rotate(i * 45f, cx, cy);
            RECT.set(cx - 1.35f * scale, cy - 9.2f * scale, cx + 1.35f * scale, cy - 5.6f * scale);
            c.drawRoundRect(RECT, 0.6f * scale, 0.6f * scale, f);
            c.restore();
        }
        float oldW = s.getStrokeWidth();
        s.setStrokeWidth(2f * scale);
        c.drawCircle(cx, cy, 6.3f * scale, s);
        c.drawCircle(cx, cy, 2.5f * scale, s);
        s.setStrokeWidth(oldW);
    }

    private static void arrowHead(Canvas c, Paint p, float tipX, float tipY, float dirDeg, float len) {
        double back = Math.toRadians(dirDeg + 180);
        for (int sign = -1; sign <= 1; sign += 2) {
            double a = back + Math.toRadians(sign * 30);
            c.drawLine(tipX, tipY,
                    tipX + (float) Math.cos(a) * len,
                    tipY + (float) Math.sin(a) * len, p);
        }
    }

    private static void arc(Canvas c, Paint p, float cx, float cy, float r, float start, float sweep) {
        RECT.set(cx - r, cy - r, cx + r, cy + r);
        c.drawArc(RECT, start, sweep, false, p);
    }

    private static void oval(Canvas c, Paint p, float cx, float cy, float rx, float ry) {
        RECT.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(RECT, p);
    }

    private static void rr(Canvas c, Paint p, float l, float top, float r, float b, float rad) {
        RECT.set(l, top, r, b);
        c.drawRoundRect(RECT, rad, rad, p);
    }

    private static void poly(Canvas c, Paint p, boolean close, float... pts) {
        Path path = new Path();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i + 1 < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        if (close) path.close();
        c.drawPath(path, p);
    }

    private static void line(Canvas c, Paint p, float x1, float y1, float x2, float y2) {
        c.drawLine(x1, y1, x2, y2, p);
    }

    private static String firstChar(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.isEmpty()) return null;
        return new String(Character.toChars(t.codePointAt(0)));
    }
}
