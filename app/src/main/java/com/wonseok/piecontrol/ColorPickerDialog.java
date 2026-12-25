package com.wonseok.piecontrol;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 색상 선택: 프리셋 스와치 + HEX 입력 */
public final class ColorPickerDialog {

    public interface Callback {
        void onColor(int color);
    }

    private static final int[] PRESETS = {
            0xFF3D8BFD, 0xFF22D3EE, 0xFF14B8A6, 0xFF37C871,
            0xFFFACC15, 0xFFFFB454, 0xFFF97316, 0xFFFF6B6B,
            0xFFF472B6, 0xFFA78BFA, 0xFF8B5CF6, 0xFF6366F1,
            0xFFF2F4F8, 0xFF9AA3B5, 0xFF5A637A, 0xFF2B2D3A,
            0xFF1F2937, 0xFF111827, 0xFF2F6FD0, 0xFF1E40AF
    };

    private ColorPickerDialog() {
    }

    public static void show(Context ctx, String title, int current, Callback cb) {
        final int[] picked = {current | 0xFF000000};

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(ctx, 20);
        root.setPadding(pad, Ui.dp(ctx, 8), pad, 0);

        // 미리보기 원 + HEX
        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        final View preview = new View(ctx);
        preview.setBackground(Ui.circle(picked[0]));
        top.addView(preview, new LinearLayout.LayoutParams(Ui.dp(ctx, 44), Ui.dp(ctx, 44)));

        final EditText hex = new EditText(ctx);
        hex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        hex.setSingleLine(true);
        hex.setText(PieConfig.colorHex(picked[0]));
        hex.setTextColor(0xFFF2F4F8);
        hex.setTextSize(14f);
        hex.setBackgroundResource(R.drawable.bg_input);
        hex.setPadding(Ui.dp(ctx, 12), 0, Ui.dp(ctx, 12), 0);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, Ui.dp(ctx, 44), 1f);
        hlp.leftMargin = Ui.dp(ctx, 12);
        top.addView(hex, hlp);
        root.addView(top);

        // 프리셋 4열
        for (int row = 0; row < PRESETS.length / 4; row++) {
            LinearLayout line = new LinearLayout(ctx);
            line.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams lineLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lineLp.topMargin = Ui.dp(ctx, 14);
            for (int col = 0; col < 4; col++) {
                final int color = PRESETS[row * 4 + col];
                View sw = new View(ctx);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(color);
                g.setStroke(Ui.dp(ctx, 1.5f), 0x33FFFFFF);
                sw.setBackground(g);
                sw.setClickable(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(ctx, 40), 1f);
                lp.leftMargin = Ui.dp(ctx, 8);
                lp.rightMargin = Ui.dp(ctx, 8);
                sw.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        picked[0] = color | 0xFF000000;
                        preview.setBackground(Ui.circle(picked[0]));
                        hex.setText(PieConfig.colorHex(picked[0]));
                        hex.setSelection(hex.getText().length());
                    }
                });
                line.addView(sw, lp);
            }
            root.addView(line, lineLp);
        }

        AlertDialog.Builder b = new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(root)
                .setPositiveButton("적용", null)
                .setNegativeButton("취소", null);
        final AlertDialog dialog = b.create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s = hex.getText().toString().trim();
                if (!s.startsWith("#")) s = "#" + s;
                int c;
                try {
                    c = Color.parseColor(s);
                } catch (Exception e) {
                    Ui.toast(ctx, "HEX 색상은 #RRGGBB 형식으로 입력해 주세요 (예: #3D8BFD)");
                    return;
                }
                cb.onColor(c | 0xFF000000);
                dialog.dismiss();
            }
        });
    }
}
