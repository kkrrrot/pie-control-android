package com.wonseok.piecontrol;

import android.content.Context;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * 파이 칸 하나에 들어가는 동작 한 가지.
 * id 는 ActionCatalog 에 정의된 동작 종류, param 은 앱 패키지명 / URL / 카카오톡 방 이름.
 */
public class ActionSpec {
    public static final String NONE = "none";

    public String id = NONE;
    public String param = "";
    public String name = "";

    public ActionSpec() {
    }

    public ActionSpec(String id) {
        this.id = (id == null || id.isEmpty()) ? NONE : id;
    }

    public ActionSpec(String id, String param, String name) {
        this.id = (id == null || id.isEmpty()) ? NONE : id;
        this.param = param == null ? "" : param;
        this.name = name == null ? "" : name;
    }

    public boolean isNone() {
        return id == null || id.isEmpty() || NONE.equals(id);
    }

    public ActionSpec copy() {
        return new ActionSpec(id, param, name);
    }

    /** 목록에 보여 줄 전체 이름 (예: "앱 · 카메라") */
    public String displayName(Context ctx) {
        if (isNone()) return "비움";
        switch (id) {
            case ActionCatalog.ID_APP:
                return "앱 · " + (name.isEmpty() ? appName(ctx, param) : name);
            case ActionCatalog.ID_KAKAO_ROOM:
                return "카카오톡 방 · " + (param.isEmpty() ? "(방 이름 없음)" : param);
            case ActionCatalog.ID_KAKAO_URL:
                return "오픈채팅 링크 · " + (name.isEmpty() ? shorten(param, 26) : name);
            case ActionCatalog.ID_WEB:
                return "웹 · " + (name.isEmpty() ? shorten(param, 26) : name);
            default:
                return ActionCatalog.labelOf(id);
        }
    }

    /** 파이 칸 안에 그릴 아주 짧은 이름 (최대 4글자) */
    public String shortLabel(Context ctx) {
        if (isNone()) return "";
        switch (id) {
            case ActionCatalog.ID_APP:
                return truncate(name.isEmpty() ? appName(ctx, param) : name, 4);
            case ActionCatalog.ID_KAKAO_ROOM:
                return truncate(param.isEmpty() ? "카톡방" : param, 4);
            case ActionCatalog.ID_KAKAO_URL:
                return truncate(name.isEmpty() ? "오픈채팅" : name, 4);
            case ActionCatalog.ID_WEB:
                return truncate(name.isEmpty() ? "웹" : name, 4);
            default:
                return ActionCatalog.shortLabelOf(id);
        }
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", isNone() ? NONE : id);
            o.put("param", param == null ? "" : param);
            o.put("name", name == null ? "" : name);
        } catch (JSONException ignored) {
        }
        return o;
    }

    public static ActionSpec fromJson(JSONObject o) {
        if (o == null) return new ActionSpec();
        String id = o.optString("id", NONE);
        if (id == null || id.trim().isEmpty()) id = NONE;
        return new ActionSpec(id.trim(), o.optString("param", ""), o.optString("name", ""));
    }

    private static String appName(Context ctx, String pkg) {
        if (pkg == null || pkg.isEmpty()) return "(앱 없음)";
        try {
            android.content.pm.PackageManager pm = ctx.getPackageManager();
            String label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
            return label == null || label.isEmpty() ? pkg : label;
        } catch (Exception e) {
            return pkg;
        }
    }

    public static String truncate(String s, int maxCodePoints) {
        if (s == null) return "";
        s = s.trim();
        int n = s.codePointCount(0, s.length());
        if (n <= maxCodePoints) return s;
        int end = s.offsetByCodePoints(0, maxCodePoints);
        return s.substring(0, end);
    }

    private static String shorten(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        if (t.length() <= max) return t;
        return t.substring(0, max - 1) + "…";
    }
}
