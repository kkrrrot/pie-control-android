package com.wonseok.piecontrol;

import android.content.Context;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.Looper;

import java.util.HashMap;
import java.util.Map;

/** 손전등 토글 (CameraManager.setTorchMode — 카메라 권한 필요 없음) */
public final class FlashlightController {

    private static final Map<String, Boolean> TORCH_ON = new HashMap<>();
    private static CameraManager registeredCm;

    private static final CameraManager.TorchCallback CALLBACK = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String cameraId, boolean enabled) {
            TORCH_ON.put(cameraId, enabled);
        }

        @Override
        public void onTorchModeUnavailable(String cameraId) {
            TORCH_ON.put(cameraId, false);
        }
    };

    private FlashlightController() {
    }

    public static void toggle(Context ctx) {
        Context app = ctx.getApplicationContext();
        CameraManager cm = (CameraManager) app.getSystemService(Context.CAMERA_SERVICE);
        if (cm == null) {
            Ui.toast(app, "카메라 서비스를 쓸 수 없어요");
            return;
        }
        try {
            String camId = findFlashCamera(cm);
            if (camId == null) {
                Ui.toast(app, "이 기기에는 손전등이 없어요");
                return;
            }
            ensureCallback(cm);
            boolean on = Boolean.TRUE.equals(TORCH_ON.get(camId));
            cm.setTorchMode(camId, !on);
            TORCH_ON.put(camId, !on);
            Ui.toast(app, !on ? "손전등 켜짐" : "손전등 꺼짐");
        } catch (CameraAccessException e) {
            Ui.toast(app, "카메라를 사용할 수 없어요 (다른 앱이 쓰고 있을 수 있어요)");
        } catch (Exception e) {
            Ui.toast(app, "손전등을 바꾸지 못했어요");
        }
    }

    @SuppressWarnings("deprecation")
    private static void ensureCallback(CameraManager cm) {
        if (registeredCm == cm) return;
        try {
            cm.registerTorchCallback(CALLBACK, new Handler(Looper.getMainLooper()));
            registeredCm = cm;
        } catch (Exception ignored) {
        }
    }

    private static String findFlashCamera(CameraManager cm) throws CameraAccessException {
        String fallback = null;
        String[] ids = cm.getCameraIdList();
        if (ids == null) return null;
        for (String id : ids) {
            CameraCharacteristics cc = cm.getCameraCharacteristics(id);
            Boolean has = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
            if (has != null && has) {
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) return id;
                if (fallback == null) fallback = id;
            }
        }
        return fallback;
    }
}
