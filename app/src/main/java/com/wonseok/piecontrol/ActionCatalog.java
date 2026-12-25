package com.wonseok.piecontrol;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 파이 칸에 넣을 수 있는 내장 동작 전체 목록.
 * 실제 실행은 ActionExecutor 가 맡고, 여기서는 이름/분류/아이콘 정보만 관리한다.
 */
public final class ActionCatalog {

    public static final String CAT_SYSTEM = "system";
    public static final String CAT_NAV = "navigation";
    public static final String CAT_KAKAO = "kakao";
    public static final String CAT_WEB = "web";
    public static final String CAT_APP = "app";
    public static final String CAT_NONE = "none";

    public static final int PARAM_NONE = 0;
    public static final int PARAM_ROOM = 1;
    public static final int PARAM_URL = 2;
    public static final int PARAM_APP = 3;

    // 직접 토글 / 패널 / 설정 화면
    public static final String ID_FLASHLIGHT = "flashlight";
    public static final String ID_AUTO_ROTATE = "auto_rotate";
    public static final String ID_RINGER_CYCLE = "ringer_cycle";
    public static final String ID_RINGER_NORMAL = "ringer_normal";
    public static final String ID_RINGER_VIBRATE = "ringer_vibrate";
    public static final String ID_RINGER_SILENT = "ringer_silent";
    public static final String ID_DND_TOGGLE = "dnd_toggle";
    public static final String ID_BRIGHTNESS_CYCLE = "brightness_cycle";
    public static final String ID_VOLUME_UI = "volume_ui";
    public static final String ID_VOLUME_PANEL = "volume_panel";
    public static final String ID_NOTIFICATIONS_SHADE = "notifications_shade";
    public static final String ID_QUICK_SETTINGS = "quick_settings";
    public static final String ID_PANEL_INTERNET = "panel_internet";
    public static final String ID_PANEL_WIFI = "panel_wifi";
    public static final String ID_PANEL_NFC = "panel_nfc";
    public static final String ID_SETTINGS_WIFI = "settings_wifi";
    public static final String ID_SETTINGS_BLUETOOTH = "settings_bluetooth";
    public static final String ID_SETTINGS_MOBILE_DATA = "settings_mobile_data";
    public static final String ID_SETTINGS_AIRPLANE = "settings_airplane";
    public static final String ID_SETTINGS_HOTSPOT = "settings_hotspot";
    public static final String ID_SETTINGS_LOCATION = "settings_location";
    public static final String ID_SETTINGS_DISPLAY = "settings_display";
    public static final String ID_SETTINGS_SOUND = "settings_sound";
    public static final String ID_SETTINGS_BATTERY = "settings_battery";
    public static final String ID_SETTINGS_APPS = "settings_apps";
    public static final String ID_SETTINGS_NOTIFICATIONS = "settings_notifications";
    public static final String ID_SETTINGS_DATETIME = "settings_datetime";
    public static final String ID_SETTINGS_ACCESSIBILITY = "settings_accessibility";
    public static final String ID_SETTINGS_DEVELOPER = "settings_developer";
    public static final String ID_SETTINGS_MAIN = "settings_main";

    // 내비게이션 (접근성 서비스)
    public static final String ID_NAV_BACK = "nav_back";
    public static final String ID_NAV_HOME = "nav_home";
    public static final String ID_NAV_RECENTS = "nav_recents";
    public static final String ID_NAV_LOCK = "nav_lock";
    public static final String ID_NAV_POWER = "nav_power";
    public static final String ID_NAV_SPLIT = "nav_split";
    public static final String ID_NAV_SCREENSHOT = "nav_screenshot";

    // 기타
    public static final String ID_KAKAO_ROOM = "kakao_room";
    public static final String ID_KAKAO_URL = "kakao_url";
    public static final String ID_KAKAO_APP = "kakao_app";
    public static final String ID_WEB = "web";
    public static final String ID_APP = "app";

    public static class Entry {
        public final String id;
        public final String category;
        public final String label;
        public final String shortLabel;
        public final String description;
        public final int paramType;

