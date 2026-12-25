package com.wonseok.piecontrol;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/**
 * 색상 선택 다이얼로그 (v1.1.0).
 * - HSV 색상 휠: 휠을 누르거나 드래그해서 색상·채도 선택
 * - 밝기(Value) 슬라이더 / 투명도(Alpha) 슬라이더
 * - HEX 코드 입력(#RRGGBB 또는 #AARRGGBB) — 휠·슬라이더와 양방향 동기화, 잘못된 값은 인라인 안내
 * - 변경 전 / 새 색상 미리보기 + 빠른 선택 프리셋
 */
public final class ColorPickerDialog {

    public interface Callback {
        void onColor(int color);
    }

    private static final int[] PRESETS = {
            0xFF3D8BFD, 0xFF22D3EE, 0xFF14B8A6, 0xFF37C871, 0xFFFACC15,
            0xFFFFB454, 0xFFF97316, 0xFFFF6B6B, 0xFFF472B6, 0xFFA78BFA,
            0xFF8B5CF6, 0xFF6366F1, 0xFFF2F4F8, 0xFF9AA3B5, 0xFF5A637A,
            0xFF2B2D3A, 0xFF1F2937, 0xFF111827, 0xFF2F6FD0, 0xFF1E40AF
    };

    private final Context ctx;
    private final Callback cb;
    private final int originalColor;
    private final float[] hsv = new float[3];
    private int alpha = 255;

    private boolean syncing;
    private ColorWheelView wheel;
    private GradientSliderView valueSlider;
    private GradientSliderView alphaSlider;
    private EditText hex;
    private TextView errorText;
    private TextView valueLabel;
    private TextView alphaLabel;
    private View oldSwatch;
    private View newSwatch;
    private AlertDialog dialog;

    private ColorPickerDialog(Context ctx, int current, Callback cb) {
        this.ctx = ctx;
        this.cb = cb;
        this.originalColor = current;
        Color.colorToHSV(current, hsv);
        this.alpha = Color.alpha(current);
    }

    public static void show(Context ctx, String title, int current, Callback cb) {
        ColorPickerDialog picker = new ColorPickerDialog(ctx, current, cb);
        picker.build(title);
    }

    private int buildColor() {
        return Color.HSVToColor(alpha, hsv);
    }

    private void build(String title) {
        int pad = Ui.dp(ctx, 20);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, Ui.dp(ctx, 8), pad, Ui.dp(ctx, 4));

        // ---- 변경 전 / 새 색상 미리보기
        LinearLayout previewRow = new LinearLayout(ctx);
        previewRow.setOrientation(LinearLayout.HORIZONTAL);
        oldSwatch = makeSwatchView();
        newSwatch = makeSwatchView();
        LinearLayout oldCol = swatchColumn("변경 전", oldSwatch);
        LinearLayout newCol = swatchColumn("새 색상", newSwatch);
        LinearLayout.LayoutParams c1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        c1.rightMargin = Ui.dp(ctx, 5);
        LinearLayout.LayoutParams c2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        c2.leftMargin = Ui.dp(ctx, 5);
        previewRow.addView(oldCol, c1);
        previewRow.addView(newCol, c2);
        root.addView(previewRow);

        // ---- HSV 색상 휠
        int screenW = ctx.getResources().getDisplayMetrics().widthPixels;
        int wheelSize = Math.min(Ui.dp(ctx, 236), Math.round(screenW * 0.62f));
        wheel = new ColorWheelView(ctx);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(wheelSize, wheelSize);
        wlp.gravity = Gravity.CENTER_HORIZONTAL;
        wlp.topMargin = Ui.dp(ctx, 14);
        root.addView(wheel, wlp);
        wheel.setListener(new ColorWheelView.Listener() {
            @Override
            public void onHsvChanged(float hueDeg, float saturation) {
                if (syncing) return;
                hsv[0] = hueDeg;
                hsv[1] = saturation;
                syncUi(true);
            }
        });

