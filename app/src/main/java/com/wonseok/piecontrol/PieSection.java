package com.wonseok.piecontrol;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

/** 파이 메뉴 탭: 단계(링) 선택, 칸 수, 칸별 탭/롱프레스 동작 배치 */
public class PieSection {

    private final MainActivity host;
    private final PiePreviewView preview;
    private final TextView[] ringTabs = new TextView[3];
    private final SwitchCompat switchRingEnabled;
    private final TextView textSlotCount;
    private final TextView textSlotsDisabled;
    private final LinearLayout slotList;
    private int currentRing = 0;
    private boolean updating = false;

    public PieSection(MainActivity host, View root) {
        this.host = host;
        preview = root.findViewById(R.id.pie_preview);
        ringTabs[0] = root.findViewById(R.id.btn_ring_1);
        ringTabs[1] = root.findViewById(R.id.btn_ring_2);
        ringTabs[2] = root.findViewById(R.id.btn_ring_3);
        for (int i = 0; i < ringTabs.length; i++) {
            final int idx = i;
            ringTabs[i].setOnClickListener(v -> {
                currentRing = idx;
                refresh();
            });
        }

        switchRingEnabled = root.findViewById(R.id.switch_ring_enabled);
        switchRingEnabled.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updating) return;
            PieConfig cfg = ConfigStore.load(host);
            cfg.rings[currentRing].enabled = isChecked;
            ConfigStore.save(host, cfg);
            host.onConfigChanged();
        });

        textSlotCount = root.findViewById(R.id.text_slot_count);
        textSlotsDisabled = root.findViewById(R.id.text_slots_disabled);
        slotList = root.findViewById(R.id.slot_list);

        root.findViewById(R.id.btn_count_minus).setOnClickListener(v -> changeSlotCount(-1));
        root.findViewById(R.id.btn_count_plus).setOnClickListener(v -> changeSlotCount(1));
    }

    private void changeSlotCount(int delta) {
        PieConfig cfg = ConfigStore.load(host);
        PieConfig.Ring ring = cfg.rings[currentRing];
        int next = PieConfig.clampInt(ring.slotCount + delta, PieConfig.SLOT_MIN, PieConfig.SLOT_MAX);
        if (next == ring.slotCount) return;
        ring.slotCount = next;
        ConfigStore.save(host, cfg);
        host.onConfigChanged();
    }

    public void refresh() {
        PieConfig cfg = ConfigStore.load(host);
        PieConfig.Ring ring = cfg.rings[currentRing];
        for (int i = 0; i < ringTabs.length; i++) ringTabs[i].setSelected(i == currentRing);

        updating = true;
        switchRingEnabled.setChecked(ring.enabled);
        updating = false;

        textSlotCount.setText(String.valueOf(ring.slotCount));
        textSlotsDisabled.setVisibility(ring.enabled ? View.GONE : View.VISIBLE);
        preview.setConfig(cfg, currentRing);
        rebuildSlots(ring);
    }

    private void rebuildSlots(PieConfig.Ring ring) {
        slotList.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(host);
        for (int i = 0; i < ring.slotCount; i++) {
            final int slotIdx = i;
            View row = inflater.inflate(R.layout.item_slot, slotList, false);
            TextView index = row.findViewById(R.id.slot_index);
            TextView tap = row.findViewById(R.id.slot_tap);
            TextView lng = row.findViewById(R.id.slot_long);

            index.setText(String.valueOf(i + 1));
            PieConfig.Slot slot = ring.slots[i];
            tap.setText("탭 · " + slot.tap.displayName(host));
            tap.setTextColor(slot.tap.isNone() ? 0xFF9AA3B5 : 0xFFF2F4F8);
            lng.setText("길게 · " + (slot.longPress.isNone() ? "없음" : slot.longPress.displayName(host)));
            lng.setTextColor(slot.longPress.isNone() ? 0xFF9AA3B5 : 0xFFF2F4F8);

            tap.setOnClickListener(v -> pickAction(slotIdx, true));
            lng.setOnClickListener(v -> pickAction(slotIdx, false));

            row.setAlpha(ring.enabled ? 1f : 0.55f);
            slotList.addView(row);
        }
    }

    private void pickAction(final int slotIdx, final boolean isTap) {
        PieConfig cfg = ConfigStore.load(host);
        PieConfig.Slot slot = cfg.rings[currentRing].slots[slotIdx];
        ActionSpec current = isTap ? slot.tap : slot.longPress;
        String title = (currentRing + 1) + "단 " + (slotIdx + 1) + "번 · " + (isTap ? "탭 동작" : "롱프레스 동작");
        ActionPickerDialog.show(host, title, current, spec -> {
            PieConfig c = ConfigStore.load(host);
            PieConfig.Slot target = c.rings[currentRing].slots[slotIdx];
            if (isTap) target.tap = spec.copy();
            else target.longPress = spec.copy();
            ConfigStore.save(host, c);
            host.onConfigChanged();
        });
    }
}
