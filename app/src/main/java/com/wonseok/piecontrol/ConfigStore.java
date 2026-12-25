package com.wonseok.piecontrol;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 설정 저장소. SharedPreferences 에 JSON(백업 문서와 같은 형식)으로 보관한다.
 */
public final class ConfigStore {

    private static final String PREFS = "pie_config";
    private static final String KEY_CONFIG = "config_json";
    private static final String KEY_PAUSED = "overlay_paused";

    private static PieConfig cached;

    private ConfigStore() {
    }

    public static synchronized PieConfig load(Context ctx) {
        if (cached != null) return cached;
        Context app = ctx.getApplicationContext();
        SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String json = sp.getString(KEY_CONFIG, null);
        if (json == null || json.isEmpty()) {
            cached = PieConfig.createDefault();
            return cached;
        }
        try {
            cached = PieConfig.fromJson(new JSONObject(json), null);
        } catch (Exception e) {
            cached = PieConfig.createDefault();
        }
        return cached;
    }

    public static synchronized void save(Context ctx, PieConfig cfg) {
        if (cfg == null) return;
        cfg.clamp();
        cached = cfg;
        Context app = ctx.getApplicationContext();
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CONFIG, cfg.toJson().toString())
                .apply();
    }

    public static synchronized void resetToDefaults(Context ctx) {
        PieConfig def = PieConfig.createDefault();
        Context app = ctx.getApplicationContext();
        // 서비스 ON/OFF 는 지금 상태를 유지한다.
        PieConfig cur = load(ctx);
        def.serviceEnabled = cur.serviceEnabled;
        save(app, def);
    }

    /** 백업 가져오기 등에서 설정 객체 전체를 교체할 때 */
    public static synchronized void replace(Context ctx, PieConfig cfg) {
        cached = null;
        save(ctx, cfg);
    }

    public static synchronized void invalidate() {
        cached = null;
    }

    /** 카카오톡 알림에서 잡은 방 이름을 최근 목록 맨 앞에 추가한다. (이름 + 시각만 저장) */
    public static synchronized void addKakaoRoom(Context ctx, String name, long ts) {
        if (name == null) return;
        name = name.trim();
        if (name.isEmpty()) return;
        PieConfig cfg = load(ctx);
        List<PieConfig.KakaoRoom> rooms = new ArrayList<>();
        rooms.add(new PieConfig.KakaoRoom(name, ts));
        for (PieConfig.KakaoRoom r : cfg.kakaoRooms) {
            if (r != null && r.name != null && !r.name.equals(name)) rooms.add(r);
            if (rooms.size() >= PieConfig.MAX_KAKAO_ROOMS) break;
        }
        cfg.kakaoRooms = rooms;
        save(ctx, cfg);
    }

    public static synchronized void clearKakaoRooms(Context ctx) {
        PieConfig cfg = load(ctx);
        cfg.kakaoRooms = new ArrayList<>();
        save(ctx, cfg);
    }

    public static synchronized void removeKakaoRoom(Context ctx, String name) {
        PieConfig cfg = load(ctx);
        Iterator<PieConfig.KakaoRoom> it = cfg.kakaoRooms.iterator();
        while (it.hasNext()) {
            PieConfig.KakaoRoom r = it.next();
            if (r.name != null && r.name.equals(name)) it.remove();
        }
        save(ctx, cfg);
    }

    public static boolean isPaused(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_PAUSED, false);
    }

    public static void setPaused(Context ctx, boolean paused) {
        ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(KEY_PAUSED, paused).apply();
    }
}
