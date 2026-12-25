package com.wonseok.piecontrol;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 설정 백업/복원 (JSON, schemaVersion 1).
 * 파일 입출력은 Storage Access Framework 로 MainActivity/KakaoSection 이 처리하고,
 * 여기서는 문자열 변환과 검증만 담당한다.
 */
public final class BackupManager {

    public static class ImportResult {
        public int actionCount;
        public int enabledTriggers;
        public int kakaoRooms;
        public String kakaoModeLabel;
        public List<String> warnings = new ArrayList<>();

        public String summary() {
            StringBuilder sb = new StringBuilder();
            sb.append("복원 완료 — 슬롯 동작 ").append(actionCount).append("개 · 엣지 트리거 ")
                    .append(enabledTriggers).append("개 · 카톡방 ").append(kakaoRooms).append("개 · 카카오 방식: ")
                    .append(kakaoModeLabel);
            if (!warnings.isEmpty()) {
                sb.append("\n참고: ").append(warnings.get(0));
                if (warnings.size() > 1) sb.append(" 외 ").append(warnings.size() - 1).append("건");
            }
            return sb.toString();
        }
    }

    private BackupManager() {
    }

    public static String exportJson(Context ctx) {
        PieConfig cfg = ConfigStore.load(ctx);
        JSONObject o = cfg.toJson();
        try {
            return o.toString(2);
        } catch (JSONException e) {
            return o.toString();
        }
    }

    public static ImportResult importJson(Context ctx, String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("내용이 비어 있어요.");
        }
        JSONObject root;
        try {
            root = new JSONObject(text.trim());
        } catch (JSONException e) {
            throw new IllegalArgumentException("JSON 형식이 올바르지 않아요. (" + e.getMessage() + ")");
        }

        String app = root.optString("app", "");
        if (!PieConfig.APP_TAG.equals(app)) {
            throw new IllegalArgumentException("파이 컨트롤 백업 파일이 아니에요. (app 값이 \"" + app + "\")");
        }
        int ver = root.optInt("schemaVersion", -1);
        if (ver < 1) {
            throw new IllegalArgumentException("schemaVersion 이 없어요. 백업 파일이 손상된 것 같아요.");
        }
        if (ver > PieConfig.SCHEMA_VERSION) {
            throw new IllegalArgumentException("더 새로운 버전(v" + ver + ")의 백업이에요. 앱을 최신 버전으로 올려 주세요.");
        }
        if (!root.has("slots") || !(root.opt("slots") instanceof JSONArray)) {
            throw new IllegalArgumentException("slots 항목이 없어요. 백업 파일이 손상된 것 같아요.");
        }

        List<String> warnings = new ArrayList<>();
        PieConfig cfg = PieConfig.fromJson(root, warnings);

        // 서비스 ON/OFF 는 지금 상태를 유지한다.
        PieConfig cur = ConfigStore.load(ctx);
        cfg.serviceEnabled = cur.serviceEnabled;

        ConfigStore.replace(ctx, cfg);
        PieOverlayService.reloadIfRunning(ctx);

        ImportResult result = new ImportResult();
        result.warnings = warnings;
        result.kakaoRooms = cfg.kakaoRooms.size();
        result.kakaoModeLabel = PieConfig.kakaoModeLabel(cfg.kakaoMode);
        if (cfg.left.enabled) result.enabledTriggers++;
        if (cfg.right.enabled) result.enabledTriggers++;
        if (cfg.bottom.enabled) result.enabledTriggers++;
        for (PieConfig.Ring r : cfg.rings) {
            if (!r.enabled) continue;
            for (int i = 0; i < r.slotCount; i++) {
                if (!r.slots[i].tap.isNone()) result.actionCount++;
                if (!r.slots[i].longPress.isNone()) result.actionCount++;
            }
        }
        return result;
    }
}
