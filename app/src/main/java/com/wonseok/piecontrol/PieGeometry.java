package com.wonseok.piecontrol;

/** 파이 메뉴 기하 계산 (각도: 0° = 오른쪽, 90° = 아래쪽) */
public final class PieGeometry {

    public static final int EDGE_LEFT = 0;
    public static final int EDGE_RIGHT = 1;
    public static final int EDGE_BOTTOM = 2;

    public static final float SPAN_DEG = 160f;

    private static final float[][] FRACTIONS_1 = {{0.42f, 1.0f}};
    private static final float[][] FRACTIONS_2 = {{0.40f, 0.68f}, {0.72f, 1.0f}};
    private static final float[][] FRACTIONS_3 = {{0.36f, 0.56f}, {0.60f, 0.78f}, {0.82f, 1.0f}};

    public static final class Band {
        public final float inner;
        public final float outer;

        public Band(float inner, float outer) {
            this.inner = inner;
            this.outer = outer;
        }
    }

    private PieGeometry() {
    }

    /** 각 엣지에서 파이가 뻗는 시작 각도 */
    public static float startDeg(int edge) {
        switch (edge) {
            case EDGE_RIGHT:
                return 100f;   // 100° ~ 260° (왼쪽으로)
            case EDGE_BOTTOM:
                return 190f;   // 190° ~ 350° (위쪽)
            default:
                return -80f;   // -80° ~ 80° (오른쪽으로)
        }
    }

    public static float spanDeg(int edge) {
        return SPAN_DEG;
    }

    /** 보이는 링 개수(1~3)에 맞춰 반지름 비율로 밴드를 만든다. */
    public static Band[] computeBands(float radiusPx, int visibleCount) {
        float[][] f;
        if (visibleCount <= 1) f = FRACTIONS_1;
        else if (visibleCount == 2) f = FRACTIONS_2;
        else f = FRACTIONS_3;
        Band[] out = new Band[f.length];
        for (int i = 0; i < f.length; i++) {
            out[i] = new Band(radiusPx * f[i][0], radiusPx * f[i][1]);
        }
        return out;
    }

    /** 중앙 시계/배터리 영역의 반지름 */
    public static float holeRadius(Band[] bands, float radiusPx) {
        if (bands == null || bands.length == 0) return radiusPx * 0.30f;
        return bands[0].inner;
    }

    /** 손가락 거리 → 밴드(보이는 링 순서) 인덱스. 중앙 취소 영역/바깥이면 -1 */
    public static int bandIndexAt(float dist, Band[] bands, float radiusPx) {
        if (bands == null || bands.length == 0) return -1;
        if (dist < bands[0].inner * 0.88f) return -1;
        for (int i = 0; i < bands.length - 1; i++) {
            float boundary = (bands[i].outer + bands[i + 1].inner) * 0.5f;
            if (dist <= boundary) return i;
        }
        float outerLimit = bands[bands.length - 1].outer + radiusPx * 0.10f;
        if (dist > outerLimit) return -1;
        return bands.length - 1;
    }

    /** 각도 → 슬롯 인덱스. 팬 바깥 각도면 -1 */
    public static int slotIndexAt(float angleDeg, float startDeg, float spanDeg, int slotCount) {
        if (slotCount <= 0) return -1;
        float a = angleDeg;
        while (a < startDeg) a += 360f;
        while (a >= startDeg + 360f) a -= 360f;
        if (a < startDeg || a > startDeg + spanDeg) return -1;
        float f = (a - startDeg) / spanDeg * slotCount;
        int idx = (int) Math.floor(f);
        if (idx < 0) idx = 0;
        if (idx >= slotCount) idx = slotCount - 1;
        return idx;
    }

    public static float angleDeg(float dx, float dy) {
        return (float) Math.toDegrees(Math.atan2(dy, dx));
    }
}
