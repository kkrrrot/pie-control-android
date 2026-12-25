package com.wonseok.piecontrol;

import android.accessibilityservice.AccessibilityService;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import java.util.Locale;

/** 파이 칸의 동작을 실제로 실행한다. */
public final class ActionExecutor {

    private ActionExecutor() {
    }

    public static void execute(Context ctx, ActionSpec spec) {
        if (ctx == null || spec == null || spec.isNone()) return;
        Context app = ctx.getApplicationContext();
        try {
            switch (spec.id) {
                // ---------------- 직접 토글 ----------------
                case ActionCatalog.ID_FLASHLIGHT:
                    FlashlightController.toggle(app);
                    break;
                case ActionCatalog.ID_AUTO_ROTATE:
                    toggleAutoRotate(app);
                    break;
                case ActionCatalog.ID_RINGER_CYCLE:
                    cycleRinger(app);
                    break;
                case ActionCatalog.ID_RINGER_NORMAL:
                    setRinger(app, AudioManager.RINGER_MODE_NORMAL);
                    break;
                case ActionCatalog.ID_RINGER_VIBRATE:
                    setRinger(app, AudioManager.RINGER_MODE_VIBRATE);
                    break;
                case ActionCatalog.ID_RINGER_SILENT:
                    setRinger(app, AudioManager.RINGER_MODE_SILENT);
                    break;
                case ActionCatalog.ID_DND_TOGGLE:
                    toggleDnd(app);
                    break;
                case ActionCatalog.ID_BRIGHTNESS_CYCLE:
                    cycleBrightness(app);
                    break;
                case ActionCatalog.ID_VOLUME_UI:
                    showVolumeUi(app);
                    break;
                case ActionCatalog.ID_NOTIFICATIONS_SHADE:
                    PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
                    break;
                case ActionCatalog.ID_QUICK_SETTINGS:
                    PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS);
                    break;

                // ---------------- 패널 (Android 10+) ----------------
                case ActionCatalog.ID_PANEL_INTERNET:
                    if (!openPanel(app, Settings.Panel.ACTION_INTERNET_CONNECTIVITY)) {
                        openAction(app, Settings.ACTION_WIFI_SETTINGS);
                    }
                    break;
                case ActionCatalog.ID_PANEL_WIFI:
                    if (!openPanel(app, Settings.Panel.ACTION_WIFI)) {
                        openAction(app, Settings.ACTION_WIFI_SETTINGS);
                    }
                    break;
                case ActionCatalog.ID_VOLUME_PANEL:
                    if (!openPanel(app, Settings.Panel.ACTION_VOLUME)) {
                        showVolumeUi(app);
                    }
                    break;
                case ActionCatalog.ID_PANEL_NFC:
                    if (!openPanel(app, Settings.Panel.ACTION_NFC)) {
                        openAction(app, Settings.ACTION_NFC_SETTINGS);
                    }
                    break;

                // ---------------- 설정 화면 ----------------
                case ActionCatalog.ID_SETTINGS_WIFI:
                    openAction(app, Settings.ACTION_WIFI_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_BLUETOOTH:
                    openAction(app, Settings.ACTION_BLUETOOTH_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_MOBILE_DATA:
                    openAction(app, Settings.ACTION_DATA_ROAMING_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_AIRPLANE:
                    openAction(app, Settings.ACTION_AIRPLANE_MODE_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_HOTSPOT:
                    openAction(app, Settings.ACTION_WIRELESS_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_LOCATION:
                    openAction(app, Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_DISPLAY:
                    openAction(app, Settings.ACTION_DISPLAY_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_SOUND:
                    openAction(app, Settings.ACTION_SOUND_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_BATTERY:
                    openAction(app, Settings.ACTION_BATTERY_SAVER_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_APPS:
                    openAction(app, Settings.ACTION_APPLICATION_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_NOTIFICATIONS:
                    openNotificationSettings(app);
                    break;
                case ActionCatalog.ID_SETTINGS_DATETIME:
                    openAction(app, Settings.ACTION_DATE_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_ACCESSIBILITY:
                    openAction(app, Settings.ACTION_ACCESSIBILITY_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_DEVELOPER:
                    openAction(app, Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
                    break;
                case ActionCatalog.ID_SETTINGS_MAIN:
                    openAction(app, Settings.ACTION_SETTINGS);
                    break;

                // ---------------- 내비게이션 ----------------
                case ActionCatalog.ID_NAV_BACK:
                    PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_BACK);
                    break;
                case ActionCatalog.ID_NAV_HOME:
                    PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_HOME);
                    break;
                case ActionCatalog.ID_NAV_RECENTS:
                    PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_RECENTS);
                    break;
                case ActionCatalog.ID_NAV_POWER:
                    PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_POWER_DIALOG);
                    break;
                case ActionCatalog.ID_NAV_SPLIT:
                    if (Build.VERSION.SDK_INT >= 31) {
                        PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN);
                    } else {
                        Ui.toast(app, "분할 화면 동작은 Android 12 이상에서 지원해요");
                    }
                    break;
                case ActionCatalog.ID_NAV_LOCK:
                    if (Build.VERSION.SDK_INT >= 28) {
                        PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);
                    } else {
                        Ui.toast(app, "화면 잠금은 Android 9 이상에서 지원해요");
                    }
                    break;
                case ActionCatalog.ID_NAV_SCREENSHOT:
                    if (Build.VERSION.SDK_INT >= 34) {
                        PieAccessibilityService.performGlobal(app, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
                    } else {
                        Ui.toast(app, "스크린샷 동작은 Android 14 이상에서 지원해요");
                    }
                    break;

                // ---------------- 카카오톡 / 웹 / 앱 ----------------
                case ActionCatalog.ID_KAKAO_ROOM:
                    KakaoLauncher.openRoom(app, spec.param);
                    break;
                case ActionCatalog.ID_KAKAO_URL:
                    KakaoLauncher.openUrl(app, spec.param);
                    break;
                case ActionCatalog.ID_KAKAO_APP:
                    KakaoLauncher.openKakaoTalk(app);
                    break;
                case ActionCatalog.ID_WEB:
                    openWeb(app, spec.param);
                    break;
                case ActionCatalog.ID_APP:
                    launchApp(app, spec.param);
                    break;

                default:
                    Ui.toast(app, "알 수 없는 동작이에요: " + spec.id);
                    break;
            }
        } catch (SecurityException se) {
            Ui.toast(app, "권한이 필요해요 (" + spec.id + ")");
        } catch (Exception e) {
            Ui.toast(app, "동작을 실행하지 못했어요 (" + spec.id + ")");
        }
    }

    // ------------------------------------------------------------ 시스템 토글

    private static void toggleAutoRotate(Context ctx) {
        if (!Settings.System.canWrite(ctx)) {
            Ui.toast(ctx, "‘시스템 설정 변경’ 권한을 허용해 주세요");
            openWriteSettings(ctx);
            return;
        }
        int cur = Settings.System.getInt(ctx.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0);
        int next = cur == 1 ? 0 : 1;
        Settings.System.putInt(ctx.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, next);
        Ui.toast(ctx, next == 1 ? "자동 회전 켜짐" : "자동 회전 꺼짐");
    }

    private static void setRinger(Context ctx, int mode) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);

        if (mode == AudioManager.RINGER_MODE_SILENT && nm != null && !nm.isNotificationPolicyAccessGranted()) {
            Ui.toast(ctx, "무음 모드는 ‘방해 금지 접근’ 권한이 필요해요");
            openAction(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            return;
        }
        try {
            am.setRingerMode(mode);
        } catch (SecurityException ignored) {
        }

        if (mode == AudioManager.RINGER_MODE_SILENT && am.getRingerMode() != AudioManager.RINGER_MODE_SILENT && nm != null) {
            // 최신 안드로이드에서 setRingerMode(무음)가 무시되면 방해 금지(전체 무음)로 대체
            try {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE);
                Ui.toast(ctx, "무음(방해 금지) 모드로 설정했어요");
                return;
            } catch (Exception ignored) {
            }
        }

        int now = am.getRingerMode();
        if (now == AudioManager.RINGER_MODE_NORMAL) Ui.toast(ctx, "벨소리 모드");
        else if (now == AudioManager.RINGER_MODE_VIBRATE) Ui.toast(ctx, "진동 모드");
        else if (now == AudioManager.RINGER_MODE_SILENT) Ui.toast(ctx, "무음 모드");
        else Ui.toast(ctx, "소리 모드를 바꾸지 못했어요");
    }

    private static void cycleRinger(Context ctx) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        int cur = am.getRingerMode();
        if (cur == AudioManager.RINGER_MODE_NORMAL) {
            setRinger(ctx, AudioManager.RINGER_MODE_VIBRATE);
        } else if (cur == AudioManager.RINGER_MODE_VIBRATE) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.isNotificationPolicyAccessGranted()) {
                setRinger(ctx, AudioManager.RINGER_MODE_SILENT);
            } else {
                setRinger(ctx, AudioManager.RINGER_MODE_NORMAL);
            }
        } else {
            setRinger(ctx, AudioManager.RINGER_MODE_NORMAL);
        }
    }

    private static void toggleDnd(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (!nm.isNotificationPolicyAccessGranted()) {
            Ui.toast(ctx, "‘방해 금지 접근’ 권한을 허용해 주세요");
            openAction(ctx, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
            return;
        }
        int cur = nm.getCurrentInterruptionFilter();
        if (cur == NotificationManager.INTERRUPTION_FILTER_ALL) {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
            Ui.toast(ctx, "방해 금지 켜짐");
        } else {
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
            Ui.toast(ctx, "방해 금지 꺼짐");
        }
    }

    private static void cycleBrightness(Context ctx) {
        if (!Settings.System.canWrite(ctx)) {
            Ui.toast(ctx, "‘시스템 설정 변경’ 권한을 허용해 주세요");
            openWriteSettings(ctx);
            return;
        }
        int cur = Settings.System.getInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
        int pct = Math.round(cur * 100f / 255f);
        int nextPct;
        if (pct < 45) nextPct = 60;
        else if (pct < 82) nextPct = 100;
        else nextPct = 30;
        Settings.System.putInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS,
                Math.round(nextPct * 255f / 100f));
        Ui.toast(ctx, "화면 밝기 " + nextPct + "%");
    }

    private static void showVolumeUi(Context ctx) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am == null) return;
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI);
    }

    // ------------------------------------------------------------ 화면 열기

    private static boolean openPanel(Context ctx, String panelAction) {
        if (Build.VERSION.SDK_INT < 29) return false;
        return openActionQuiet(ctx, panelAction);
    }

    public static void openAction(Context ctx, String action) {
        if (!openActionQuiet(ctx, action)) {
            Ui.toast(ctx, "이 기기에 없는 설정 화면이에요");
        }
    }

    private static boolean openActionQuiet(Context ctx, String action) {
        try {
            Intent i = new Intent(action);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private static void openNotificationSettings(Context ctx) {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, ctx.getPackageName());
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return;
        } catch (Exception ignored) {
        }
        if (!openActionQuiet(ctx, "android.settings.NOTIFICATION_SETTINGS")) {
            Ui.toast(ctx, "알림 설정 화면을 열지 못했어요");
        }
    }

    public static void openAccessibilitySettings(Context ctx) {
        openAction(ctx, Settings.ACTION_ACCESSIBILITY_SETTINGS);
    }

    public static void openWriteSettings(Context ctx) {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + ctx.getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            openAction(ctx, Settings.ACTION_SETTINGS);
        }
    }

    private static void openWeb(Context ctx, String url) {
        String u = KakaoLauncher.normalizeUrl(url);
        if (u == null) {
            Ui.toast(ctx, "주소가 비어 있어요");
            return;
        }
        Uri uri = Uri.parse(u);
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.US);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            Ui.toast(ctx, "http / https 주소만 열 수 있어요");
            return;
        }
        Intent i = new Intent(Intent.ACTION_VIEW, uri);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(i);
        } catch (ActivityNotFoundException e) {
            Ui.toast(ctx, "웹 브라우저를 찾지 못했어요");
        }
    }

    private static void launchApp(Context ctx, String pkg) {
        if (pkg == null || pkg.trim().isEmpty()) {
            Ui.toast(ctx, "실행할 앱이 정해지지 않았어요");
            return;
        }
        Intent i;
        try {
            i = ctx.getPackageManager().getLaunchIntentForPackage(pkg.trim());
        } catch (Exception e) {
            i = null;
        }
        if (i == null) {
            Ui.toast(ctx, "앱을 찾을 수 없어요: " + pkg);
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(i);
        } catch (Exception e) {
            Ui.toast(ctx, "앱을 실행하지 못했어요");
        }
    }
}
