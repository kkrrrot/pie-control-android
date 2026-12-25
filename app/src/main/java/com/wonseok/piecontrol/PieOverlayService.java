package com.wonseok.piecontrol;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;

import androidx.core.app.NotificationCompat;

import java.util.HashMap;
import java.util.Map;

/**
 * 엣지 손잡이 + 파이 메뉴 오버레이를 담당하는 포그라운드 서비스.
 * - Android 14+ 에서는 foregroundServiceType="specialUse" 로 실행된다.
 * - 알림에서 일시정지/다시 시작과 설정 화면 이동을 제공한다.
 */
public class PieOverlayService extends Service implements EdgeHandleView.Listener {

    public static final String ACTION_START = "com.wonseok.piecontrol.action.START";
    public static final String ACTION_STOP = "com.wonseok.piecontrol.action.STOP";
    public static final String ACTION_RELOAD = "com.wonseok.piecontrol.action.RELOAD";
    public static final String ACTION_TOGGLE_PAUSE = "com.wonseok.piecontrol.action.TOGGLE_PAUSE";

    public static final int NOTIF_ID = 1001;
    public static final String CHANNEL_ID = "pie_overlay";

    private static PieOverlayService instance;
    private static boolean running = false;

    private WindowManager wm;
    private PieConfig cfg;
    private final Map<Integer, EdgeHandleView> handles = new HashMap<>();
    private PieMenuView pieView;
    private boolean paused = false;
    private boolean foregroundStarted = false;

    private int activeEdge = -1;
    private boolean gestureConsumed = false;
    private int hoverRing = -1;
    private int hoverSlot = -1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable dwellRunnable;
    private int screenW = 1080;
    private int screenH = 1920;

    // ------------------------------------------------------------ static API

    public static boolean isRunning() {
        return running && instance != null;
    }

    public static boolean isPausedNow() {
        return instance != null && instance.paused;
    }

    public static void start(Context ctx) {
        try {
            Intent i = new Intent(ctx.getApplicationContext(), PieOverlayService.class).setAction(ACTION_START);
            ctx.getApplicationContext().startForegroundService(i);
        } catch (Exception e) {
            Ui.toast(ctx, "서비스를 시작하지 못했어요: " + e.getMessage());
        }
    }

    public static void stop(Context ctx) {
        try {
            ctx.getApplicationContext().stopService(
                    new Intent(ctx.getApplicationContext(), PieOverlayService.class));
        } catch (Exception ignored) {
        }
    }

    /** 서비스가 실행 중이면 설정 변경을 즉시 반영한다. */
    public static void reloadIfRunning(Context ctx) {
        if (!isRunning()) return;
        try {
            ctx.getApplicationContext().startService(
                    new Intent(ctx.getApplicationContext(), PieOverlayService.class).setAction(ACTION_RELOAD));
        } catch (Exception ignored) {
            // 백그라운드 시작 제한에 걸리면 메모리 캐시를 비워 다음 시작 때 다시 읽게 한다.
            ConfigStore.invalidate();
        }
    }

    // ------------------------------------------------------------ lifecycle

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        running = true;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        cfg = ConfigStore.load(this);
        paused = ConfigStore.isPaused(this);
        createChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        ensureForeground();
        if (!foregroundStarted) return START_NOT_STICKY;
        String action = intent == null ? null : intent.getAction();

        if (ACTION_STOP.equals(action)) {
            PieConfig c = ConfigStore.load(this);
            c.serviceEnabled = false;
            ConfigStore.save(this, c);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_TOGGLE_PAUSE.equals(action)) {
            setPaused(!paused);
            return START_STICKY;
        }
        if (ACTION_START.equals(action)) {
            paused = false;
            ConfigStore.setPaused(this, false);
        }

        cfg = ConfigStore.load(this);

