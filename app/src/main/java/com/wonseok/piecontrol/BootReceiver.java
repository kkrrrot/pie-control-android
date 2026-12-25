package com.wonseok.piecontrol;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** 재부팅 / 앱 업데이트 후 서비스가 켜져 있었으면 엣지 오버레이를 다시 시작한다. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }
        try {
            PieConfig cfg = ConfigStore.load(context);
            if (!cfg.serviceEnabled) return;
            if (ConfigStore.isPaused(context)) return;
            if (!Settings.canDrawOverlays(context)) return;
            PieOverlayService.start(context);
        } catch (Exception ignored) {
        }
    }
}
