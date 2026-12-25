package com.wonseok.piecontrol;

import android.Manifest;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_POST_NOTIFICATIONS = 501;

    private View[] tabViews;
    private View[] tabButtons;
    private int currentTab = 0;

    private HomeSection home;
    private PieSection pie;
    private DesignSection design;
    private KakaoSection kakao;

    private ActivityResultLauncher<String> createDocLauncher;
    private ActivityResultLauncher<String[]> openDocLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tabViews = new View[]{
                findViewById(R.id.tab_home),
                findViewById(R.id.tab_pie),
                findViewById(R.id.tab_design),
                findViewById(R.id.tab_kakao)
        };
        tabButtons = new View[]{
                findViewById(R.id.tab_btn_0),
                findViewById(R.id.tab_btn_1),
                findViewById(R.id.tab_btn_2),
                findViewById(R.id.tab_btn_3)
        };
        for (int i = 0; i < tabButtons.length; i++) {
            final int idx = i;
            tabButtons[i].setOnClickListener(v -> selectTab(idx));
        }

        createDocLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"),
                uri -> {
                    if (kakao != null) kakao.onExportUri(uri);
                });
        openDocLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (kakao != null) kakao.onImportUri(uri);
                });

        home = new HomeSection(this, tabViews[0]);
        pie = new PieSection(this, tabViews[1]);
        design = new DesignSection(this, tabViews[2]);
        kakao = new KakaoSection(this, tabViews[3]);

        selectTab(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        maybeAutoStart();
        refreshAll();
    }

    /** 설정상 서비스가 켜져 있는데(권한을 허용하고 돌아온 경우 등) 아직 안 돌고 있으면 시작 */
    private void maybeAutoStart() {
        PieConfig cfg = ConfigStore.load(this);
        if (cfg.serviceEnabled && !PieOverlayService.isRunning() && Settings.canDrawOverlays(this) && cfg.hasAnyTrigger()) {
            PieOverlayService.start(this);
        }
    }

    public void refreshAll() {
        if (home != null) home.refresh();
        if (pie != null) pie.refresh();
        if (design != null) design.refresh();
        if (kakao != null) kakao.refresh();
    }

    /** 설정이 바뀌었을 때: 화면 갱신 + 실행 중인 서비스에 즉시 반영 */
    public void onConfigChanged() {
        PieOverlayService.reloadIfRunning(this);
        if (pie != null) pie.refresh();
        if (design != null) design.refresh();
        if (home != null) home.refresh();
    }

    private void selectTab(int index) {
        currentTab = index;
        for (int i = 0; i < tabViews.length; i++) {
            tabViews[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
            tabButtons[i].setSelected(i == index);
        }
    }

    public void launchCreateDoc(String suggestedName) {
        try {
            createDocLauncher.launch(suggestedName);
        } catch (Exception e) {
            Ui.toast(this, "저장 창을 열지 못했어요");
        }
    }

    public void launchOpenDoc() {
        try {
            openDocLauncher.launch(new String[]{"application/json", "text/plain", "*/*"});
        } catch (Exception e) {
            Ui.toast(this, "파일 선택 창을 열지 못했어요");
        }
    }

    public void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIFICATIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_POST_NOTIFICATIONS && home != null) home.refresh();
    }
}
