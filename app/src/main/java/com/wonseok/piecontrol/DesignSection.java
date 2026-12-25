package com.wonseok.piecontrol;

import android.graphics.Color;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

/** 디자인 & 트리거 탭 */
public class DesignSection {

    private interface Getter {
        int get(PieConfig c);
    }

    private interface Setter {
        void set(PieConfig c, int v);
    }

    private interface Formatter {
        String format(int v);
    }

    private interface ColorGet {
        String get(PieConfig c);
    }

    private interface ColorSet {
        void set(PieConfig c, String hex);
    }

    private static final String[] MODE_KEYS = {
            PieConfig.MODE_ICON_ONLY, PieConfig.MODE_ICON_TEXT, PieConfig.MODE_TEXT_ONLY
    };

    private static final String[] POS_KEYS = {
            PieConfig.STATUS_TOP_LEFT, PieConfig.STATUS_TOP_CENTER, PieConfig.STATUS_TOP_RIGHT,
            PieConfig.STATUS_CENTER, PieConfig.STATUS_HIDDEN,
            PieConfig.STATUS_BOTTOM_LEFT, PieConfig.STATUS_BOTTOM_CENTER, PieConfig.STATUS_BOTTOM_RIGHT
    };

    private final MainActivity host;
    private final PiePreviewView preview;
    private final SwitchCompat swLeft, swRight, swBottom, swVibrate;
    private final SeekBar sbThickness, sbLength, sbOffset, sbHint, sbRadius, sbTextSize, sbOpacity, sbDwell, sbVibMs, sbVibAmp;
    private final TextView tvThickness, tvLength, tvOffset, tvHint, tvRadius, tvTextSize, tvOpacity, tvDwell, tvVibMs, tvVibAmp;
    private final View[] colorRows;
    private final String[] colorNames;
    private final View[] modeChips;
    private final View[] posChips;
    private boolean updating = false;
    private boolean pendingSave = false;

