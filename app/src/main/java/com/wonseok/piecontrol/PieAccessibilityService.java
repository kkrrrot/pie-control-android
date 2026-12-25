package com.wonseok.piecontrol;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1) 전역 동작(뒤로/홈/최근 앱/알림창/빠른 설정/전원 메뉴/분할 화면/화면 잠금/스크린샷)
 * 2) 사용자가 파이의 "카카오톡 방" 칸을 눌렀을 때만 실행되는 짧은(최대 5초) 카카오톡 자동 검색.
 *
 * 자동 검색은 사용자가 직접 실행한 경우에만 동작하고, 성공/실패/화면 이탈 시 즉시 정리된다.
 */
public class PieAccessibilityService extends AccessibilityService {

    private static final String KAKAO_PKG = "com.kakao.talk";
    private static final long SEARCH_TIMEOUT_MS = 5000L;
    private static final long POLL_INTERVAL_MS = 280L;
    private static final long LAUNCH_GRACE_MS = 1500L;

    private static final int STEP_SEARCH_BTN = 0;
    private static final int STEP_SEARCH_INPUT = 1;
    private static final int STEP_RESULT = 2;

    private static PieAccessibilityService instance;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private String targetRoom;
    private int step;
    private long searchStartMs;
    private int textSetFailCount;
    private long lastSearchClickMs;

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            tick();
        }
    };

    public static PieAccessibilityService getInstance() {
        return instance;
    }

    /** 설정(Settings.Secure)에서 이 접근성 서비스가 켜져 있는지 확인 */
    public static boolean isEnabled(Context ctx) {
        try {
            ComponentName cn = new ComponentName(ctx.getApplicationContext(), PieAccessibilityService.class);
            String enabled = Settings.Secure.getString(
                    ctx.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (enabled == null || enabled.isEmpty()) return false;
            String full = cn.flattenToString();
            String shortName = cn.flattenToShortString();
            for (String s : enabled.split(":")) {
                String t = s.trim();
                if (t.equalsIgnoreCase(full) || t.equalsIgnoreCase(shortName)) return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        if (instance == this) instance = null;
        cancelSearch();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        cancelSearch();
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // 이벤트 구독 없음 — 자동 검색/전역 동작은 명시적으로 호출될 때만 실행된다.
    }

    @Override
    public void onInterrupt() {
    }

    // ------------------------------------------------------------ 전역 동작

    /** 접근성 전역 동작 실행. 서비스가 꺼져 있으면 안내 후 false. */
    public static boolean performGlobal(Context ctx, int globalAction) {
        PieAccessibilityService s = instance;
        if (s == null) {
            Ui.toast(ctx, "접근성 서비스를 켜야 사용할 수 있어요");
            ActionExecutor.openAccessibilitySettings(ctx);
            return false;
        }
        try {
            return s.performGlobalAction(globalAction);
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------ 카카오톡 자동 검색

    public void startKakaoSearch(String roomName) {
        if (roomName == null || roomName.trim().isEmpty()) return;
        handler.removeCallbacks(pollTask);
        targetRoom = roomName.trim();
        step = STEP_SEARCH_BTN;
        searchStartMs = SystemClock.uptimeMillis();
        textSetFailCount = 0;
        lastSearchClickMs = 0L;
        handler.postDelayed(pollTask, 400L);
    }

    public void cancelSearch() {
        handler.removeCallbacks(pollTask);
        targetRoom = null;
    }

    public boolean isSearching() {
        return targetRoom != null;
    }

    private void finishSearch(boolean timedOut) {
        handler.removeCallbacks(pollTask);
        String room = targetRoom;
        targetRoom = null;
        if (timedOut && room != null) {
            Ui.toast(this, "카카오톡에서 \"" + room + "\" 방을 찾지 못했어요");
        }
    }

    private void tick() {
        if (targetRoom == null) return;
        long now = SystemClock.uptimeMillis();
        if (now - searchStartMs > SEARCH_TIMEOUT_MS) {
            finishSearch(true);
            return;
        }

        AccessibilityNodeInfo root = null;
        try {
            root = getRootInActiveWindow();
        } catch (Exception ignored) {
        }
        String pkg = (root != null && root.getPackageName() != null) ? root.getPackageName().toString() : "";
        if (!KAKAO_PKG.equals(pkg)) {
            // 앱을 여는 시간을 잠깐 기다려 준 뒤, 그 너머로도 카카오톡이 아니면 중단한다.
            if (now - searchStartMs > LAUNCH_GRACE_MS) {
                finishSearch(false);
                return;
            }
            handler.postDelayed(pollTask, POLL_INTERVAL_MS);
            return;
        }

        try {
            if (step == STEP_SEARCH_BTN) {
                AccessibilityNodeInfo btn = findSearchButton(root);
                if (btn != null && clickNode(btn)) {
                    step = STEP_SEARCH_INPUT;
                    lastSearchClickMs = now;
                }
            } else if (step == STEP_SEARCH_INPUT) {
                AccessibilityNodeInfo edit = findEditText(root);
                if (edit != null) {
                    if (setText(edit, targetRoom)) {
                        step = STEP_RESULT;
                    } else {
                        textSetFailCount++;
                        if (textSetFailCount > 6) {
                            finishSearch(true);
                            return;
                        }
                    }
                } else if (now - lastSearchClickMs > 900L) {
                    // 검색 버튼이 아직 열리지 않았으면 다시 시도
                    AccessibilityNodeInfo btn = findSearchButton(root);
                    if (btn != null && clickNode(btn)) lastSearchClickMs = now;
                }
            } else { // STEP_RESULT
                AccessibilityNodeInfo edit = findEditText(root);
                if (edit != null) {
                    CharSequence cur = edit.getText();
                    if (cur == null || !cur.toString().contains(targetRoom)) {
                        setText(edit, targetRoom);
                    }
                }
                AccessibilityNodeInfo result = findResultNode(root, targetRoom);
                if (result != null && clickNode(result)) {
                    finishSearch(false);
                    return;
                }
            }
        } catch (Exception ignored) {
        }
        handler.postDelayed(pollTask, POLL_INTERVAL_MS);
    }

    private boolean setText(AccessibilityNodeInfo edit, String text) {
        try {
            edit.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            return edit.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
        } catch (Exception e) {
            return false;
        }
    }

    // ------------------------------------------------------------ 노드 탐색

    private static void collect(AccessibilityNodeInfo node, List<AccessibilityNodeInfo> out, int depth) {
        if (node == null || depth > 60 || out.size() > 2500) return;
        out.add(node);
        int n;
        try {
            n = node.getChildCount();
        } catch (Exception e) {
            return;
        }
        for (int i = 0; i < n; i++) {
            AccessibilityNodeInfo c;
            try {
                c = node.getChild(i);
            } catch (Exception e) {
                continue;
            }
            if (c != null) collect(c, out, depth + 1);
        }
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    private static boolean isEditText(AccessibilityNodeInfo n) {
        if (n == null) return false;
        try {
            String cls = n.getClassName() == null ? "" : n.getClassName().toString();
            if (cls.endsWith("EditText") || cls.toLowerCase(Locale.US).contains("edittext")) return true;
            return n.isEditable();
        } catch (Exception e) {
            return false;
        }
    }

    private static AccessibilityNodeInfo clickableSelfOrAncestor(AccessibilityNodeInfo n) {
        AccessibilityNodeInfo cur = n;
        for (int i = 0; i < 7 && cur != null; i++) {
            try {
                if (cur.isClickable()) return cur;
                cur = cur.getParent();
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    private static boolean clickNode(AccessibilityNodeInfo n) {
        if (n == null) return false;
        AccessibilityNodeInfo c = clickableSelfOrAncestor(n);
        if (c == null) c = n;
        try {
            return c.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean matchesSearchLabel(String s) {
        if (s == null) return false;
        String t = s.trim();
        if (t.isEmpty() || t.length() > 14) return false;
        return t.equals("검색") || t.equals("검색하기") || t.equals("검색 버튼")
                || t.equalsIgnoreCase("search") || t.equalsIgnoreCase("search chats")
                || t.equalsIgnoreCase("search chat");
    }

    private static AccessibilityNodeInfo findSearchButton(AccessibilityNodeInfo root) {
        List<AccessibilityNodeInfo> nodes = new ArrayList<>();
        collect(root, nodes, 0);
        AccessibilityNodeInfo fallback = null;
        for (AccessibilityNodeInfo n : nodes) {
            if (isEditText(n)) continue;
            String cd = str(n.getContentDescription());
            String tx = str(n.getText());
            if (matchesSearchLabel(cd) || matchesSearchLabel(tx)) {
                AccessibilityNodeInfo clickable = clickableSelfOrAncestor(n);
                if (clickable == null) continue;
                if (cd.equals("검색") || tx.equals("검색") || cd.equalsIgnoreCase("search") || tx.equalsIgnoreCase("search")) {
                    return clickable;
                }
                if (fallback == null) fallback = clickable;
            }
        }
        return fallback;
    }

    private static AccessibilityNodeInfo findEditText(AccessibilityNodeInfo root) {
        List<AccessibilityNodeInfo> nodes = new ArrayList<>();
        collect(root, nodes, 0);
        AccessibilityNodeInfo firstVisible = null;
        for (AccessibilityNodeInfo n : nodes) {
            if (!isEditText(n)) continue;
            boolean visible;
            try {
                visible = n.isVisibleToUser();
            } catch (Exception e) {
                visible = false;
            }
            if (visible) return n;
            if (firstVisible == null) firstVisible = n;
        }
        return firstVisible;
    }

    private static AccessibilityNodeInfo findResultNode(AccessibilityNodeInfo root, String room) {
        if (room == null) return null;
        List<AccessibilityNodeInfo> nodes = new ArrayList<>();
        collect(root, nodes, 0);
        AccessibilityNodeInfo exact = null;
        AccessibilityNodeInfo contains = null;
        for (AccessibilityNodeInfo n : nodes) {
            if (isEditText(n)) continue;
            boolean visible;
            try {
                visible = n.isVisibleToUser();
            } catch (Exception e) {
                visible = false;
            }
            if (!visible) continue;
            String tx = str(n.getText());
            if (tx.isEmpty() || tx.length() > 80) continue;
            if (matchesSearchLabel(tx)) continue;
            String vid = n.getViewIdResourceName();
            if (vid != null && vid.toLowerCase(Locale.US).contains("search")) continue;
            AccessibilityNodeInfo clickable = clickableSelfOrAncestor(n);
            if (clickable == null) continue;
            if (tx.equals(room)) {
                if (exact == null) exact = n;
            } else if (tx.startsWith(room) && contains == null) {
                contains = n;
            }
        }
        return exact != null ? exact : contains;
    }
}
