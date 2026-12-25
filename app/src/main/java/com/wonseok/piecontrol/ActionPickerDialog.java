package com.wonseok.piecontrol;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 파이 칸에 넣을 동작을 고르는 다이얼로그.
 * 카테고리: 전체 / 빠른 설정·시스템 / 내비게이션 / 카카오톡 / 웹 링크 / 앱 / 비움
 */
public final class ActionPickerDialog {

    public interface Callback {
        void onPicked(ActionSpec spec);
    }

    private static final String[] CAT_LABELS = {
            "전체", "빠른 설정·시스템", "내비게이션", "카카오톡", "웹 링크", "앱", "비움"
    };
    private static final String[] CAT_KEYS = {
            "all", ActionCatalog.CAT_SYSTEM, ActionCatalog.CAT_NAV,
            ActionCatalog.CAT_KAKAO, ActionCatalog.CAT_WEB, ActionCatalog.CAT_APP, ActionCatalog.CAT_NONE
    };

    private ActionPickerDialog() {
    }

    private static class AppItem {
        String label;
        String pkg;
        Drawable icon;
    }

    private static class Picker {
        final Activity activity;
        final ActionSpec current;
        final Callback callback;
        final AlertDialog dialog;
        final LinearLayout chipRow;
        final EditText search;
        final LinearLayout list;
        final List<AppItem> apps = new ArrayList<>();
        String category = "all";

        Picker(Activity activity, ActionSpec current, Callback callback, AlertDialog dialog,
               LinearLayout chipRow, EditText search, LinearLayout list) {
            this.activity = activity;
            this.current = current;
            this.callback = callback;
            this.dialog = dialog;
            this.chipRow = chipRow;
            this.search = search;
            this.list = list;
        }

