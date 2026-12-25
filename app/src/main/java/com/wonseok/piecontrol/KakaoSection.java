package com.wonseok.piecontrol;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 카카오톡 & 백업 탭 */
public class KakaoSection {

    private final MainActivity host;
    private final RadioGroup radio;
    private final LinearLayout roomList;
    private final TextView roomsEmpty;
    private final TextView backupStatus;
    private final EditText editUrl;
    private final EditText editUrlName;
    private boolean updating = false;

    public KakaoSection(MainActivity host, View root) {
        this.host = host;
        radio = root.findViewById(R.id.radio_kakao);
        roomList = root.findViewById(R.id.kakao_room_list);
        roomsEmpty = root.findViewById(R.id.text_kakao_rooms_empty);
        backupStatus = root.findViewById(R.id.backup_status);
        editUrl = root.findViewById(R.id.edit_kakao_url);
        editUrlName = root.findViewById(R.id.edit_kakao_url_name);

        radio.setOnCheckedChangeListener((group, checkedId) -> {
            if (updating) return;
            int mode;
            if (checkedId == R.id.rb_kakao_notify) mode = PieConfig.KAKAO_NOTIFY_ONLY;
            else if (checkedId == R.id.rb_kakao_access) mode = PieConfig.KAKAO_ACCESS_ONLY;
            else mode = PieConfig.KAKAO_AUTO;
            PieConfig cfg = ConfigStore.load(host);
            cfg.kakaoMode = mode;
            ConfigStore.save(host, cfg);
            Ui.toast(host, "카카오톡 방식: " + PieConfig.kakaoModeLabel(mode));
        });

        root.findViewById(R.id.btn_kakao_refresh).setOnClickListener(v -> {
            refresh();
            Ui.toast(host, "최근 카카오톡 방 목록을 새로 읽었어요");
        });

        root.findViewById(R.id.btn_kakao_url_test).setOnClickListener(v -> {
            String url = editUrl.getText().toString().trim();
            if (url.isEmpty()) {
                Ui.toast(host, "오픈채팅·채널 주소를 먼저 입력해 주세요");
                return;
            }
            KakaoLauncher.openUrl(host, url);
        });
        root.findViewById(R.id.btn_kakao_url_assign).setOnClickListener(v -> {
            String url = editUrl.getText().toString().trim();
            if (url.isEmpty()) {
                Ui.toast(host, "오픈채팅·채널 주소를 먼저 입력해 주세요");
                return;
            }
            if (!url.contains("://")) url = "https://" + url;
            String name = editUrlName.getText().toString().trim();
            chooseSlot(new ActionSpec(ActionCatalog.ID_KAKAO_URL, url, name));
        });

        root.findViewById(R.id.btn_export).setOnClickListener(v -> host.launchCreateDoc("pie-control-backup.json"));
        root.findViewById(R.id.btn_import).setOnClickListener(v -> host.launchOpenDoc());
        root.findViewById(R.id.btn_copy_json).setOnClickListener(v -> copyJson());
        root.findViewById(R.id.btn_paste_json).setOnClickListener(v -> showPasteDialog());
        root.findViewById(R.id.btn_reset).setOnClickListener(v -> confirmReset());
    }

    // ------------------------------------------------------------ 카카오톡 방 목록

    public void refresh() {
        PieConfig cfg = ConfigStore.load(host);
        updating = true;
        int id;
        if (cfg.kakaoMode == PieConfig.KAKAO_NOTIFY_ONLY) id = R.id.rb_kakao_notify;
        else if (cfg.kakaoMode == PieConfig.KAKAO_ACCESS_ONLY) id = R.id.rb_kakao_access;
        else id = R.id.rb_kakao_auto;
        if (radio.getCheckedRadioButtonId() != id) radio.check(id);
        updating = false;
        rebuildRooms(cfg);
    }

