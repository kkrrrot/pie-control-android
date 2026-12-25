package com.wonseok.piecontrol;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.Toast;

/** 작은 공용 UI/단위 도우미 */
public final class Ui {

    private Ui() {
    }

    public static int dp(Context c, float dp) {
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }

    public static void toast(Context c, String msg) {
        if (c == null || msg == null) return;
        try {
            Toast.makeText(c.getApplicationContext(), msg, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
        }
    }

    public static GradientDrawable rounded(int fillColor, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fillColor);
        g.setCornerRadius(radiusPx);
        return g;
    }

    public static GradientDrawable circle(int fillColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fillColor);
        return g;
    }
}
