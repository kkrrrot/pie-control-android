package com.wonseok.piecontrol;

import android.app.PendingIntent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 카카오톡 알림에서 잡은 "바로 열기" PendingIntent 를 프로세스 메모리에만 보관한다.
 * (방 이름 → 최근 알림의 contentIntent). 재부팅/프로세스 종료 후에는 비워진다.
 */
public final class KakaoRoomStore {

    private static final int MAX_LIVE = 80;

    private static final Map<String, PendingIntent> LIVE =
            new LinkedHashMap<String, PendingIntent>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, PendingIntent> eldest) {
                    return size() > MAX_LIVE;
                }
            };

    private KakaoRoomStore() {
    }

    public static synchronized void putLive(String roomName, PendingIntent intent) {
        if (roomName == null || intent == null) return;
        String key = roomName.trim();
        if (key.isEmpty()) return;
        LIVE.remove(key);
        LIVE.put(key, intent);
    }

    public static synchronized PendingIntent getLive(String roomName) {
        if (roomName == null) return null;
        return LIVE.get(roomName.trim());
    }

    public static synchronized void removeLive(String roomName) {
        if (roomName != null) LIVE.remove(roomName.trim());
    }

    public static synchronized void clear() {
        LIVE.clear();
    }

    public static synchronized int liveCount() {
        return LIVE.size();
    }
}