        // ---- 밝기 슬라이더
        valueLabel = new TextView(ctx);
        root.addView(sliderHeader("밝기", valueLabel), headerLp(Ui.dp(ctx, 16)));
        valueSlider = new GradientSliderView(ctx);
        root.addView(valueSlider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 38)));
        valueSlider.setListener(new GradientSliderView.Listener() {
            @Override
            public void onFractionChanged(float fraction) {
                if (syncing) return;
                hsv[2] = clamp01(fraction);
                syncUi(true);
            }
        });

        // ---- 투명도 슬라이더
        alphaLabel = new TextView(ctx);
        root.addView(sliderHeader("투명도", alphaLabel), headerLp(Ui.dp(ctx, 4)));
        alphaSlider = new GradientSliderView(ctx);
        root.addView(alphaSlider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 38)));
        alphaSlider.setListener(new GradientSliderView.Listener() {
            @Override
            public void onFractionChanged(float fraction) {
                if (syncing) return;
                alpha = Math.max(0, Math.min(255, Math.round(fraction * 255f)));
                syncUi(true);
            }
        });

        // ---- HEX 코드 입력
        TextView hexTitle = new TextView(ctx);
        hexTitle.setText("HEX 코드");
        hexTitle.setTextSize(12f);
        hexTitle.setTextColor(0xFFE6EAF2);
        hexTitle.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams htl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        htl.topMargin = Ui.dp(ctx, 14);
        root.addView(hexTitle, htl);

        hex = new EditText(ctx);
        hex.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        hex.setSingleLine(true);
        hex.setTypeface(Typeface.MONOSPACE);
        hex.setTextColor(0xFFF2F4F8);
        hex.setTextSize(14f);
        hex.setHint("#RRGGBB 또는 #AARRGGBB");
        hex.setHintTextColor(0xFF6B7486);
        hex.setBackgroundResource(R.drawable.bg_input);
        hex.setPadding(Ui.dp(ctx, 12), 0, Ui.dp(ctx, 12), 0);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 44));
        hlp.topMargin = Ui.dp(ctx, 6);
        root.addView(hex, hlp);
        hex.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (syncing) return;
                String t = s == null ? "" : s.toString().trim();
                if (t.isEmpty()) {
                    showError("HEX 코드를 입력해 주세요 (예: #3D8BFD)");
                    return;
                }
                Integer parsed = parseHex(t);
                if (parsed == null) {
                    showError("HEX 형식이 올바르지 않아요 — #RRGGBB 또는 #AARRGGBB (예: #3D8BFD, #80FF3D8BFD)");
                    return;
                }
                applyColorToState(parsed);
                syncUi(false);
            }
        });

        errorText = new TextView(ctx);
        errorText.setTextSize(11f);
        errorText.setTextColor(0xFFFF6B6B);
        errorText.setVisibility(View.GONE);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.topMargin = Ui.dp(ctx, 4);
        root.addView(errorText, elp);

        // ---- 빠른 선택 프리셋 (5열 × 4행)
        TextView presetTitle = new TextView(ctx);
        presetTitle.setText("빠른 선택");
        presetTitle.setTextSize(12f);
        presetTitle.setTextColor(0xFFE6EAF2);
        presetTitle.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams ptl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ptl.topMargin = Ui.dp(ctx, 12);
        root.addView(presetTitle, ptl);

        LinearLayout presetWrap = new LinearLayout(ctx);
        presetWrap.setOrientation(LinearLayout.VERTICAL);
        for (int row = 0; row < PRESETS.length / 5; row++) {
            LinearLayout line = new LinearLayout(ctx);
            line.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 5; col++) {
                final int color = PRESETS[row * 5 + col];
                View sw = new View(ctx);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                g.setColor(color);
                g.setStroke(Ui.dp(ctx, 1.5f), 0x33FFFFFF);
                sw.setBackground(g);
                sw.setClickable(true);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(ctx, 32), 1f);
                lp.leftMargin = Ui.dp(ctx, 4);
                lp.rightMargin = Ui.dp(ctx, 4);
                lp.topMargin = Ui.dp(ctx, 8);
                sw.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        applyColorToState(color | 0xFF000000);
                        syncUi(true);
                    }
                });
                line.addView(sw, lp);
            }
            presetWrap.addView(line, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        root.addView(presetWrap);

        ScrollView scroll = new ScrollView(ctx);
        scroll.addView(root);

        dialog = new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(scroll)
                .setPositiveButton("적용", null)
                .setNegativeButton("취소", null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String t = hex.getText().toString().trim();
                Integer parsed = parseHex(t);
                if (parsed == null) {
                    showError("HEX 형식이 올바르지 않아요 — 적용하려면 #RRGGBB 또는 #AARRGGBB 로 고쳐 주세요");
                    hex.requestFocus();
                    return;
                }
                if (!parsed.equals(buildColor())) {
                    // 타이핑 중 마지막 유효 값과 다른 경우를 대비해 한 번 더 반영
                    applyColorToState(parsed);
                }
                cb.onColor(buildColor());
                dialog.dismiss();
            }
        });

        // 초기 상태
        Color.colorToHSV(originalColor, hsv);
        alpha = Color.alpha(originalColor);
        if (alpha == 0) alpha = 255;
        oldSwatch.setBackground(Ui.rounded(originalColor, Ui.dp(ctx, 12)));
        syncUi(true);
    }

    private void applyColorToState(int color) {
        Color.colorToHSV(color, hsv);
        alpha = Color.alpha(color);
    }

    /** 휠·슬라이더·미리보기·HEX 필드를 현재 hsv/alpha 값에 맞춘다. */
    private void syncUi(boolean updateHexField) {
        syncing = true;
        int color = buildColor();
        newSwatch.setBackground(Ui.rounded(color, Ui.dp(ctx, 12)));

        wheel.setHsv(hsv[0], hsv[1], hsv[2]);

        int pure = Color.HSVToColor(new float[]{hsv[0], hsv[1], 1f});
        valueSlider.setTrackColors(0xFF000000, pure);
        valueSlider.setFraction(hsv[2]);
        valueLabel.setText(Math.round(hsv[2] * 100f) + "%");

        int opaque = pure | 0xFF000000;
        alphaSlider.setTrackColors(pure & 0x00FFFFFF, opaque);
        alphaSlider.setFraction(alpha / 255f);
        alphaLabel.setText(Math.round(alpha * 100f / 255f) + "%");

        if (updateHexField) {
            hex.setText(PieConfig.colorHex(color));
            hex.setSelection(hex.getText().length());
        }
        errorText.setVisibility(View.GONE);

        syncing = false;
    }

    private void showError(String message) {
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);
    }

    private View makeSwatchView() {
        View v = new View(ctx);
        v.setBackground(Ui.rounded(0xFF2B2D3A, Ui.dp(ctx, 12)));
        return v;
    }

    private LinearLayout swatchColumn(String label, View swatch) {
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(11f);
        tv.setTextColor(0xFF9AA3B5);
        col.addView(tv);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 34));
        lp.topMargin = Ui.dp(ctx, 4);
        col.addView(swatch, lp);
        return col;
    }

    private LinearLayout sliderHeader(String label, TextView valueView) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = new TextView(ctx);
        name.setText(label);
        name.setTextSize(12f);
        name.setTextColor(0xFFE6EAF2);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        valueView.setTextSize(12f);
        valueView.setTextColor(0xFF9CC2FF);
        valueView.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(valueView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private LinearLayout.LayoutParams headerLp(int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = topMargin;
        return lp;
    }

    /** #RGB / #RRGGBB / #AARRGGBB 를 해석한다. 잘못된 형식이면 null. */
    static Integer parseHex(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.startsWith("#")) s = s.substring(1);
        s = s.toUpperCase(Locale.US);
        if (s.isEmpty()) return null;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            boolean hexChar = (ch >= '0' && ch <= '9') || (ch >= 'A' && ch <= 'F');
            if (!hexChar) return null;
        }
        try {
            if (s.length() == 6) {
                return 0xFF000000 | (int) Long.parseLong(s, 16);
            }
            if (s.length() == 8) {
                return (int) Long.parseLong(s, 16);
            }
            if (s.length() == 3) {
                int r = Character.digit(s.charAt(0), 16) * 17;
                int g = Character.digit(s.charAt(1), 16) * 17;
                int b = Character.digit(s.charAt(2), 16) * 17;
                return 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
