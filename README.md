# 🦖 공룡알 부화장 (Dino Hatchery)

> 알을 두드려 공룡을 부화시키고, 도감을 채우며, 미니게임과 탐험으로 공룡과 친해지는 5~7세 어린이용 Android 수집 게임

광고·결제·로그인·분석 SDK 없이 기기 안에서만 동작하는 게스트 전용 앱이다(v1). 인터넷 권한도 쓰지 않는다.

---

## 1. 주요 기능

하단 탭 5개 **[도감] [미니게임] [부화장] [탐험] [상점]** 으로 구성되며, 앱을 켜면 가운데 **부화장**이 먼저 보인다.

### 🥚 부화장
- 부화대에 올린 알을 손가락으로 두드려 깬다. 필요한 탭 수는 일반 100번, 희귀 500번, 전설 10,000번이다.
- 금이 가는 3단계 연출이 있고, 부화하면 등급별 징글이 나온다.
- 가속 아이템
  - **자동 망치**: 60초 동안 1초에 5번 대신 두드린다.
  - **부화 물약**: 남은 탭을 30%로 줄인다.
  - **부화 망치**: 한 번에 200탭. 공룡 러닝 보상으로만 받는다.
- 자동 망치가 알을 다 깨면 알림을 보낸다(WorkManager).

### 📖 도감
- 트라이아스기·쥐라기·백악기 공룡 **30종**(일반 14 · 희귀 11 · 전설 5). 한국에서 발견된 공룡 2종을 포함한다.
- 시대·먹이·등급 필터, 이름·몸길이·발견 지역·재미있는 이야기, 공룡을 누르면 울음소리가 난다.
- **친밀도(하트 1~5단계)**: 간식을 주면 친해지고, 단계가 오르면 축하 연출이 나온다.
- 공룡마다 미니게임에서 쓰는 **고유 능력**(코인 보너스, 높은 점프 등)이 있다.

### 🎮 미니게임
- **공룡 러닝**: 점프와 슬라이딩으로 운석·나무·익룡을 피하며 코인을 모으는 횡스크롤 러너. 고정 스텝(120Hz) 물리 엔진을 쓴다.
- **운석 부수기**: 제한 시간 안에 운석을 두드려 부순다.
- 함께 뛸 공룡을 고를 수 있고, 공룡 능력이 결과에 반영된다. 최고 기록을 저장한다.

### 🧭 탐험
- 공룡 1~3마리를 화산·고대 숲·해안 절벽으로 보내고, 정해진 시간이 지나면 골드와 알을 받는다.
- 탐험이 끝나면 알림을 보낸다.

### 🛒 상점
- 게임 재화(골드·다이아)로 알 상자, 가속 아이템, 공룡 간식을 산다. **실제 돈은 쓰지 않는다.**

### 📅 매일 할 일
- **오늘의 퀴즈**: 하루 3문제, 정답마다 다이아 2개.
- **일일 미션**: 하루 3개, 미션마다 다이아 3개. 모두 받으면 보너스가 있다.

### 그 밖의 기능
- 글을 못 읽는 아이를 위한 손가락 아이콘 안내(첫 알 두드리기, 러닝의 첫 장애물).
- 배경 음악 4곡과 효과음·징글·공룡 울음소리. 모두 저장소의 Python 도구로 직접 합성했다.
- 설정: BGM·효과음 음량, 진동, 알림, 앱 정보.
- (선택 빌드) Google 로그인과 Firestore 클라우드 저장. v1에서는 꺼져 있다.

---

## 2. 기술 스택

| 영역 | 사용 기술 |
|---|---|
| 언어 | Kotlin 2.4 (AGP 9 내장 Kotlin), Java 17 타깃 |
| UI | Jetpack Compose (Material 3), Navigation Compose, SplashScreen API |
| 아키텍처 | 단일 모듈 · 레이어 분리(`core` / `data` / `domain` / `feature`), MVVM + UseCase |
| 의존성 주입 | Hilt (+ hilt-work) |
| 로컬 저장 | Room (스키마 버전 관리 · 마이그레이션 테스트), DataStore Preferences |
| 백그라운드 | WorkManager (부화·탐험 완료 알림) |
| 비동기 · 직렬화 | Kotlin Coroutines / Flow, kotlinx.serialization (공룡·능력 데이터 JSON) |
| 선택 기능 | Firebase Auth, Cloud Firestore, Credential Manager (Sign in with Google). `cloudSave=true` 일 때만 포함 |
| 테스트 | JUnit 4, kotlinx-coroutines-test, Turbine, Compose UI Test, Espresso, Room Testing |
| 빌드 | Gradle (Kotlin DSL, Version Catalog), KSP, R8 |
| 개발 도구 | Python 3.11+ (numpy, scipy, soundfile, pyloudnorm, Pillow, pytest): 사운드·아이콘 생성 |

- `compileSdk` / `targetSdk` 37, `minSdk` 26 (Android 8.0 이상)

---

## 3. 설치 및 실행 방법

### 준비물
- **Android Studio** (AGP 9.5를 지원하는 최신 버전). 내장 JBR(JDK 17 이상)을 쓴다.
- **Android SDK 37**
- Android 8.0(API 26) 이상의 에뮬레이터나 실제 기기

### 실행
1. 저장소를 클론한다.
   ```bash
   git clone <저장소 주소>
   cd dino-hatchery
   ```
2. Android Studio에서 폴더를 열고 Gradle 동기화가 끝나길 기다린다. `local.properties`(SDK 경로)는 Android Studio가 자동으로 만든다.
3. `app` 실행 구성으로 ▶ Run 하거나, 명령줄에서 설치한다.
   ```bash
   ./gradlew installDebug        # Windows: gradlew.bat installDebug
   ```