        Entry(String id, String category, String label, String shortLabel, String description, int paramType) {
            this.id = id;
            this.category = category;
            this.label = label;
            this.shortLabel = shortLabel;
            this.description = description;
            this.paramType = paramType;
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final Map<String, Entry> BY_ID = new LinkedHashMap<>();

    static {
        // --- 직접 토글 ---
        add(ID_FLASHLIGHT, CAT_SYSTEM, "손전등", "손전등", "손전등 켜기 · 끄기", PARAM_NONE);
        add(ID_AUTO_ROTATE, CAT_SYSTEM, "자동 회전", "회전", "화면 자동 회전 켜기 · 끄기", PARAM_NONE);
        add(ID_RINGER_CYCLE, CAT_SYSTEM, "소리 모드 순환", "소리", "벨소리 → 진동 → 무음 순서로 바뀜", PARAM_NONE);
        add(ID_RINGER_NORMAL, CAT_SYSTEM, "벨소리 모드", "벨소리", "벨소리 모드로 바꾸기", PARAM_NONE);
        add(ID_RINGER_VIBRATE, CAT_SYSTEM, "진동 모드", "진동", "진동 모드로 바꾸기", PARAM_NONE);
        add(ID_RINGER_SILENT, CAT_SYSTEM, "무음 모드", "무음", "무음 모드로 바꾸기 (방해 금지 접근 필요)", PARAM_NONE);
        add(ID_DND_TOGGLE, CAT_SYSTEM, "방해 금지 모드", "방해금지", "방해 금지 켜기 · 끄기", PARAM_NONE);
        add(ID_BRIGHTNESS_CYCLE, CAT_SYSTEM, "화면 밝기 조절", "밝기", "30% → 60% → 100% 순서로 바뀜", PARAM_NONE);
        add(ID_VOLUME_UI, CAT_SYSTEM, "미디어 볼륨 조절창", "볼륨", "시스템 볼륨 조절 UI를 띄움", PARAM_NONE);
        add(ID_NOTIFICATIONS_SHADE, CAT_SYSTEM, "알림창 내리기", "알림", "알림 창을 아래로 내림 (접근성)", PARAM_NONE);
        add(ID_QUICK_SETTINGS, CAT_SYSTEM, "빠른 설정 열기", "빠른설정", "상단 빠른 설정 패널을 엶 (접근성)", PARAM_NONE);

        // --- 패널 (Android 10+) ---
        add(ID_PANEL_INTERNET, CAT_SYSTEM, "인터넷 패널 (Wi-Fi·데이터)", "Wi-Fi", "인터넷 연결 패널을 엶", PARAM_NONE);
        add(ID_PANEL_WIFI, CAT_SYSTEM, "Wi-Fi 패널", "WiFi", "Wi-Fi 패널을 엶", PARAM_NONE);
        add(ID_VOLUME_PANEL, CAT_SYSTEM, "볼륨 패널", "볼륨패널", "시스템 볼륨 패널을 엶", PARAM_NONE);
        add(ID_PANEL_NFC, CAT_SYSTEM, "NFC 패널", "NFC", "NFC 패널을 엶", PARAM_NONE);

        // --- 설정 화면 ---
        add(ID_SETTINGS_WIFI, CAT_SYSTEM, "Wi-Fi 설정", "WiFi설정", "Wi-Fi 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_BLUETOOTH, CAT_SYSTEM, "블루투스 설정", "블루투스", "블루투스 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_MOBILE_DATA, CAT_SYSTEM, "모바일 데이터 설정", "데이터", "모바일 데이터 · 로밍 설정", PARAM_NONE);
        add(ID_SETTINGS_AIRPLANE, CAT_SYSTEM, "비행기 모드 설정", "비행기", "비행기 모드 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_HOTSPOT, CAT_SYSTEM, "핫스팟 · 테더링 설정", "핫스팟", "네트워크 · 핫스팟 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_LOCATION, CAT_SYSTEM, "위치(GPS) 설정", "위치", "위치 서비스 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_DISPLAY, CAT_SYSTEM, "화면 · 다크 모드 설정", "화면", "화면 · 밝기 · 다크 모드 설정", PARAM_NONE);
        add(ID_SETTINGS_SOUND, CAT_SYSTEM, "소리 설정", "소리설정", "소리 · 진동 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_BATTERY, CAT_SYSTEM, "배터리 세이버", "배터리", "배터리 세이버 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_APPS, CAT_SYSTEM, "앱 설정", "앱설정", "애플리케이션 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_NOTIFICATIONS, CAT_SYSTEM, "알림 설정", "알림설정", "알림 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_DATETIME, CAT_SYSTEM, "날짜 · 시간 설정", "시간", "날짜 · 시간 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_ACCESSIBILITY, CAT_SYSTEM, "접근성 설정", "접근성", "접근성 설정 화면", PARAM_NONE);
        add(ID_SETTINGS_DEVELOPER, CAT_SYSTEM, "개발자 옵션", "개발자", "개발자 옵션 화면", PARAM_NONE);
        add(ID_SETTINGS_MAIN, CAT_SYSTEM, "시스템 설정", "설정", "기본 설정 앱 열기", PARAM_NONE);

        // --- 내비게이션 ---
        add(ID_NAV_BACK, CAT_NAV, "뒤로 가기", "뒤로", "이전 화면으로 (접근성)", PARAM_NONE);
        add(ID_NAV_HOME, CAT_NAV, "홈", "홈", "홈 화면으로 (접근성)", PARAM_NONE);
        add(ID_NAV_RECENTS, CAT_NAV, "최근 앱", "최근", "최근 사용한 앱 목록 (접근성)", PARAM_NONE);
        add(ID_NAV_LOCK, CAT_NAV, "화면 잠금", "잠금", "화면 끄고 잠금 (Android 9+)", PARAM_NONE);
        add(ID_NAV_POWER, CAT_NAV, "전원 메뉴", "전원", "전원 메뉴 열기 (접근성)", PARAM_NONE);
        add(ID_NAV_SPLIT, CAT_NAV, "분할 화면", "분할", "화면 분할 켜기 (접근성)", PARAM_NONE);
        add(ID_NAV_SCREENSHOT, CAT_NAV, "스크린샷", "캡처", "화면 캡처 (Android 14+)", PARAM_NONE);

        // --- 카카오톡 ---
        add(ID_KAKAO_ROOM, CAT_KAKAO, "카카오톡 채팅방", "카톡방", "저장한 방 이름으로 카카오톡 방 열기", PARAM_ROOM);
        add(ID_KAKAO_URL, CAT_KAKAO, "카카오톡 오픈채팅 · 채널 링크", "오픈채팅", "open.kakao.com / pf.kakao.com 링크 열기", PARAM_URL);
        add(ID_KAKAO_APP, CAT_KAKAO, "카카오톡 열기", "카톡", "카카오톡 앱만 실행", PARAM_NONE);

        // --- 웹 / 앱 ---
        add(ID_WEB, CAT_WEB, "웹 링크 열기", "웹", "저장한 주소를 브라우저로 열기", PARAM_URL);
        add(ID_APP, CAT_APP, "앱 실행", "앱", "설치된 앱 실행", PARAM_APP);

        // --- 비움 ---
        add(ActionSpec.NONE, CAT_NONE, "비움", "", "이 칸을 비워 둡니다", PARAM_NONE);
    }

    private ActionCatalog() {
    }

    private static void add(String id, String category, String label, String shortLabel, String description, int paramType) {
        Entry e = new Entry(id, category, label, shortLabel, description, paramType);
        ENTRIES.add(e);
        BY_ID.put(id, e);
    }

    public static List<Entry> all() {
        return Collections.unmodifiableList(ENTRIES);
    }

    public static List<Entry> byCategory(String category) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : ENTRIES) {
            if (e.category.equals(category)) out.add(e);
        }
        return out;
    }

    public static Entry get(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static boolean isKnown(String id) {
        return id != null && (BY_ID.containsKey(id) || ActionSpec.NONE.equals(id));
    }

    public static String labelOf(String id) {
        Entry e = get(id);
        return e == null ? "알 수 없는 동작" : e.label;
    }

    public static String shortLabelOf(String id) {
        Entry e = get(id);
        return e == null ? "" : e.shortLabel;
    }

    public static String categoryTitle(String key) {
        switch (key) {
            case CAT_SYSTEM: return "빠른 설정 · 시스템";
            case CAT_NAV: return "내비게이션";
            case CAT_KAKAO: return "카카오톡";
            case CAT_WEB: return "웹 링크";
            case CAT_APP: return "앱";
            case CAT_NONE: return "비움";
            default: return "전체";
        }
    }
}
