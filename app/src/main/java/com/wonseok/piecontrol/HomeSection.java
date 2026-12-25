package com.wonseok.piecontrol;

import android.Manifest;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/** 홈 탭: 서비스 ON/OFF + 권한 상태 */
public class HomeSection {

    private interface Check {
        boolean ok();
    }

    private static class PermRow {
        View row;
        Check check;
    }

    private final MainActivity host;
    private final SwitchCompat switchService;
    private final TextView serviceStatus;
    private final List<PermRow> perms = new ArrayList<>();
    private boolean updating = false;

    public HomeSection(MainActivity host, View root) {
        this.host = host;
        switchService = root.findViewById(R.id.switch_service);
        serviceStatus = root.findViewById(R.id.service_status);

        switchService.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updating) return;
            onServiceToggle(isChecked);
        });

        addPerm((View) root.findViewById(R.id.perm_overlay),
                R.string.home_perm_overlay_title, R.string.home_perm_overlay_desc,
                () -> Settings.canDrawOverlays(host),
                () -> startActivitySafe(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + host.getPackageName()))));

        addPerm((View) root.findViewById(R.id.perm_accessibility),
                R.string.home_perm_accessibility_title, R.string.home_perm_accessibility_desc,
                () -> PieAccessibilityService.isEnabled(host),
                () -> startActivitySafe(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        addPerm((View) root.findViewById(R.id.perm_listener),
                R.string.home_perm_listener_title, R.string.home_perm_listener_desc,
                this::isListenerEnabled,
                () -> startActivitySafe(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));

        addPerm((View) root.findViewById(R.id.perm_writesettings),
                R.string.home_perm_writesettings_title, R.string.home_perm_writesettings_desc,
                () -> Settings.System.canWrite(host),
                () -> startActivitySafe(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:" + host.getPackageName()))));

        addPerm((View) root.findViewById(R.id.perm_dnd),
                R.string.home_perm_dnd_title, R.string.home_perm_dnd_desc,
                this::isDndGranted,
                () -> startActivitySafe(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));

        addPerm((View) root.findViewById(R.id.perm_notifications),
                R.string.home_perm_notifications_title, R.string.home_perm_notifications_desc,
                this::isNotificationPermissionGranted,
                () -> {
                    if (Build.VERSION.SDK_INT >= 33) host.requestNotificationPermission();
                });
    }

    private void addPerm(View row, int titleRes, int descRes, Check check, Runnable open) {
        TextView title = row.findViewById(R.id.perm_title);
        TextView desc = row.findViewById(R.id.perm_desc);
        TextView button = row.findViewById(R.id.perm_button);
        title.setText(titleRes);
        desc.setText(descRes);
        View.OnClickListener click = v -> open.run();
        row.setOnClickListener(click);
        button.setOnClickListener(click);
        PermRow p = new PermRow();
        p.row = row;
        p.check = check;
        perms.add(p);
    }

    private void startActivitySafe(Intent intent) {
        try {
            host.startActivity(intent);
        } catch (Exception e) {
            Ui.toast(host, "설정 화면을 열지 못했어요");
        }
    }

    private boolean isListenerEnabled() {
        try {
            String enabled = Settings.Secure.getString(host.getContentResolver(), "enabled_notification_listeners");
            if (enabled == null || enabled.isEmpty()) return false;
            ComponentName cn = new ComponentName(host, KakaoNotificationListenerService.class);
            return enabled.contains(cn.flattenToString()) || enabled.contains(cn.flattenToShortString());
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isDndGranted() {
        NotificationManager nm = (NotificationManager) host.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm != null && nm.isNotificationPolicyAccessGranted();
    }

    private boolean isNotificationPermissionGranted() {
        if (Build.VERSION.SDK_INT < 33) return true;
        return ContextCompat.checkSelfPermission(host, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void onServiceToggle(boolean wantOn) {
        PieConfig cfg = ConfigStore.load(host);
        if (wantOn) {
            if (!Settings.canDrawOverlays(host)) {
                setUpdatingChecked(false);
                Ui.toast(host, "먼저 ‘화면 위에 표시’ 권한을 허용해 주세요");
                startActivitySafe(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + host.getPackageName())));
                return;
            }
            if (!cfg.hasAnyTrigger()) {
                setUpdatingChecked(false);
                Ui.toast(host, "디자인 탭에서 엣지 트리거를 하나 이상 켜 주세요");
                return;
            }
            cfg.serviceEnabled = true;
            ConfigStore.save(host, cfg);
            PieOverlayService.start(host);
        } else {
            cfg.serviceEnabled = false;
            ConfigStore.save(host, cfg);
            PieOverlayService.stop(host);
        }
        host.refreshAll();
    }

    private void setUpdatingChecked(boolean checked) {
        updating = true;
        switchService.setChecked(checked);
        updating = false;
    }

    public void refresh() {
        PieConfig cfg = ConfigStore.load(host);

        updating = true;
        switchService.setChecked(cfg.serviceEnabled);
        updating = false;

        if (!cfg.serviceEnabled) {
            serviceStatus.setText("꺼짐 — 스위치를 켜면 엣지 손잡이가 나타나요");
        } else if (!Settings.canDrawOverlays(host)) {
            serviceStatus.setText("‘화면 위에 표시’ 권한을 허용하면 시작돼요");
        } else if (!cfg.hasAnyTrigger()) {
            serviceStatus.setText("켜진 엣지 트리거가 없어요 — 디자인 탭에서 켜 주세요");
        } else if (PieOverlayService.isRunning()) {
            if (PieOverlayService.isPausedNow()) {
                serviceStatus.setText("일시정지됨 — 상태 알림의 ‘다시 시작’을 누르세요");
            } else {
                serviceStatus.setText("실행 중 — " + describeEdges(cfg));
            }
        } else {
            serviceStatus.setText("시작하는 중…");
        }

        for (PermRow p : perms) {
            TextView status = p.row.findViewById(R.id.perm_status);
            TextView button = p.row.findViewById(R.id.perm_button);
            boolean ok = false;
            try {
                ok = p.check.ok();
            } catch (Exception ignored) {
            }
            status.setText(ok ? R.string.perm_granted : R.string.perm_needed);
            status.setTextColor(ok ? 0xFF37C871 : 0xFFFF6B6B);
            status.setBackgroundTintList(ColorStateList.valueOf(ok ? 0x2637C871 : 0x26FF6B6B));
            button.setText(ok ? R.string.perm_open : R.string.perm_allow);
        }
    }

    private static String describeEdges(PieConfig cfg) {
        StringBuilder sb = new StringBuilder();
        if (cfg.left.enabled) sb.append("왼쪽 ");
        if (cfg.right.enabled) sb.append("오른쪽 ");
        if (cfg.bottom.enabled) sb.append("아래쪽 ");
        if (sb.length() == 0) return "켜진 엣지 없음";
        return sb.toString().trim() + " 엣지 사용 중";
    }
}