### 테스트
```bash
./gradlew testDebugUnitTest              # JVM 단위 테스트
./gradlew connectedDebugAndroidTest      # 기기·에뮬레이터 연결 테스트
```
> ⚠️ 연결 테스트는 기기의 앱 데이터를 지울 수 있다. 실제로 쓰는 기기라면 먼저 백업한다.

### 빌드 옵션

**클라우드 저장 (기본값: 꺼짐)**
`gradle.properties` 의 `dinohatchery.cloudSave=true` 로 바꾸면 Google 로그인과 Firestore 저장이 빌드에 들어간다. Firebase 콘솔에서 받은 `app/google-services.json` 이 필요하다. 자세한 내용은 [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md)를 본다.

**릴리스 빌드**
```bash
./gradlew assembleRelease   # 기기 테스트용 APK
./gradlew bundleRelease     # Play 업로드용 AAB
```
- 서명: `keystore.properties.example` 을 `keystore.properties` 로 복사하고 업로드 키 정보를 채운다. 파일이 없으면 서명하지 않은 빌드가 나온다.
- `bundleRelease` 는 `strings.xml` 의 `app_info_privacy_value` 에 `https://` 개인정보처리방침 주소가 있어야 진행된다.
- 출시 절차는 [`docs/RELEASE_CHECKLIST.md`](docs/RELEASE_CHECKLIST.md)에 정리되어 있다.

### 사운드 · 아이콘 다시 만들기 (선택)
게임 소리(`res/raw/*.ogg`)와 앱 아이콘은 코드로 생성한 결과물이다. 고칠 때는 결과 파일이 아니라 레시피를 고친 뒤 다시 만든다.
- 사운드: [`tools/soundgen/README.md`](tools/soundgen/README.md)
- 아이콘: [`tools/icongen/README.md`](tools/icongen/README.md)

---

## 4. 폴더 구조

```
dino-hatchery/
├── app/
│   ├── schemas/                      # Room DB 스키마 JSON (마이그레이션 검증용)
│   └── src/
│       ├── main/
│       │   ├── assets/               # dinosaurs.json(공룡 30종), abilities.json(능력), voices.json
│       │   ├── res/                  # drawable(도트 그림·아이콘), raw(BGM·효과음 .ogg), values(문자열)
│       │   └── java/com/dinohatchery/
│       │       ├── core/             # 공통 기반
│       │       │   ├── config/       #   GameConfig: 밸런스 수치 모음
│       │       │   ├── designsystem/ #   테마, 공통 컴포넌트, 공룡 도트 스프라이트
│       │       │   ├── notification/ #   부화·탐험 완료 알림 (WorkManager)
│       │       │   ├── sound/        #   BGM·효과음 재생
│       │       │   └── haptic/ time/ random/ coroutine/
│       │       ├── data/             # 데이터 계층
│       │       │   ├── local/        #   Room(db·dao·entity), DataStore, 초기 데이터(seed)
│       │       │   ├── repository/   #   Repository 구현
│       │       │   ├── asset/        #   assets JSON 로더
│       │       │   ├── sync/         #   클라우드 저장용 스냅샷·병합 규칙
│       │       │   └── auth/ remote/ di/
│       │       ├── domain/           # 도메인 계층
│       │       │   ├── model/        #   도메인 모델 (공룡, 알, 보상 등)
│       │       │   ├── usecase/      #   상태를 바꾸는 로직 (부화, 구매, 보상 받기 등)
│       │       │   ├── logic/        #   순수 게임 로직 (runner 물리 엔진, meteor 등)
│       │       │   └── ability/ affection/ mission/ quiz/
│       │       ├── feature/          # 화면 (Screen + ViewModel + UiState)
│       │       │   ├── hatchery/     #   부화장
│       │       │   ├── dex/          #   도감 · 상세 · 보상
│       │       │   ├── minigame/     #   로비, 공룡 러닝(runner), 운석 부수기(meteor), 결과
│       │       │   ├── expedition/   #   탐험
│       │       │   ├── shop/         #   상점
│       │       │   ├── quiz/ mission/ affection/ settings/ profile/ start/ nickname/
│       │       └── navigation/       # DinoApp, NavHost, 하단 탭 정의
│       ├── guest/                    # 게스트 빌드용 빈 구현 (cloudSave=false)
│       ├── cloud/                    # Firebase 로그인·클라우드 저장 구현 (cloudSave=true)
│       ├── debug/  release/          # 빌드 타입별 코드 (디버그 도구 등)
│       ├── test/                     # JVM 단위 테스트
│       └── androidTest/              # 기기 연결 테스트 (Compose UI, Room 마이그레이션)
├── docs/
│   ├── DECISIONS.md                  # 설계 결정 기록 (D-번호)
│   ├── RELEASE_CHECKLIST.md          # Google Play 출시 체크리스트
│   ├── FIREBASE_SETUP.md             # 클라우드 저장 설정 방법
│   ├── ASSETS.md · SOUND_LIST.md     # 그림·소리 목록
│   ├── privacy-policy/               # 개인정보처리방침 초안
│   └── store/                        # 스토어 등록용 이미지
├── design/icon/                      # 앱 아이콘 원본 (32×32 도트 격자 텍스트)
├── tools/
│   ├── soundgen/                     # 효과음·BGM 합성 도구 (Python)
│   └── icongen/                      # 앱 아이콘 생성 도구 (Python)
├── gradle/libs.versions.toml         # 의존성 버전 카탈로그
├── firestore.rules                   # Firestore 보안 규칙 (클라우드 저장용)
├── keystore.properties.example       # 릴리스 서명 설정 예시
└── build.gradle.kts · settings.gradle.kts · gradle.properties
```
