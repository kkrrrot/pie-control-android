package com.wonseok.piecontrol;

import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.util.Locale;

/**
 * 카카오톡 바로가기 세 가지 방식
 * A) 오픈채팅/채널 URL → 카카오톡(또는 브라우저)으로 열기
 * B) 알림 기록의 PendingIntent 로 바로 열기
 * C) 접근성 서비스로 카카오톡 검색 → 방 클릭
 */
public final class KakaoLauncher {

    public static final String PKG = "com.kakao.talk";

    private KakaoLauncher() {
    }

    public static void openKakaoTalk(Context ctx) {
        Intent i;
        try {
            i = ctx.getPackageManager().getLaunchIntentForPackage(PKG);
        } catch (Exception e) {
            i = null;
        }
        if (i == null) {
            Ui.toast(ctx, "카카오톡이 설치되어 있지 않아요");
            return;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(i);
        } catch (Exception e) {
            Ui.toast(ctx, "카카오톡을 열지 못했어요");
        }
    }

    /** 설정된 방식에 따라 저장된 방 이름을 연다. */
    public static void openRoom(Context ctx, String roomName) {
        String name = roomName == null ? "" : roomName.trim();
        if (name.isEmpty()) {
            Ui.toast(ctx, "카카오톡 방 이름을 먼저 설정해 주세요");
            openKakaoTalk(ctx);
            return;
        }
        int mode = ConfigStore.load(ctx).kakaoMode;

        if (mode == PieConfig.KAKAO_AUTO || mode == PieConfig.KAKAO_NOTIFY_ONLY) {
            PendingIntent pi = KakaoRoomStore.getLive(name);
            if (pi != null) {
                try {
                    pi.send();
                    return;
                } catch (PendingIntent.CanceledException e) {
                    KakaoRoomStore.removeLive(name);
                } catch (Exception ignored) {
                    // 아래 대체 경로로
                }
            }
            if (mode == PieConfig.KAKAO_NOTIFY_ONLY) {
                openKakaoTalk(ctx);
                Ui.toast(ctx, "최근 알림 기록이 없어 카카오톡만 열었어요");
                return;
            }
            // AUTO → 접근성 자동 검색 시도
        }

        PieAccessibilityService svc = PieAccessibilityService.getInstance();
        if (svc != null) {
            openKakaoTalk(ctx);
            svc.startKakaoSearch(name);
            return;
        }
        openKakaoTalk(ctx);
        if (mode == PieConfig.KAKAO_ACCESS_ONLY) {
            Ui.toast(ctx, "접근성 서비스가 꺼져 있어 카카오톡만 열었어요");
        } else {
            Ui.toast(ctx, "접근성 서비스를 켜면 \"" + name + "\" 방을 자동으로 찾아 열어요");
        }
    }

    /** Mode A: 오픈채팅/채널 URL */
    public static void openUrl(Context ctx, String rawUrl) {
        String url = normalizeUrl(rawUrl);
        if (url == null) {
            Ui.toast(ctx, "링크 주소를 먼저 입력해 주세요");
            return;
        }
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.US);
        if (!(scheme.equals("http") || scheme.equals("https") || scheme.equals("kakaoopen"))) {
            Ui.toast(ctx, "지원하지 않는 링크 형식이에요 (http / https / kakaoopen)");
            return;
        }

        // 1) 카카오톡으로 직접 열기
        Intent toKakao = new Intent(Intent.ACTION_VIEW, uri);
        toKakao.setPackage(PKG);
        toKakao.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(toKakao);
            return;
        } catch (ActivityNotFoundException ignored) {
        } catch (Exception ignored) {
        }

        // 2) http/https 는 브라우저로 대체
        if (scheme.equals("http") || scheme.equals("https")) {
            Intent browser = new Intent(Intent.ACTION_VIEW, uri);
            browser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                ctx.startActivity(browser);
                return;
            } catch (Exception ignored) {
            }
        }
        Ui.toast(ctx, "링크를 열 수 있는 앱이 없어요");
    }

    public static String normalizeUrl(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.isEmpty()) return null;
        if (!s.contains("://")) s = "https://" + s;
        return s;
    }
}