        void buildChips() {
            chipRow.removeAllViews();
            for (int i = 0; i < CAT_LABELS.length; i++) {
                final String key = CAT_KEYS[i];
                boolean selected = key.equals(category);
                TextView chip = makeChip(activity, CAT_LABELS[i], selected);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = Ui.dp(activity, 6);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        category = key;
                        search.setText("");
                        search.setVisibility(ActionCatalog.CAT_APP.equals(key) ? View.VISIBLE : View.GONE);
                        buildChips();
                        rebuildList();
                    }
                });
                chipRow.addView(chip, lp);
            }
        }

        void rebuildList() {
            list.removeAllViews();
            if (ActionCatalog.CAT_APP.equals(category)) {
                showApps(search.getText() == null ? "" : search.getText().toString());
                return;
            }
            if ("all".equals(category)) {
                for (String cat : new String[]{ActionCatalog.CAT_SYSTEM, ActionCatalog.CAT_NAV,
                        ActionCatalog.CAT_KAKAO, ActionCatalog.CAT_WEB, ActionCatalog.CAT_NONE}) {
                    addHeader(ActionCatalog.categoryTitle(cat));
                    for (ActionCatalog.Entry e : ActionCatalog.byCategory(cat)) addEntryRow(e);
                }
                return;
            }
            for (ActionCatalog.Entry e : ActionCatalog.byCategory(category)) addEntryRow(e);
        }

        void addHeader(String text) {
            TextView h = new TextView(activity);
            h.setText(text);
            h.setTextSize(11f);
            h.setTextColor(0xFF6B7486);
            h.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(activity, 10);
            lp.bottomMargin = Ui.dp(activity, 2);
            list.addView(h, lp);
        }

        void addEntryRow(final ActionCatalog.Entry e) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(activity, 4), Ui.dp(activity, 9), Ui.dp(activity, 4), Ui.dp(activity, 9));
            applySelectable(row);

            TextView badge = new TextView(activity);
            badge.setText(e.shortLabel == null || e.shortLabel.isEmpty() ? "–" : e.shortLabel);
            badge.setTextSize(10f);
            badge.setGravity(Gravity.CENTER);
            badge.setTextColor(0xFF9CC2FF);
            badge.setBackgroundResource(R.drawable.bg_badge);
            row.addView(badge, new LinearLayout.LayoutParams(Ui.dp(activity, 54), Ui.dp(activity, 34)));

            LinearLayout col = new LinearLayout(activity);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView title = new TextView(activity);
            title.setText(e.label);
            title.setTextColor(0xFFF2F4F8);
            title.setTextSize(14f);
            TextView desc = new TextView(activity);
            desc.setText(e.description);
            desc.setTextColor(0xFF9AA3B5);
            desc.setTextSize(11f);
            col.addView(title);
            col.addView(desc);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            clp.leftMargin = Ui.dp(activity, 12);
            row.addView(col, clp);

            if (current != null && !current.isNone() && e.id.equals(current.id)) {
                TextView mark = new TextView(activity);
                mark.setText("사용 중");
                mark.setTextColor(0xFF37C871);
                mark.setTextSize(11f);
                row.addView(mark);
            }

            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onEntryClicked(e);
                }
            });
            list.addView(row);
        }

        void onEntryClicked(final ActionCatalog.Entry e) {
            if (ActionSpec.NONE.equals(e.id)) {
                callback.onPicked(new ActionSpec());
                dialog.dismiss();
                return;
            }
            if (e.paramType == ActionCatalog.PARAM_ROOM) {
                String initial = (current != null && ActionCatalog.ID_KAKAO_ROOM.equals(current.id)) ? current.param : "";
                showRoomPrompt(activity, initial, new Callback() {
                    @Override
                    public void onPicked(ActionSpec spec) {
                        callback.onPicked(spec);
                        dialog.dismiss();
                    }
                });
                return;
            }
            if (e.paramType == ActionCatalog.PARAM_URL) {
                String iu = "";
                String in = "";
                if (current != null && e.id.equals(current.id)) {
                    iu = current.param;
                    in = current.name;
                }
                showUrlPrompt(activity, e, iu, in, new Callback() {
                    @Override
                    public void onPicked(ActionSpec spec) {
                        callback.onPicked(spec);
                        dialog.dismiss();
                    }
                });
                return;
            }
            callback.onPicked(new ActionSpec(e.id));
            dialog.dismiss();
        }

        void ensureAppsLoaded() {
            if (!apps.isEmpty()) return;
            try {
                PackageManager pm = activity.getPackageManager();
                Intent main = new Intent(Intent.ACTION_MAIN);
                main.addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
                Set<String> seen = new HashSet<>();
                for (ResolveInfo ri : ris) {
                    if (ri == null || ri.activityInfo == null) continue;
                    String pkg = ri.activityInfo.packageName;
                    if (pkg == null || pkg.equals(activity.getPackageName()) || !seen.add(pkg)) continue;
                    AppItem it = new AppItem();
                    it.pkg = pkg;
                    try {
                        CharSequence cs = ri.loadLabel(pm);
                        it.label = cs == null ? pkg : cs.toString();
                    } catch (Exception e) {
                        it.label = pkg;
                    }
                    try {
                        it.icon = ri.loadIcon(pm);
                    } catch (Exception ignored) {
                    }
                    apps.add(it);
                }
                final Collator collator = Collator.getInstance(Locale.KOREAN);
                Collections.sort(apps, new Comparator<AppItem>() {
                    @Override
                    public int compare(AppItem a, AppItem b) {
                        return collator.compare(a.label, b.label);
                    }
                });
            } catch (Exception ignored) {
            }
        }

        void showApps(String query) {
            ensureAppsLoaded();
            String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
            int shown = 0;
            for (final AppItem it : apps) {
                if (!q.isEmpty()
                        && !it.label.toLowerCase(Locale.US).contains(q)
                        && !it.pkg.toLowerCase(Locale.US).contains(q)) {
                    continue;
                }
                shown++;
                LinearLayout row = new LinearLayout(activity);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(activity, 4), Ui.dp(activity, 8), Ui.dp(activity, 4), Ui.dp(activity, 8));
                applySelectable(row);

                ImageView iv = new ImageView(activity);
                if (it.icon != null) iv.setImageDrawable(it.icon);
                row.addView(iv, new LinearLayout.LayoutParams(Ui.dp(activity, 36), Ui.dp(activity, 36)));

                LinearLayout col = new LinearLayout(activity);
                col.setOrientation(LinearLayout.VERTICAL);
                TextView title = new TextView(activity);
                title.setText(it.label);
                title.setTextColor(0xFFF2F4F8);
                title.setTextSize(14f);
                TextView desc = new TextView(activity);
                desc.setText(it.pkg);
                desc.setTextColor(0xFF9AA3B5);
                desc.setTextSize(10f);
                col.addView(title);
                col.addView(desc);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                clp.leftMargin = Ui.dp(activity, 12);
                row.addView(col, clp);

                row.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        callback.onPicked(new ActionSpec(ActionCatalog.ID_APP, it.pkg, it.label));
                        dialog.dismiss();
                    }
                });
                list.addView(row);
            }
            if (shown == 0) {
                TextView empty = new TextView(activity);
                empty.setText(apps.isEmpty() ? "실행할 수 있는 앱을 찾지 못했어요" : "검색 결과가 없어요");
                empty.setTextColor(0xFF9AA3B5);
                empty.setTextSize(13f);
                empty.setPadding(Ui.dp(activity, 4), Ui.dp(activity, 16), Ui.dp(activity, 4), Ui.dp(activity, 16));
                list.addView(empty);
            }
        }
    }

    // ------------------------------------------------------------ public API

    public static void show(Activity activity, String title, ActionSpec current, Callback cb) {
        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(activity, 18);
        root.setPadding(pad, Ui.dp(activity, 10), pad, 0);

        HorizontalScrollView hs = new HorizontalScrollView(activity);
        hs.setHorizontalScrollBarEnabled(false);
        final LinearLayout chipRow = new LinearLayout(activity);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        hs.addView(chipRow);
        root.addView(hs, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        final EditText search = new EditText(activity);
        search.setHint("앱 이름 검색");
        search.setSingleLine(true);
        search.setTextColor(0xFFF2F4F8);
        search.setHintTextColor(0xFF6B7486);
        search.setTextSize(13f);
        search.setBackgroundResource(R.drawable.bg_input);
        search.setPadding(Ui.dp(activity, 12), 0, Ui.dp(activity, 12), 0);
        search.setVisibility(View.GONE);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(activity, 42));
        slp.topMargin = Ui.dp(activity, 10);
        root.addView(search, slp);

        ScrollView scroll = new ScrollView(activity);
        final LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        int listHeight = Math.min(Ui.dp(activity, 360),
                Math.round(activity.getResources().getDisplayMetrics().heightPixels * 0.48f));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, listHeight);
        llp.topMargin = Ui.dp(activity, 8);
        root.addView(scroll, llp);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(root)
                .setNegativeButton("취소", null)
                .create();

        final Picker picker = new Picker(activity, current, cb, dialog, chipRow, search, list);
        dialog.show();
        picker.buildChips();
        picker.rebuildList();

        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                if (ActionCatalog.CAT_APP.equals(picker.category)) picker.rebuildList();
            }
        });
    }

    // ------------------------------------------------------------ prompts

    private static void showUrlPrompt(final Activity a, final ActionCatalog.Entry e,
                                      String initialUrl, String initialName, final Callback cb) {
        boolean kakao = ActionCatalog.ID_KAKAO_URL.equals(e.id);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(a, 20);
        box.setPadding(pad, Ui.dp(a, 8), pad, 0);

        box.addView(label(a, feedLabel(e)));
        EditText url = input(a, kakao ? "https://open.kakao.com/o/…" : "https://example.com", initialUrl);
        box.addView(url);
        TextView sp = new TextView(a);
        sp.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 10)));
        box.addView(sp);

        box.addView(label(a, "표시 이름 (파이 칸에 보여요 · 선택)"));
        EditText name = input(a, kakao ? "예: 동호회 오픈채팅" : "예: 네이버", initialName);
        box.addView(name);

        final AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(e.label)
                .setView(box)
                .setPositiveButton("확인", null)
                .setNegativeButton("취소", null)
                .create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String u = url.getText().toString().trim();
                if (u.isEmpty()) {
                    Ui.toast(a, "주소를 입력해 주세요");
                    return;
                }
                if (!u.contains("://")) u = "https://" + u;
                String scheme = Uri.parse(u).getScheme();
                scheme = scheme == null ? "" : scheme.toLowerCase(Locale.US);
                boolean ok = kakao
                        ? (scheme.equals("http") || scheme.equals("https") || scheme.equals("kakaoopen"))
                        : (scheme.equals("http") || scheme.equals("https"));
                if (!ok) {
                    Ui.toast(a, kakao ? "http / https / kakaoopen 주소만 넣을 수 있어요" : "http / https 주소만 넣을 수 있어요");
                    return;
                }
                cb.onPicked(new ActionSpec(e.id, u, name.getText().toString().trim()));
                d.dismiss();
            }
        });
    }

    private static String feedLabel(ActionCatalog.Entry e) {
        return ActionCatalog.ID_KAKAO_URL.equals(e.id) ? "오픈채팅 · 채널 주소" : "웹 주소 (URL)";
    }

    private static void showRoomPrompt(final Activity a, String initial, final Callback cb) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(a, 20);
        box.setPadding(pad, Ui.dp(a, 8), pad, 0);

        box.addView(label(a, "카카오톡 채팅방 이름 (정확히)"));
        final EditText room = input(a, "예: 우리 가족방", initial);
        box.addView(room);

        List<PieConfig.KakaoRoom> rooms = new ArrayList<>(ConfigStore.load(a).kakaoRooms);
        if (!rooms.isEmpty()) {
            TextView sub = label(a, "최근 알림에서 고르기");
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(a, 14);
            box.addView(sub, slp);

            LinearLayout chipWrap = new LinearLayout(a);
            chipWrap.setOrientation(LinearLayout.VERTICAL);
            int max = Math.min(6, rooms.size());
            for (int i = 0; i < max; i++) {
                final String nm = rooms.get(i).name;
                TextView chip = makeChip(a, nm, false);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Ui.dp(a, 6);
                chip.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        room.setText(nm);
                        room.setSelection(room.getText().length());
                    }
                });
                chipWrap.addView(chip, lp);
            }
            box.addView(chipWrap);
        }

        final AlertDialog d = new AlertDialog.Builder(a)
                .setTitle("카카오톡 채팅방")
                .setView(box)
                .setPositiveButton("확인", null)
                .setNegativeButton("취소", null)
                .create();
        d.show();
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String n = room.getText().toString().trim();
                if (n.isEmpty()) {
                    Ui.toast(a, "카카오톡 채팅방 이름을 입력해 주세요");
                    return;
                }
                cb.onPicked(new ActionSpec(ActionCatalog.ID_KAKAO_ROOM, n, n));
                d.dismiss();
            }
        });
    }

    // ------------------------------------------------------------ small view helpers

    private static TextView label(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(0xFF9AA3B5);
        tv.setTextSize(11f);
        tv.setPadding(0, Ui.dp(ctx, 6), 0, Ui.dp(ctx, 4));
        return tv;
    }

    private static EditText input(Context ctx, String hint, String initial) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setSingleLine(true);
        et.setText(initial == null ? "" : initial);
        et.setTextColor(0xFFF2F4F8);
        et.setHintTextColor(0xFF6B7486);
        et.setTextSize(13f);
        et.setBackgroundResource(R.drawable.bg_input);
        et.setPadding(Ui.dp(ctx, 12), 0, Ui.dp(ctx, 12), 0);
        et.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 44)));
        return et;
    }

    private static TextView makeChip(Context ctx, String text, boolean selected) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTextColor(selected ? 0xFFF2F4F8 : 0xFF9AA3B5);
        tv.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(Ui.dp(ctx, 16));
        g.setColor(selected ? 0x333D8BFD : 0xFF232836);
        tv.setBackground(g);
        tv.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 7), Ui.dp(ctx, 12), Ui.dp(ctx, 7));
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    private static void applySelectable(View v) {
        TypedValue tv = new TypedValue();
        if (v.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)
                && tv.resourceId != 0) {
            v.setBackgroundResource(tv.resourceId);
        }
    }
}