    public DesignSection(MainActivity host, View root) {
        this.host = host;
        preview = root.findViewById(R.id.design_preview);

        swLeft = root.findViewById(R.id.sw_left);
        swRight = root.findViewById(R.id.sw_right);
        swBottom = root.findViewById(R.id.sw_bottom);
        swVibrate = root.findViewById(R.id.sw_vibrate);

        sbThickness = root.findViewById(R.id.sb_thickness);
        sbLength = root.findViewById(R.id.sb_length);
        sbOffset = root.findViewById(R.id.sb_offset);
        sbHint = root.findViewById(R.id.sb_hint);
        sbRadius = root.findViewById(R.id.sb_radius);
        sbTextSize = root.findViewById(R.id.sb_textsize);
        sbOpacity = root.findViewById(R.id.sb_opacity);
        sbDwell = root.findViewById(R.id.sb_dwell);
        sbVibMs = root.findViewById(R.id.sb_vibms);
        sbVibAmp = root.findViewById(R.id.sb_vibamp);

        tvThickness = root.findViewById(R.id.tv_thickness);
        tvLength = root.findViewById(R.id.tv_length);
        tvOffset = root.findViewById(R.id.tv_offset);
        tvHint = root.findViewById(R.id.tv_hint);
        tvRadius = root.findViewById(R.id.tv_radius);
        tvTextSize = root.findViewById(R.id.tv_textsize);
        tvOpacity = root.findViewById(R.id.tv_opacity);
        tvDwell = root.findViewById(R.id.tv_dwell);
        tvVibMs = root.findViewById(R.id.tv_vibms);
        tvVibAmp = root.findViewById(R.id.tv_vibamp);

        colorRows = new View[]{
                root.findViewById(R.id.color_focus),
                root.findViewById(R.id.color_normal),
                root.findViewById(R.id.color_border),
                root.findViewById(R.id.color_text)
        };
        colorNames = new String[]{"강조(포커스) 색", "기본 칸 색", "테두리 선 색", "글자·아이콘 색"};

        // v1.1.0: 칸 표시 방식 (아이콘만 / 아이콘 + 글자 / 글자만)
        modeChips = new View[]{
                root.findViewById(R.id.mode_icon_only),
                root.findViewById(R.id.mode_icon_text),
                root.findViewById(R.id.mode_text_only)
        };
        for (int i = 0; i < modeChips.length; i++) {
            final String key = MODE_KEYS[i];
            if (modeChips[i] == null) continue;
            modeChips[i].setOnClickListener(v -> {
                PieConfig cfg = ConfigStore.load(host);
                cfg.appearance.slotDisplayMode = key;
                ConfigStore.save(host, cfg);
                preview.setConfig(cfg);
                host.onConfigChanged();
            });
        }

        // v1.1.0: 시간·배터리 표시 위치 (3×3 격자 + 숨김)
        int[] posIds = {
                R.id.pos_top_left, R.id.pos_top_center, R.id.pos_top_right,
                R.id.pos_center, R.id.pos_hidden,
                R.id.pos_bottom_left, R.id.pos_bottom_center, R.id.pos_bottom_right
        };
        posChips = new View[posIds.length];
        for (int i = 0; i < posIds.length; i++) {
            posChips[i] = root.findViewById(posIds[i]);
            final String key = POS_KEYS[i];
            if (posChips[i] == null) continue;
            posChips[i].setOnClickListener(v -> {
                PieConfig cfg = ConfigStore.load(host);
                cfg.appearance.statusPosition = key;
                ConfigStore.save(host, cfg);
                preview.setConfig(cfg);
                host.onConfigChanged();
            });
        }

        swLeft.setOnCheckedChangeListener((b, checked) -> onEdgeToggle(0, checked));
        swRight.setOnCheckedChangeListener((b, checked) -> onEdgeToggle(1, checked));
        swBottom.setOnCheckedChangeListener((b, checked) -> onEdgeToggle(2, checked));
        swVibrate.setOnCheckedChangeListener((b, checked) -> {
            if (updating) return;
            PieConfig cfg = ConfigStore.load(host);
            cfg.vibrationEnabled = checked;
            ConfigStore.save(host, cfg);
            host.onConfigChanged();
        });

        // 두께 / 길이 / 위치 / 투명도는 세 엣지에 공통으로 적용
        bindSeek(sbThickness, tvThickness, PieConfig.THICK_MIN, PieConfig.THICK_MAX,
                c -> c.left.thicknessDp,
                (c, v) -> {
                    c.left.thicknessDp = v;
                    c.right.thicknessDp = v;
                    c.bottom.thicknessDp = v;
                },
                v -> v + "dp");
        bindSeek(sbLength, tvLength, PieConfig.LENGTH_MIN, PieConfig.LENGTH_MAX,
                c -> c.left.lengthDp,
                (c, v) -> {
                    c.left.lengthDp = v;
                    c.right.lengthDp = v;
                    c.bottom.lengthDp = v;
                },
                v -> v + "dp");
        bindSeek(sbOffset, tvOffset, PieConfig.OFFSET_MIN, PieConfig.OFFSET_MAX,
                c -> c.left.offsetDp,
                (c, v) -> {
                    c.left.offsetDp = v;
                    c.right.offsetDp = v;
                    c.bottom.offsetDp = v;
                },
                v -> (v > 0 ? "+" + v : String.valueOf(v)) + "dp");
        bindSeek(sbHint, tvHint, PieConfig.HINT_MIN, PieConfig.HINT_MAX,
                c -> c.left.hintOpacity,
                (c, v) -> {
                    c.left.hintOpacity = v;
                    c.right.hintOpacity = v;
                    c.bottom.hintOpacity = v;
                },
                v -> v + "%");

        bindSeek(sbRadius, tvRadius, PieConfig.RADIUS_MIN, PieConfig.RADIUS_MAX,
                c -> c.appearance.pieRadiusDp,
                (c, v) -> c.appearance.pieRadiusDp = v,
                v -> v + "dp");
        bindSeek(sbTextSize, tvTextSize, PieConfig.TEXT_MIN, PieConfig.TEXT_MAX,
                c -> c.appearance.textSizeSp,
                (c, v) -> c.appearance.textSizeSp = v,
                v -> v + "sp");
        bindSeek(sbOpacity, tvOpacity, PieConfig.OPACITY_MIN, PieConfig.OPACITY_MAX,
                c -> c.appearance.opacity,
                (c, v) -> c.appearance.opacity = v,
                v -> v + "%");
        bindSeek(sbDwell, tvDwell, PieConfig.DWELL_MIN, PieConfig.DWELL_MAX,
                c -> c.dwellMs,
                (c, v) -> c.dwellMs = v,
                v -> v + "ms");
        bindSeek(sbVibMs, tvVibMs, PieConfig.VIBMS_MIN, PieConfig.VIBMS_MAX,
                c -> c.vibrationMs,
                (c, v) -> c.vibrationMs = v,
                v -> v + "ms");
        bindSeek(sbVibAmp, tvVibAmp, PieConfig.VIBAMP_MIN, PieConfig.VIBAMP_MAX,
                c -> c.vibrationAmplitude,
                (c, v) -> c.vibrationAmplitude = v,
                v -> String.valueOf(v));

        setupColorRow(0, c -> c.appearance.focusColor, (c, hex) -> c.appearance.focusColor = hex);
        setupColorRow(1, c -> c.appearance.normalColor, (c, hex) -> c.appearance.normalColor = hex);
        setupColorRow(2, c -> c.appearance.borderColor, (c, hex) -> c.appearance.borderColor = hex);
        setupColorRow(3, c -> c.appearance.textColor, (c, hex) -> c.appearance.textColor = hex);
    }