        if (intent == null && !cfg.serviceEnabled) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!Settings.canDrawOverlays(this)) {
            Ui.toast(this, "‘화면 위에 표시’ 권한이 필요해요. 앱에서 허용해 주세요.");
            stopSelf();
            return START_NOT_STICKY;
        }

        reconcileHandles();
        updateNotification();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        endGesture();
        removeHandles();
        if (instance == this) instance = null;
        running = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    // ------------------------------------------------------------ notification

    private void ensureForeground() {
        if (foregroundStarted) return;
        Notification n = buildNotification();
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIF_ID, n);
            }
            foregroundStarted = true;
        } catch (Exception e) {
            Ui.toast(this, "알림을 표시하지 못해 서비스를 시작할 수 없어요");
            stopSelf();
        }
    }

    private void createChannel() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "파이 컨트롤 실행 상태", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("엣지 파이 메뉴가 실행 중임을 알려요");
        ch.setShowBadge(false);
        ch.enableLights(false);
        ch.enableVibration(false);
        ch.setSound(null, null);
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification() {
        Intent settingsIntent = new Intent(this, MainActivity.class);
        settingsIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(
                this, 0, settingsIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent toggleIntent = new Intent(this, PieOverlayService.class).setAction(ACTION_TOGGLE_PAUSE);
        PendingIntent togglePi = PendingIntent.getService(
                this, 1, toggleIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String toggleLabel = paused ? "다시 시작" : "일시정지";
        String text = paused
                ? "일시정지됨 — 알림의 ‘다시 시작’을 눌러 주세요"
                : "엣지에서 안쪽으로 밀어 파이 메뉴를 여세요";

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("파이 컨트롤")
                .setContentText(text)
                .setContentIntent(contentPi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .addAction(0, toggleLabel, togglePi)
                .addAction(0, "설정", contentPi)
                .build();
    }

    private void updateNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NOTIF_ID, buildNotification());
        } catch (Exception ignored) {
        }
    }

    private void setPaused(boolean p) {
        paused = p;
        ConfigStore.setPaused(this, p);
        endGesture();
        reconcileHandles();
        updateNotification();
        Ui.toast(this, p ? "파이 컨트롤을 일시정지했어요" : "파이 컨트롤을 다시 시작했어요");
    }

    // ------------------------------------------------------------ handles

    private void reconcileHandles() {
        removeHandles();
        if (paused) return;
        if (!Settings.canDrawOverlays(this)) return;
        addHandle(PieGeometry.EDGE_LEFT, cfg.left);
        addHandle(PieGeometry.EDGE_RIGHT, cfg.right);
        addHandle(PieGeometry.EDGE_BOTTOM, cfg.bottom);
    }

    private void addHandle(int edge, PieConfig.Trigger trig) {
        if (trig == null || !trig.enabled) return;
        try {
            int thick = Ui.dp(this, trig.thicknessDp);
            int length = Ui.dp(this, trig.lengthDp);
            int offset = Ui.dp(this, trig.offsetDp);
            int w;
            int h;
            int gravity;
            int x;
            int y;
            if (edge == PieGeometry.EDGE_LEFT) {
                w = thick;
                h = length;
                gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
                x = 0;
                y = offset;
            } else if (edge == PieGeometry.EDGE_RIGHT) {
                w = thick;
                h = length;
                gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
                x = 0;
                y = offset;
            } else {
                w = length;
                h = thick;
                gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
                x = offset;
                y = 0;
            }

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    w, h,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = gravity;
            lp.x = x;
            lp.y = y;
            applyCutoutMode(lp);
            lp.setTitle("PieControlHandle-" + edge);

            EdgeHandleView v = new EdgeHandleView(this, edge, cfg.appearance.focusColor, trig.hintOpacity, this);
            wm.addView(v, lp);
            handles.put(edge, v);
        } catch (Exception ignored) {
            // 권한이 사라졌거나 창을 추가할 수 없을 때
        }
    }

    private void removeHandles() {
        for (EdgeHandleView v : handles.values()) {
            try {
                wm.removeViewImmediate(v);
            } catch (Exception ignored) {
            }
        }
        handles.clear();
    }

    private static void applyCutoutMode(WindowManager.LayoutParams lp) {
        if (Build.VERSION.SDK_INT >= 30) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        } else if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
    }

    // ------------------------------------------------------------ gesture

    @Override
    public void onHandleDown(int edge, float rawX, float rawY) {
        if (paused || cfg == null) return;
        endGesture();
        activeEdge = edge;
        gestureConsumed = false;
        hoverRing = -1;
        hoverSlot = -1;
        updateScreenSize();

        float r = Ui.dp(this, cfg.appearance.pieRadiusDp);
        float cx;
        float cy;
        if (edge == PieGeometry.EDGE_LEFT) {
            cx = 0f;
            float margin = Math.min(r * 0.9f, screenH * 0.4f);
            cy = clamp(rawY, margin, screenH - margin);
        } else if (edge == PieGeometry.EDGE_RIGHT) {
            cx = screenW;
            float margin = Math.min(r * 0.9f, screenH * 0.4f);
            cy = clamp(rawY, margin, screenH - margin);
        } else {
            float margin = Math.min(r * 0.9f, screenW * 0.4f);
            cx = clamp(rawX, margin, screenW - margin);
            cy = screenH;
        }

        try {
            PieMenuView view = new PieMenuView(this);
            view.bind(cfg, edge, cx, cy, readBatteryPercent());
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.LEFT;
            lp.x = 0;
            lp.y = 0;
            applyCutoutMode(lp);
            lp.setTitle("PieControlMenu");
            wm.addView(view, lp);
            pieView = view;
        } catch (Exception e) {
            pieView = null;
            activeEdge = -1;
            return;
        }
        vibrate(cfg.vibrationMs);
    }

    @Override
    public void onHandleMove(int edge, float rawX, float rawY) {
        if (pieView == null || edge != activeEdge || gestureConsumed) return;
        boolean changed = pieView.updatePointer(rawX, rawY);
        if (changed) onHoverChanged();
    }

    private void onHoverChanged() {
        cancelDwell();
        hoverRing = pieView.getHoverRing();
        hoverSlot = pieView.getHoverSlot();
        if (hoverRing < 0 || hoverSlot < 0) return;

        vibrate(cfg.vibrationMs);
        final ActionSpec longPress = cfg.rings[hoverRing].slot(hoverSlot).longPress;
        if (longPress == null || longPress.isNone()) return;

        final int fr = hoverRing;
        final int fs = hoverSlot;
        dwellRunnable = new Runnable() {
            @Override
            public void run() {
                dwellRunnable = null;
                if (pieView == null || gestureConsumed) return;
                if (pieView.getHoverRing() != fr || pieView.getHoverSlot() != fs) return;
                gestureConsumed = true;
                vibrate(Math.max(cfg.vibrationMs * 2, 30));
                ActionExecutor.execute(PieOverlayService.this, longPress);
                endGesture();
            }
        };
        handler.postDelayed(dwellRunnable, cfg.dwellMs);
    }

    private void cancelDwell() {
        if (dwellRunnable != null) {
            handler.removeCallbacks(dwellRunnable);
            dwellRunnable = null;
        }
    }

    @Override
    public void onHandleUp(int edge, float rawX, float rawY) {
        if (edge != activeEdge) return;
        if (!gestureConsumed && pieView != null) {
            // 손을 떼는 순간의 위치로 마지막 계산
            pieView.updatePointer(rawX, rawY);
            int r = pieView.getHoverRing();
            int s = pieView.getHoverSlot();
            if (r >= 0 && s >= 0) {
                ActionSpec tap = cfg.rings[r].slot(s).tap;
                if (tap != null && !tap.isNone()) {
                    vibrate(Math.max(cfg.vibrationMs, 18));
                    ActionExecutor.execute(this, tap);
                }
            }
        }
        endGesture();
    }

    @Override
    public void onHandleCancel(int edge) {
        if (edge == activeEdge) endGesture();
    }

    private void endGesture() {
        cancelDwell();
        activeEdge = -1;
        gestureConsumed = false;
        hoverRing = -1;
        hoverSlot = -1;
        if (pieView != null) {
            try {
                wm.removeViewImmediate(pieView);
            } catch (Exception ignored) {
            }
            pieView = null;
        }
    }

    // ------------------------------------------------------------ helpers

    private void vibrate(int ms) {
        if (cfg == null || !cfg.vibrationEnabled || ms <= 0) return;
        try {
            Vibrator v;
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                v = vm != null ? vm.getDefaultVibrator() : null;
            } else {
                v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (v == null || !v.hasVibrator()) return;
            int amp = Math.max(1, Math.min(255, cfg.vibrationAmplitude));
            v.vibrate(VibrationEffect.createOneShot(ms, amp));
        } catch (Exception ignored) {
        }
    }

    private int readBatteryPercent() {
        try {
            Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery == null) return -1;
            int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (level < 0 || scale <= 0) return -1;
            return Math.round(level * 100f / scale);
        } catch (Exception e) {
            return -1;
        }
    }

    private void updateScreenSize() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                Rect b = wm.getCurrentWindowMetrics().getBounds();
                screenW = b.width();
                screenH = b.height();
            } else {
                DisplayMetrics m = new DisplayMetrics();
                wm.getDefaultDisplay().getRealMetrics(m);
                screenW = m.widthPixels;
                screenH = m.heightPixels;
            }
        } catch (Exception ignored) {
            DisplayMetrics m = getResources().getDisplayMetrics();
            screenW = m.widthPixels;
            screenH = m.heightPixels;
        }
        if (screenW <= 0) screenW = 1080;
        if (screenH <= 0) screenH = 1920;
    }

    private static float clamp(float v, float lo, float hi) {
        if (hi < lo) return (lo + hi) * 0.5f;
        return Math.max(lo, Math.min(hi, v));
    }
}
