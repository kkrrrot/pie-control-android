package com.wonseok.piecontrol;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** 동작 선택 목록 등에 쓰는 작은 벡터 아이콘 뷰 (v1.1.0) */
public class ActionIconView extends View {

    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String actionId = ActionSpec.NONE;
    private String param = "";
    private int color = 0xFF9CC2FF;

    public ActionIconView(Context context) {
        super(context);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.DEFAULT_BOLD);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setIcon(String actionId, String param, int color) {
        this.actionId = actionId == null ? ActionSpec.NONE : actionId;
        this.param = param == null ? "" : param;
        this.color = color;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        float size = Math.min(w, h) * 0.62f;
        stroke.setColor(color);
        fill.setColor(color);
        text.setColor(color);
        PieIconRenderer.draw(canvas, actionId, param, w / 2f, h / 2f, size, stroke, fill, text);
    }
}