    private void onEdgeToggle(int which, boolean checked) {
        if (updating) return;
        PieConfig cfg = ConfigStore.load(host);
        if (which == 0) cfg.left.enabled = checked;
        else if (which == 1) cfg.right.enabled = checked;
        else cfg.bottom.enabled = checked;
        ConfigStore.save(host, cfg);
        if (!cfg.hasAnyTrigger()) {
            Ui.toast(host, "주의: 모든 엣지를 끄면 파이 메뉴를 열 수 없어요");
        }
        host.onConfigChanged();
    }

    private void bindSeek(final SeekBar bar, final TextView tv, final int min, final int max,
                          final Getter getter, final Setter setter, final Formatter fmt) {
        bar.setMax(max - min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int v = min + progress;
                tv.setText(fmt.format(v));
                if (updating || !fromUser) return;
                PieConfig cfg = ConfigStore.load(host);
                setter.set(cfg, v);
                preview.setConfig(cfg);
                pendingSave = true;
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (pendingSave) {
                    pendingSave = false;
                    ConfigStore.save(host, ConfigStore.load(host));
                    host.onConfigChanged();
                }
            }
        });
    }

    private void setupColorRow(final int idx, final ColorGet get, final ColorSet set) {
        final View row = colorRows[idx];
        final String name = colorNames[idx];
        TextView nm = row.findViewById(R.id.color_name);
        nm.setText(name);
        View.OnClickListener click = v -> {
            PieConfig cfg = ConfigStore.load(host);
            int cur;
            try {
                cur = Color.parseColor(get.get(cfg));
            } catch (Exception e) {
                cur = 0xFF3D8BFD;
            }
            ColorPickerDialog.show(host, name, cur, color -> {
                PieConfig c = ConfigStore.load(host);
                set.set(c, PieConfig.colorHex(color));
                ConfigStore.save(host, c);
                preview.setConfig(c);
                host.onConfigChanged();
            });
        };
        row.setOnClickListener(click);
        row.findViewById(R.id.color_change).setOnClickListener(click);
    }

    public void refresh() {
        PieConfig cfg = ConfigStore.load(host);
        updating = true;
        swLeft.setChecked(cfg.left.enabled);
        swRight.setChecked(cfg.right.enabled);
        swBottom.setChecked(cfg.bottom.enabled);
        swVibrate.setChecked(cfg.vibrationEnabled);

        sbThickness.setProgress(cfg.left.thicknessDp - PieConfig.THICK_MIN);
        sbLength.setProgress(cfg.left.lengthDp - PieConfig.LENGTH_MIN);
        sbOffset.setProgress(cfg.left.offsetDp - PieConfig.OFFSET_MIN);
        sbHint.setProgress(cfg.left.hintOpacity - PieConfig.HINT_MIN);
        sbRadius.setProgress(cfg.appearance.pieRadiusDp - PieConfig.RADIUS_MIN);
        sbTextSize.setProgress(cfg.appearance.textSizeSp - PieConfig.TEXT_MIN);
        sbOpacity.setProgress(cfg.appearance.opacity - PieConfig.OPACITY_MIN);
        sbDwell.setProgress(cfg.dwellMs - PieConfig.DWELL_MIN);
        sbVibMs.setProgress(cfg.vibrationMs - PieConfig.VIBMS_MIN);
        sbVibAmp.setProgress(cfg.vibrationAmplitude - PieConfig.VIBAMP_MIN);
        updating = false;

        String mode = PieConfig.normalizeDisplayMode(cfg.appearance.slotDisplayMode);
        for (int i = 0; i < modeChips.length; i++) {
            if (modeChips[i] != null) modeChips[i].setSelected(MODE_KEYS[i].equals(mode));
        }
        String pos = PieConfig.normalizeStatusPosition(cfg.appearance.statusPosition);
        for (int i = 0; i < posChips.length; i++) {
            if (posChips[i] != null) posChips[i].setSelected(POS_KEYS[i].equals(pos));
        }

        preview.setConfig(cfg);

        String[] hexes = {
                cfg.appearance.focusColor,
                cfg.appearance.normalColor,
                cfg.appearance.borderColor,
                cfg.appearance.textColor
        };
        for (int i = 0; i < colorRows.length; i++) {
            View dot = colorRows[i].findViewById(R.id.color_dot);
            TextView hex = colorRows[i].findViewById(R.id.color_hex);
            int color;
            try {
                color = Color.parseColor(hexes[i]);
            } catch (Exception e) {
                color = 0xFF3D8BFD;
            }
            dot.setBackground(Ui.circle(color));
            hex.setText(PieConfig.colorHex(color));
        }
    }
}
