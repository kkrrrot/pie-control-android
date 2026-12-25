package com.wonseok.piecontrol;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/**
 * 카카오톡 알림에서 "어느 방인지(제목)" 와 contentIntent(PendingIntent)만 기억한다.
 * 메시지 내용은 저장하지 않는다.
 */
public class KakaoNotificationListenerService extends NotificationListenerService {

    private static final String KAKAO_PKG = "com.kakao.talk";

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            capture(sbn);
        } catch (Exception ignored) {
        }
    }

    private void capture(StatusBarNotification sbn) {
        if (sbn == null) return;
        if (!KAKAO_PKG.equals(sbn.getPackageName())) return;

        Notification n = sbn.getNotification();
        if (n == null) return;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        Bundle extra = n.extras;
        if (extra == null) return;

        CharSequence titleCs = extra.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE);
        if (titleCs == null || titleCs.toString().trim().isEmpty()) {
            titleCs = extra.getCharSequence(Notification.EXTRA_TITLE);
        }
        if (titleCs == null) return;

        String title = titleCs.toString().trim();
        if (title.isEmpty() || title.length() > 80) return;
        // 카카오톡 자체 요약 알림("카카오톡")은 채팅방이 아니다.
        if (title.equals("카카오톡") || title.equalsIgnoreCase("KakaoTalk")) return;

        boolean hasText = extra.getCharSequence(Notification.EXTRA_TEXT) != null
                || extra.getCharSequence(Notification.EXTRA_BIG_TEXT) != null;
        if (!hasText) {
            try {
                hasText = extra.getParcelableArray(Notification.EXTRA_MESSAGES) != null;
            } catch (Exception ignored) {
            }
        }
        boolean isOngoing = (n.flags & Notification.FLAG_ONGOING_EVENT) != 0;
        if (!hasText && isOngoing) return; // 서비스/콜 알림 등

        if (n.contentIntent != null) {
            KakaoRoomStore.putLive(title, n.contentIntent);
        }
        ConfigStore.addKakaoRoom(this, title, System.currentTimeMillis());
    }
}
