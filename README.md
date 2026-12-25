# 🥧 파이 컨트롤 (광고 없음 · Android)

2014년 클래식 **Pie Control Pro**의 감성을 최신 안드로이드(Android 14~16, `compileSdk 35` / `targetSdk 35` / `minSdk 26`)에 맞춰
처음부터 새로 만든 광고 없는 한국어 파이 컨트롤 앱입니다. (원본 앱의 코드·이미지·브랜드는 일절 사용하지 않았습니다.)

패키지: `com.wonseok.piecontrol`

## 버전 기록
- **v1.1.0** (versionCode 2): 파이 칸 아이콘 표시(기본 아이콘만) · HSV 색상 휠 색상 선택기 · 시간·배터리 표시 위치 설정
- v1.0.0 (versionCode 1): 최초 공개

## APK 다운로드
이 저장소의 **Releases → `latest`** 또는 **Actions → Build Android APK → `PieControlCustom-apk`**에서
`PieControlCustom.apk`를 받아 안드로이드 폰에서 설치하면 됩니다.

## 주요 기능

### 1. 클래식 엣지 파이 컨트롤
- **왼쪽 · 오른쪽 · 아래쪽 엣지** 손잡이 (각각 켜기/끄기, 두께 · 길이 · 중앙 기준 위치 · 손잡이 투명도 조절)
- 최대 **3겹 동심원 파이 메뉴** (단계별 사용 여부, 칸 수 1~8개, 칸별 **탭 동작** + **롱프레스(오래 머물기) 동작**)
- 엣지에서 안쪽으로 밀어 열기 → 칸으로 이동 → 손 떼면 실행 / 중앙으로 되돌리거나 바깥으로 벗어나면 취소
- **중앙 시계 · 날짜 · 배터리 아크** 표시 (켜기/끄기) → v1.1.0부터 **표시 위치 선택** (파이 중앙 / 왼쪽·위쪽·오른쪽 상단 / 왼쪽·아래쪽·오른쪽 하단 / 숨김)
- v1.1.0: **파이 칸 아이콘 표시** — 전체 내장 동작(빠른 설정·설정 화면·내비게이션·카카오톡·웹·앱)에 벡터 아이콘, 기본값은 “아이콘만” (디자인 탭에서 “아이콘 + 글자” / “글자만” 선택 가능)
- v1.1.0: **색상 선택기 강화** — HSV 색상 휠 드래그 + 밝기/투명도 슬라이더 + HEX 코드(#RRGGBB·#AARRGGBB) 양방향 입력 + 변경 전/후 미리보기
- 진동 피드백 (켜기/끄기, 길이, 세기), 롱프레스 유지 시간 조절
- 파이 반지름, 글자 크기, 불투명도, 강조/기본/테두리/글자 색상 (HSV 색상 휠 + HEX 입력)
- 포그라운드 서비스(`foregroundServiceType="specialUse"`), 상태 알림에서 **일시정지/다시 시작** + 설정 바로가기
- 재부팅 후 자동 시작 (`BootReceiver`, 서비스가 켜져 있을 때)

### 2. 빠른 설정 · 시스템 토글 (파이 칸에 자유 배치)
- **직접 토글**: 손전등, 자동 회전, 소리 모드(벨소리/진동/무음/순환), 방해 금지, 화면 밝기(30→60→100%), 미디어 볼륨 창, 알림창 내리기, 빠른 설정 열기
- **최신 안드로이드 패널**: 인터넷(Wi-Fi·데이터) 패널, Wi-Fi 패널, 볼륨 패널, NFC 패널
- **설정 화면 바로가기**: Wi-Fi, 블루투스, 모바일 데이터, 비행기 모드, 핫스팟, 위치, 화면·다크 모드, 소리, 배터리 세이버, 앱, 알림, 날짜·시간, 접근성, 개발자 옵션, 시스템 설정
- **내비게이션(접근성)**: 뒤로, 홈, 최근 앱, 화면 잠금(Android 9+), 전원 메뉴, 분할 화면(Android 12+), 스크린샷(Android 14+)
- **기타**: 설치된 앱 실행(검색 가능한 앱 목록), 웹 링크 열기, 카카오톡 열기

### 3. 카카오톡 특정 채팅방 바로가기 — 세 가지 방식을 설정에서 골라 사용
- **A. 오픈채팅 · 채널 URL**: `open.kakao.com/...`, `pf.kakao.com/...`, `kakaoopen://...` → 카카오톡으로 열고, 안 되면 브라우저로 대체
- **B. 알림 기록**: `KakaoNotificationListenerService`가 카카오톡 알림에서 **방 이름**과 바로 열기 정보(`PendingIntent`)만 기억
  → 파이 칸을 누르면 최근 알림의 그 방으로 바로 이동 (메시지 내용은 저장하지 않음 · 방 이름 목록만 저장)
- **C. 접근성 자동 검색**: 저장해 둔 방 이름으로 카카오톡을 열고 검색 버튼 → 검색어 입력 → 결과 클릭까지 **최대 5초 동안만** 수행하는
  짧은 상태 머신 (`PieAccessibilityService`). 사용자가 파이의 카카오톡 칸을 직접 눌렀을 때만 실행되고, 성공·실패·화면 이탈 시 즉시 정리됩니다.
- 설정에서 기본 방식 선택: `알림 기록 우선 (실패 시 자동 검색)` / `알림 기록만 사용` / `접근성 자동 검색만 사용`

### 4. 설정 백업 & 복원
- 버전이 붙은 JSON 형식 (`schemaVersion: 1`, `app: "pie-control-android"`, `exportedAt`, `settings`, `triggers`, `appearance`, `kakao`, `slots[]`)
- **JSON 파일로 저장 / 파일에서 불러오기** — 안드로이드 Storage Access Framework(`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT`) 사용 → 저장소 권한 불필요
- **JSON 복사 / JSON 붙여넣기** 대체 방법, **기본값으로 초기화**
- 불러오기 시 형식 검증 + 복원 요약(슬롯 동작 수 · 엣지 트리거 수 · 카톡방 수) 표시, 실행 중인 서비스에 즉시 반영

## 권한 안내 (모두 사용자가 직접 허용)
| 권한 | 용도 |
|---|---|
| 화면 위에 표시 (`SYSTEM_ALERT_WINDOW`) | 엣지 손잡이·파이 메뉴 오버레이 (필수) |
| 접근성 서비스 | 뒤로/홈/최근 앱/알림창/스크린샷 등의 전역 동작, 카카오톡 방 자동 검색 |
| 알림 접근 | 카카오톡 알림의 방 이름 기록 |
| 시스템 설정 변경 (`WRITE_SETTINGS`) | 자동 회전, 화면 밝기 |
| 방해 금지 접근 | 무음 모드, 방해 금지 토글 |
| 알림 표시 (`POST_NOTIFICATIONS`, Android 13+) | 실행 중 상태 알림 |

> **참고**: Android 10+ 제스처 내비게이션에서는 화면 왼쪽/오른쪽 가장자리 스와이프가 '뒤로 가기'로 쓰입니다.
> 이 앱은 손잡이 영역을 제스처 제외 영역으로 등록해 두지만, 기기에 따라 가장자리 제스처에 가려질 수 있어요.
> 그럴 때는 손잡이 위치(중앙 기준 위치)를 옮기거나, 3버튼 내비게이션 / 아래쪽 엣지 손잡이를 사용해 보세요.

## 빌드
- Java (순수 Java, Kotlin 플러그인 없음) · AndroidX AppCompat 1.7.0 · Core 1.13.1
- Gradle 8.9 · Android Gradle Plugin 8.7.3 · JDK 17 · `compileSdk 35` · `targetSdk 35` · `minSdk 26`
- GitHub Actions: `.github/workflows/build-apk.yml` (JDK 17 temurin + Gradle 8.9 → `gradle assembleDebug --no-daemon`
  → `dist/PieControlCustom.apk` → 아티팩트 `PieControlCustom-apk` + Release `latest`)

```bash
gradle assembleDebug
```

## 프로젝트 구조 (주요 클래스)
| 파일 | 역할 |
|---|---|
| `MainActivity` | 4개 탭: 홈·권한 / 파이 메뉴 / 디자인 / 카카오·백업 |
| `PieOverlayService` | 엣지 손잡이 + 파이 오버레이 포그라운드 서비스, 제스처·롱프레스·진동 |
| `PieMenuView` | 3겹 파이 메뉴 Canvas 렌더링 + 포커스 계산 |
| `PieGeometry` | 파이 각도·밴드·슬롯 계산 |
| `EdgeHandleView` | 엣지 손잡이 뷰 (제스처 제외 영역 등록) |
| `PieAccessibilityService` | 전역 동작 + 카카오톡 자동 검색 (최대 5초) |
| `KakaoNotificationListenerService` | 카카오톡 알림에서 방 이름·PendingIntent 기록 |
| `KakaoLauncher` / `KakaoRoomStore` | 오픈채팅 URL / 알림 기록 / 자동 검색 선택 실행, 실시간 PendingIntent 캐시 |
| `ActionCatalog` / `ActionSpec` / `ActionExecutor` | 동작 전체 목록과 실행 |
| `PieConfig` / `ConfigStore` / `BackupManager` | 설정 모델, 저장, JSON 백업/복원 (schemaVersion 1) |
| `HomeSection` / `PieSection` / `DesignSection` / `KakaoSection` | 탭별 UI 로직 |
| `ActionPickerDialog` / `ColorPickerDialog` | 동작 선택(카테고리·앱 검색) / 색상 선택(HSV 휠 + 밝기·투명도 슬라이더 + HEX + 프리셋) |
| `PieIconRenderer` / `PieContentRenderer` | 내장 동작 벡터 아이콘(24×24) / 칸 내용(아이콘·글자) 공용 렌더러 |
| `PieStatusPill` | 시간·날짜·배터리 알약 표시 (가장자리 위치 공용 렌더러) |
| `ColorWheelView` / `GradientSliderView` | HSV 색상 휠 뷰 / 그라디언트 슬라이더 뷰 |
| `ActionIconView` | 동작 선택 목록의 작은 아이콘 뷰 |
| `BootReceiver` | 재부팅·업데이트 후 자동 시작 |
