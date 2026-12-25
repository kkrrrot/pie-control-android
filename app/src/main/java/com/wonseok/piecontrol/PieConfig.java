package com.wonseok.piecontrol;

import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 앱의 모든 설정값. JSON 백업 문서(schemaVersion 1)와 1:1로 대응한다.
 */
public class PieConfig {

    public static final int SCHEMA_VERSION = 1;
    public static final String APP_TAG = "pie-control-android";

    public static final int RING_COUNT = 3;
    public static final int MAX_SLOTS = 8;
    public static final int MAX_KAKAO_ROOMS = 40;

    public static final int THICK_MIN = 6, THICK_MAX = 36;
    public static final int LENGTH_MIN = 80, LENGTH_MAX = 600;
    public static final int OFFSET_MIN = -500, OFFSET_MAX = 500;
    public static final int HINT_MIN = 0, HINT_MAX = 60;
    public static final int RADIUS_MIN = 120, RADIUS_MAX = 300;
    public static final int TEXT_MIN = 8, TEXT_MAX = 24;
    public static final int OPACITY_MIN = 40, OPACITY_MAX = 100;
    public static final int DWELL_MIN = 300, DWELL_MAX = 1200;
    public static final int VIBMS_MIN = 10, VIBMS_MAX = 90;
    public static final int VIBAMP_MIN = 20, VIBAMP_MAX = 255;
    public static final int SLOT_MIN = 1, SLOT_MAX = 8;

    public static final int KAKAO_AUTO = 0;
    public static final int KAKAO_NOTIFY_ONLY = 1;
    public static final int KAKAO_ACCESS_ONLY = 2;

    public static final String DEFAULT_FOCUS_COLOR = "#FF3D8BFD";
    public static final String DEFAULT_NORMAL_COLOR = "#FF2B2D3A";
    public static final String DEFAULT_BORDER_COLOR = "#FF5A637A";
    public static final String DEFAULT_TEXT_COLOR = "#FFFFFFFF";

    public static class Trigger {
        public boolean enabled;
        public int thicknessDp;
        public int lengthDp;
        public int offsetDp;
        public int hintOpacity;

        public Trigger() {
        }

        public Trigger(boolean enabled, int thicknessDp, int lengthDp, int offsetDp, int hintOpacity) {
            this.enabled = enabled;
            this.thicknessDp = thicknessDp;
            this.lengthDp = lengthDp;
            this.offsetDp = offsetDp;
            this.hintOpacity = hintOpacity;
        }

        public Trigger copy() {
            return new Trigger(enabled, thicknessDp, lengthDp, offsetDp, hintOpacity);
        }

        public void clamp() {
            thicknessDp = clampInt(thicknessDp, THICK_MIN, THICK_MAX);
            lengthDp = clampInt(lengthDp, LENGTH_MIN, LENGTH_MAX);
            offsetDp = clampInt(offsetDp, OFFSET_MIN, OFFSET_MAX);
            hintOpacity = clampInt(hintOpacity, HINT_MIN, HINT_MAX);
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("enabled", enabled);
                o.put("thicknessDp", thicknessDp);
                o.put("lengthDp", lengthDp);
                o.put("offsetDp", offsetDp);
                o.put("hintOpacity", hintOpacity);
            } catch (JSONException ignored) {
            }
            return o;
        }