    private void rebuildRooms(PieConfig cfg) {
        roomList.removeAllViews();
        roomsEmpty.setVisibility(cfg.kakaoRooms.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inflater = LayoutInflater.from(host);
        SimpleDateFormat fmt = new SimpleDateFormat("M/d HH:mm", Locale.KOREA);
        for (int i = 0; i < cfg.kakaoRooms.size(); i++) {
            final PieConfig.KakaoRoom r = cfg.kakaoRooms.get(i);
            View row = inflater.inflate(R.layout.item_room, roomList, false);
            TextView name = row.findViewById(R.id.room_name);
            TextView time = row.findViewById(R.id.room_time);
            name.setText(r.name);
            String when = r.lastSeen > 0 ? fmt.format(new Date(r.lastSeen)) : "";
            boolean live = KakaoRoomStore.getLive(r.name) != null;
            time.setText(when + (live ? " · 알림 기록으로 바로 열기 가능" : " · 알림 오면 바로 열기 가능"));
            row.findViewById(R.id.room_open).setOnClickListener(v ->
                    ActionExecutor.execute(host, new ActionSpec(ActionCatalog.ID_KAKAO_ROOM, r.name, r.name)));
            row.findViewById(R.id.room_assign).setOnClickListener(v ->
                    chooseSlot(new ActionSpec(ActionCatalog.ID_KAKAO_ROOM, r.name, r.name)));
            roomList.addView(row);
        }
    }

    private void chooseSlot(final ActionSpec spec) {
        final PieConfig cfg = ConfigStore.load(host);
        final List<int[]> targets = new ArrayList<>();
        final List<String> labels = new ArrayList<>();
        for (int r = 0; r < PieConfig.RING_COUNT; r++) {
            PieConfig.Ring ring = cfg.rings[r];
            if (!ring.enabled) continue;
            for (int s = 0; s < ring.slotCount; s++) {
                targets.add(new int[]{r, s});
                labels.add((r + 1) + "단 " + (s + 1) + "번 · 지금: " + ring.slots[s].tap.displayName(host));
            }
        }
        if (targets.isEmpty()) {
            Ui.toast(host, "사용 중인 파이 단계가 없어요. 파이 메뉴 탭에서 단계를 켜 주세요");
            return;
        }
        new AlertDialog.Builder(host)
                .setTitle(spec.displayName(host) + " — 어느 칸에 넣을까요?")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    int[] t = targets.get(which);
                    PieConfig c = ConfigStore.load(host);
                    c.rings[t[0]].slots[t[1]].tap = spec.copy();
                    ConfigStore.save(host, c);
                    host.onConfigChanged();
                    Ui.toast(host, (t[0] + 1) + "단 " + (t[1] + 1) + "번 칸의 탭 동작으로 넣었어요");
                })
                .setNegativeButton("취소", null)
                .show();
    }

    // ------------------------------------------------------------ 백업 / 복원

    private void setStatus(String text) {
        backupStatus.setText(text);
        backupStatus.setTextColor(0xFFB8C0D0);
    }

    public void onExportUri(Uri uri) {
        if (uri == null) return;
        try (OutputStream os = host.getContentResolver().openOutputStream(uri, "wt")) {
            if (os == null) throw new IOException("출력 스트림을 열 수 없어요");
            os.write(BackupManager.exportJson(host).getBytes(StandardCharsets.UTF_8));
            os.flush();
            String name = uri.getLastPathSegment();
            setStatus("저장 완료 — " + (name == null ? "백업 파일" : name) + " ("
                    + new SimpleDateFormat("M/d HH:mm", Locale.KOREA).format(new Date()) + ")");
            Ui.toast(host, "설정을 파일로 저장했어요");
        } catch (Exception e) {
            setStatus("저장 실패: " + e.getMessage());
            Ui.toast(host, "파일로 저장하지 못했어요");
        }
    }

    public void onImportUri(Uri uri) {
        if (uri == null) return;
        try (InputStream is = host.getContentResolver().openInputStream(uri)) {
            if (is == null) throw new IOException("파일을 열 수 없어요");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            int total = 0;
            while ((n = is.read(buf)) > 0) {
                total += n;
                if (total > 2 * 1024 * 1024) throw new IOException("파일이 너무 커요 (2MB 이하만 가능)");
                bos.write(buf, 0, n);
            }
            doImport(new String(bos.toByteArray(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            setStatus("불러오기 실패: " + e.getMessage());
            Ui.toast(host, "파일을 읽지 못했어요");
        }
    }

    private void doImport(String text) {
        try {
            BackupManager.ImportResult r = BackupManager.importJson(host, text);
            setStatus(r.summary());
            host.onConfigChanged();
            refresh();
            Ui.toast(host, "설정을 복원했어요");
        } catch (IllegalArgumentException e) {
            setStatus("불러오기 실패: " + e.getMessage());
            Ui.toast(host, e.getMessage());
        } catch (Exception e) {
            setStatus("불러오기 실패: " + e.getMessage());
            Ui.toast(host, "백업을 불러오지 못했어요");
        }
    }

    private void copyJson() {
        try {
            ClipboardManager cm = (ClipboardManager) host.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null) return;
            String json = BackupManager.exportJson(host);
            cm.setPrimaryClip(ClipData.newPlainText("pie-control-backup.json", json));
            setStatus("백업 JSON을 클립보드에 복사했어요 (" + json.length() + "글자)");
            Ui.toast(host, "백업 JSON을 복사했어요");
        } catch (Exception e) {
            setStatus("복사 실패: " + e.getMessage());
        }
    }

    private void showPasteDialog() {
        String clip = "";
        try {
            ClipboardManager cm = (ClipboardManager) host.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.getPrimaryClip() != null && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(host);
                if (cs != null) clip = cs.toString();
            }
        } catch (Exception ignored) {
        }

        LinearLayout wrap = new LinearLayout(host);
        wrap.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(host, 18);
        wrap.setPadding(pad, Ui.dp(host, 8), pad, 0);

        final EditText et = new EditText(host);
        et.setHint("{\"schemaVersion\":1,\"app\":\"pie-control-android\", …}");
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        et.setTypeface(android.graphics.Typeface.MONOSPACE);
        et.setTextSize(11f);
        et.setTextColor(0xFFF2F4F8);
        et.setHintTextColor(0xFF6B7486);
        et.setBackgroundResource(R.drawable.bg_input);
        et.setPadding(Ui.dp(host, 10), Ui.dp(host, 10), Ui.dp(host, 10), Ui.dp(host, 10));
        et.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        et.setText(clip);
        if (clip.length() > 0) et.setSelection(0);

        ScrollView sc = new ScrollView(host);
        sc.addView(et);
        int h = Math.min(Ui.dp(host, 320), Math.round(host.getResources().getDisplayMetrics().heightPixels * 0.42f));
        wrap.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h));

        final AlertDialog d = new AlertDialog.Builder(host)
                .setTitle("백업 JSON 붙여넣기")
                .setView(wrap)
                .setPositiveButton("불러오기", null)
                .setNegativeButton("취소", null)
                .create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = et.getText().toString();
            if (text.trim().isEmpty()) {
                Ui.toast(host, "JSON 내용을 붙여넣어 주세요");
                return;
            }
            d.dismiss();
            doImport(text);
        });
    }

    private void confirmReset() {
        new AlertDialog.Builder(host)
                .setTitle("기본값으로 초기화")
                .setMessage("모든 슬롯 · 디자인 · 트리거 · 카카오톡 방 목록이 처음 기본값으로 돌아가요.\n저장해 둔 백업 파일은 그대로 남아요. 계속할까요?")
                .setPositiveButton("초기화", (dialog, which) -> {
                    ConfigStore.resetToDefaults(host);
                    host.onConfigChanged();
                    refresh();
                    setStatus("기본값으로 초기화했어요");
                    Ui.toast(host, "기본값으로 초기화했어요");
                })
                .setNegativeButton("취소", null)
                .show();
    }
}