        public static Trigger fromJson(JSONObject o, Trigger def) {
            Trigger t = def.copy();
            if (o == null) return t;
            t.enabled = o.optBoolean("enabled", t.enabled);
            t.thicknessDp = clampInt(o.optInt("thicknessDp", t.thicknessDp), THICK_MIN, THICK_MAX);
            t.lengthDp = clampInt(o.optInt("lengthDp", t.lengthDp), LENGTH_MIN, LENGTH_MAX);
            t.offsetDp = clampInt(o.optInt("offsetDp", t.offsetDp), OFFSET_MIN, OFFSET_MAX);
            t.hintOpacity = clampInt(o.optInt("hintOpacity", t.hintOpacity), HINT_MIN, HINT_MAX);
            return t;
        }
    }

    public static class Appearance {
        public int pieRadiusDp = 200;
        public int textSizeSp = 11;
        public int opacity = 92;
        public String normalColor = DEFAULT_NORMAL_COLOR;
        public String focusColor = DEFAULT_FOCUS_COLOR;
        public String borderColor = DEFAULT_BORDER_COLOR;
        public String textColor = DEFAULT_TEXT_COLOR;
        public boolean showClockArc = true;

        public void clamp() {
            pieRadiusDp = clampInt(pieRadiusDp, RADIUS_MIN, RADIUS_MAX);
            textSizeSp = clampInt(textSizeSp, TEXT_MIN, TEXT_MAX);
            opacity = clampInt(opacity, OPACITY_MIN, OPACITY_MAX);
            normalColor = validColor(normalColor, DEFAULT_NORMAL_COLOR);
            focusColor = validColor(focusColor, DEFAULT_FOCUS_COLOR);
            borderColor = validColor(borderColor, DEFAULT_BORDER_COLOR);
            textColor = validColor(textColor, DEFAULT_TEXT_COLOR);
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("pieRadiusDp", pieRadiusDp);
                o.put("textSizeSp", textSizeSp);
                o.put("opacity", opacity);
                o.put("normalColor", normalColor);
                o.put("focusColor", focusColor);
                o.put("borderColor", borderColor);
                o.put("textColor", textColor);
                o.put("showClockArc", showClockArc);
            } catch (JSONException ignored) {
            }
            return o;
        }

        public static Appearance fromJson(JSONObject o, Appearance def) {
            Appearance a = new Appearance();
            a.pieRadiusDp = def.pieRadiusDp;
            a.textSizeSp = def.textSizeSp;
            a.opacity = def.opacity;
            a.normalColor = def.normalColor;
            a.focusColor = def.focusColor;
            a.borderColor = def.borderColor;
            a.textColor = def.textColor;
            a.showClockArc = def.showClockArc;
            if (o == null) return a;
            a.pieRadiusDp = clampInt(o.optInt("pieRadiusDp", a.pieRadiusDp), RADIUS_MIN, RADIUS_MAX);
            a.textSizeSp = clampInt(o.optInt("textSizeSp", a.textSizeSp), TEXT_MIN, TEXT_MAX);
            a.opacity = clampInt(o.optInt("opacity", a.opacity), OPACITY_MIN, OPACITY_MAX);
            a.normalColor = validColor(o.optString("normalColor", a.normalColor), DEFAULT_NORMAL_COLOR);
            a.focusColor = validColor(o.optString("focusColor", a.focusColor), DEFAULT_FOCUS_COLOR);
            a.borderColor = validColor(o.optString("borderColor", a.borderColor), DEFAULT_BORDER_COLOR);
            a.textColor = validColor(o.optString("textColor", a.textColor), DEFAULT_TEXT_COLOR);
            a.showClockArc = o.optBoolean("showClockArc", a.showClockArc);
            return a;
        }
    }

    public static class Slot {
        public ActionSpec tap = new ActionSpec();
        public ActionSpec longPress = new ActionSpec();

        public Slot copy() {
            Slot s = new Slot();
            s.tap = tap.copy();
            s.longPress = longPress.copy();
            return s;
        }
    }

    public static class Ring {
        public int level = 1;
        public boolean enabled = true;
        public int slotCount = 4;
        public Slot[] slots = new Slot[MAX_SLOTS];

        public Ring(int level) {
            this.level = level;
            for (int i = 0; i < MAX_SLOTS; i++) slots[i] = new Slot();
        }

        public Slot slot(int i) {
            return slots[clampInt(i, 0, MAX_SLOTS - 1)];
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("level", level);
                o.put("enabled", enabled);
                o.put("slotCount", clampInt(slotCount, SLOT_MIN, SLOT_MAX));
                JSONArray items = new JSONArray();
                for (int i = 0; i < MAX_SLOTS; i++) {
                    JSONObject it = new JSONObject();
                    it.put("tap", slots[i].tap.toJson());
                    it.put("longPress", slots[i].longPress.toJson());
                    items.put(it);
                }
                o.put("items", items);
            } catch (JSONException ignored) {
            }
            return o;
        }

        public static Ring fromJson(JSONObject o, int level, List<String> warnings) {
            Ring r = new Ring(level);
            if (o == null) return r;
            r.enabled = o.optBoolean("enabled", true);
            r.slotCount = clampInt(o.optInt("slotCount", 4), SLOT_MIN, SLOT_MAX);
            JSONArray items = o.optJSONArray("items");
            if (items != null) {
                for (int i = 0; i < MAX_SLOTS; i++) {
                    JSONObject it = items.optJSONObject(i);
                    if (it == null) continue;
                    r.slots[i].tap = parseAction(it.optJSONObject("tap"), warnings);
                    r.slots[i].longPress = parseAction(it.optJSONObject("longPress"), warnings);
                }
            }
            return r;
        }

        private static ActionSpec parseAction(JSONObject o, List<String> warnings) {
            ActionSpec spec = ActionSpec.fromJson(o);
            if (spec.isNone()) return new ActionSpec();
            if (!ActionCatalog.isKnown(spec.id)) {
                if (warnings != null) warnings.add("알 수 없는 동작 '" + spec.id + "'은(는) 비움으로 바꿨어요");
                return new ActionSpec();
            }
            return spec;
        }
    }

    public static class KakaoRoom {
        public String name = "";
        public long lastSeen = 0L;

        public KakaoRoom() {
        }

        public KakaoRoom(String name, long lastSeen) {
            this.name = name == null ? "" : name;
            this.lastSeen = lastSeen;
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("name", name);
                o.put("lastSeen", lastSeen);
            } catch (JSONException ignored) {
            }
            return o;
        }
    }

    // ---------------------------------------------------------------- fields

    public boolean serviceEnabled = false;
    public int dwellMs = 650;
    public boolean vibrationEnabled = true;
    public int vibrationMs = 25;
    public int vibrationAmplitude = 110;

    public Trigger left = new Trigger(true, 18, 220, 0, 30);
    public Trigger right = new Trigger(false, 18, 220, 0, 30);
    public Trigger bottom = new Trigger(false, 20, 220, 0, 30);

    public Appearance appearance = new Appearance();

    public int kakaoMode = KAKAO_AUTO;
    public List<KakaoRoom> kakaoRooms = new ArrayList<>();

    public Ring[] rings = new Ring[RING_COUNT];

    public PieConfig() {
        for (int i = 0; i < RING_COUNT; i++) rings[i] = new Ring(i + 1);
    }

    public void clamp() {
        dwellMs = clampInt(dwellMs, DWELL_MIN, DWELL_MAX);
        vibrationMs = clampInt(vibrationMs, VIBMS_MIN, VIBMS_MAX);
        vibrationAmplitude = clampInt(vibrationAmplitude, VIBAMP_MIN, VIBAMP_MAX);
        left.clamp();
        right.clamp();
        bottom.clamp();
        appearance.clamp();
        if (kakaoMode < KAKAO_AUTO || kakaoMode > KAKAO_ACCESS_ONLY) kakaoMode = KAKAO_AUTO;
        for (Ring r : rings) {
            r.slotCount = clampInt(r.slotCount, SLOT_MIN, SLOT_MAX);
        }
        if (kakaoRooms.size() > MAX_KAKAO_ROOMS) {
            kakaoRooms = new ArrayList<>(kakaoRooms.subList(0, MAX_KAKAO_ROOMS));
        }
    }

    public boolean hasAnyTrigger() {
        return left.enabled || right.enabled || bottom.enabled;
    }

    // ---------------------------------------------------------------- default

    public static PieConfig createDefault() {
        PieConfig c = new PieConfig();
        c.serviceEnabled = false;
        c.left = new Trigger(true, 18, 220, 0, 30);
        c.right = new Trigger(false, 18, 220, 0, 30);
        c.bottom = new Trigger(false, 20, 220, 0, 30);
        c.appearance = new Appearance();
        c.kakaoMode = KAKAO_AUTO;

        // 1단 (안쪽): 내비게이션 + 알림창
        Ring r1 = c.rings[0];
        r1.enabled = true;
        r1.slotCount = 4;
        r1.slots[0].tap = new ActionSpec(ActionCatalog.ID_NAV_BACK);
        r1.slots[1].tap = new ActionSpec(ActionCatalog.ID_NAV_HOME);
        r1.slots[2].tap = new ActionSpec(ActionCatalog.ID_NAV_RECENTS);
        r1.slots[3].tap = new ActionSpec(ActionCatalog.ID_NOTIFICATIONS_SHADE);

        // 2단 (중간): 빠른 설정
        Ring r2 = c.rings[1];
        r2.enabled = true;
        r2.slotCount = 4;
        r2.slots[0].tap = new ActionSpec(ActionCatalog.ID_QUICK_SETTINGS);
        r2.slots[1].tap = new ActionSpec(ActionCatalog.ID_FLASHLIGHT);
        r2.slots[2].tap = new ActionSpec(ActionCatalog.ID_PANEL_INTERNET);
        r2.slots[2].longPress = new ActionSpec(ActionCatalog.ID_SETTINGS_WIFI);
        r2.slots[3].tap = new ActionSpec(ActionCatalog.ID_RINGER_CYCLE);
        r2.slots[3].longPress = new ActionSpec(ActionCatalog.ID_SETTINGS_SOUND);

        // 3단 (바깥): 편의 기능
        Ring r3 = c.rings[2];
        r3.enabled = true;
        r3.slotCount = 4;
        r3.slots[0].tap = new ActionSpec(ActionCatalog.ID_BRIGHTNESS_CYCLE);
        r3.slots[0].longPress = new ActionSpec(ActionCatalog.ID_SETTINGS_DISPLAY);
        r3.slots[1].tap = new ActionSpec(ActionCatalog.ID_VOLUME_UI);
        r3.slots[2].tap = new ActionSpec(ActionCatalog.ID_NAV_SCREENSHOT);
        r3.slots[3].tap = new ActionSpec(ActionCatalog.ID_KAKAO_APP);

        c.clamp();
        return c;
    }

    // ---------------------------------------------------------------- JSON out

    public JSONObject toJson() {
        JSONObject root = new JSONObject();
        try {
            root.put("schemaVersion", SCHEMA_VERSION);
            root.put("app", APP_TAG);
            root.put("exportedAt", isoNow());

            JSONObject settings = new JSONObject();
            settings.put("serviceEnabled", serviceEnabled);
            settings.put("dwellMs", dwellMs);
            settings.put("vibrationEnabled", vibrationEnabled);
            settings.put("vibrationMs", vibrationMs);
            settings.put("vibrationAmplitude", vibrationAmplitude);
            root.put("settings", settings);

            JSONObject triggers = new JSONObject();
            triggers.put("left", left.toJson());
            triggers.put("right", right.toJson());
            triggers.put("bottom", bottom.toJson());
            root.put("triggers", triggers);

            root.put("appearance", appearance.toJson());

            JSONObject kakao = new JSONObject();
            kakao.put("mode", kakaoModeString(kakaoMode));
            JSONArray rooms = new JSONArray();
            for (KakaoRoom r : kakaoRooms) rooms.put(r.toJson());
            kakao.put("rooms", rooms);
            root.put("kakao", kakao);

            JSONArray slots = new JSONArray();
            for (Ring r : rings) slots.put(r.toJson());
            root.put("slots", slots);
        } catch (JSONException ignored) {
        }
        return root;
    }

    // ---------------------------------------------------------------- JSON in

    public static PieConfig fromJson(JSONObject root, List<String> warnings) {
        PieConfig c = new PieConfig();
        PieConfig def = PieConfig.createDefault();
        if (root == null) return def;

        JSONObject settings = root.optJSONObject("settings");
        if (settings != null) {
            c.serviceEnabled = settings.optBoolean("serviceEnabled", def.serviceEnabled);
            c.dwellMs = clampInt(settings.optInt("dwellMs", def.dwellMs), DWELL_MIN, DWELL_MAX);
            c.vibrationEnabled = settings.optBoolean("vibrationEnabled", def.vibrationEnabled);
            c.vibrationMs = clampInt(settings.optInt("vibrationMs", def.vibrationMs), VIBMS_MIN, VIBMS_MAX);
            c.vibrationAmplitude = clampInt(settings.optInt("vibrationAmplitude", def.vibrationAmplitude), VIBAMP_MIN, VIBAMP_MAX);
        }

        JSONObject triggers = root.optJSONObject("triggers");
        if (triggers != null) {
            c.left = Trigger.fromJson(triggers.optJSONObject("left"), def.left);
            c.right = Trigger.fromJson(triggers.optJSONObject("right"), def.right);
            c.bottom = Trigger.fromJson(triggers.optJSONObject("bottom"), def.bottom);
        }

        c.appearance = Appearance.fromJson(root.optJSONObject("appearance"), def.appearance);

        JSONObject kakao = root.optJSONObject("kakao");
        c.kakaoRooms = new ArrayList<>();
        if (kakao != null) {
            c.kakaoMode = parseKakaoMode(kakao.opt("mode"));
            JSONArray rooms = kakao.optJSONArray("rooms");
            if (rooms != null) {
                for (int i = 0; i < rooms.length() && c.kakaoRooms.size() < MAX_KAKAO_ROOMS; i++) {
                    Object item = rooms.opt(i);
                    String name = null;
                    long ts = 0L;
                    if (item instanceof JSONObject) {
                        JSONObject ro = (JSONObject) item;
                        name = ro.optString("name", "");
                        ts = ro.optLong("lastSeen", 0L);
                    } else if (item instanceof String) {
                        name = (String) item;
                    }
                    name = name == null ? "" : name.trim();
                    if (name.isEmpty()) continue;
                    c.kakaoRooms.add(new KakaoRoom(name, ts));
                }
            }
        }

        JSONArray slots = root.optJSONArray("slots");
        JSONObject[] ringObjs = new JSONObject[RING_COUNT];
        if (slots != null) {
            for (int i = 0; i < slots.length(); i++) {
                JSONObject ro = slots.optJSONObject(i);
                if (ro == null) continue;
                int level = clampInt(ro.optInt("level", i + 1), 1, RING_COUNT);
                ringObjs[level - 1] = ro;
            }
        }
        for (int lvl = 0; lvl < RING_COUNT; lvl++) {
            if (ringObjs[lvl] != null) {
                c.rings[lvl] = Ring.fromJson(ringObjs[lvl], lvl + 1, warnings);
            } else {
                // 백업에 이 단계가 없으면 기본값을 쓴다.
                c.rings[lvl] = def.rings[lvl];
            }
        }

        c.clamp();
        return c;
    }

    public static String kakaoModeString(int mode) {
        switch (mode) {
            case KAKAO_NOTIFY_ONLY: return "notify";
            case KAKAO_ACCESS_ONLY: return "accessibility";
            default: return "auto";
        }
    }

    public static String kakaoModeLabel(int mode) {
        switch (mode) {
            case KAKAO_NOTIFY_ONLY: return "알림 기록만";
            case KAKAO_ACCESS_ONLY: return "접근성 자동 검색만";
            default: return "알림 기록 우선";
        }
    }

    private static int parseKakaoMode(Object v) {
        if (v instanceof Number) {
            int n = ((Number) v).intValue();
            return (n >= KAKAO_AUTO && n <= KAKAO_ACCESS_ONLY) ? n : KAKAO_AUTO;
        }
        if (v instanceof String) {
            String s = ((String) v).trim().toLowerCase(Locale.US);
            if (s.equals("notify") || s.equals("notify_only") || s.equals("1")) return KAKAO_NOTIFY_ONLY;
            if (s.equals("accessibility") || s.equals("accessibility_only") || s.equals("access") || s.equals("2")) {
                return KAKAO_ACCESS_ONLY;
            }
        }
        return KAKAO_AUTO;
    }

    // ---------------------------------------------------------------- utils

    public static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public static String validColor(String color, String fallback) {
        if (color == null) return fallback;
        String s = color.trim();
        if (s.isEmpty()) return fallback;
        if (!s.startsWith("#")) s = "#" + s;
        try {
            Color.parseColor(s);
            return s.toUpperCase(Locale.US);
        } catch (Exception e) {
            return fallback;
        }
    }

    public static String colorHex(int color) {
        return String.format(Locale.US, "#%08X", color | 0xFF000000);
    }

    public static String isoNow() {
        return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(new Date());
    }
}
