# 설계 결정 기록 (DECISIONS)

명세에 없어서 직접 정한 내용을 한 줄씩 기록한다. 코드에는 `결정:` 주석으로 같은 내용이 남아 있다.

## 1단계 — 프로젝트 뼈대 (2026-11-07)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-001 | 빌드 | AGP 9 내장 Kotlin(built-in Kotlin)을 써서 `kotlin-android` 플러그인은 app 에 적용하지 않고, 루트에서 KGP 2.4.21 버전 고정용으로만 선언한다. | `build.gradle.kts` |
| D-002 | 빌드 | compileSdk/targetSdk 37, minSdk 26, Java 17 타깃. | `app/build.gradle.kts` |
| D-003 | 빌드 | Room 스키마는 `app/schemas` 에 내보낸다(마이그레이션 검증용). | `app/build.gradle.kts` |
| D-004 | 패키지 | applicationId/namespace 를 명세 3절의 `com.dinohatchery` 로 바꾸고 템플릿의 XML 레이아웃·AppCompat·Material Components 의존성은 지웠다. | — |
| D-005 | 테마 | 다크모드 미지원: `values-night` 를 지우고, 기기가 다크모드여도 시스템 바 아이콘을 어둡게 둔다. | `MainActivity.kt`, `Theme.kt` |
| D-006 | 서체 | 폰트 파일이 아직 없어 시스템 기본 서체를 Bold/ExtraBold 로 쓴다. 둥근 서체를 추가하면 `DinoFontFamily` 하나만 바꾸면 된다. | `Type.kt` |
| D-007 | 아이콘 | material-icons 라이브러리 대신 직접 만든 벡터 드로어블(`ic_tab_*`, `ic_settings`, `ic_gold`, `ic_diamond`)을 쓴다. 나중에 디자이너 에셋으로 교체하기 쉽다. | `res/drawable` |
| D-008 | 내비게이션 | 상단 재화바와 하단 탭은 하단 탭 화면에서만 보이고, 설정처럼 탭 밖 화면은 자체 상단 바(뒤로 가기)를 가진다. | `DinoApp.kt` |
| D-009 | 내비게이션 | 라우트는 각 feature 패키지에 두고(`HatcheryRoute` 등), `NavGraphBuilder.xxxScreen()` 확장으로 그래프에 등록한다. | `feature/*`, `DinoNavHost.kt` |
| D-010 | 내비게이션 | 설정 뒤로 가기는 `navigateUp()`(시작 화면에서 더 빠지지 않음), 설정 진입은 `launchSingleTop`(연타 방지). | `DinoNavHost.kt`, `SettingsScreen.kt` |
| D-011 | 상점 | [상점][탐험] 세그먼트는 상점 탭 안의 화면 상태로 전환한다(별도 탭/라우트 아님). | `ShopScreen.kt` |
| D-012 | 데이터 | Room 구현 전까지 재화바는 `InMemoryWalletRepository`(신규 유저 1,000골드/50다이아)로 연결한다. Room 구현이 생기면 `DataModule` 바인딩만 바꾼다. | `data/repository`, `data/di` |
| D-013 | 아키텍처 | 상태를 바꾸지 않는 단순 조회는 ViewModel 이 Repository 를 직접 구독하고, 상태를 바꾸는 로직은 UseCase 로 분리한다. | `DinoAppViewModel.kt` |
| D-014 | 재화바 | 재화를 불러오기 전(`wallet == null`)에는 재화바를 비워 둔다. 0 → 1,000 카운트업이 시작할 때마다 보이는 것을 막는다. | `DinoTopBar.kt` |
| D-015 | 시간 | `Clock` 은 `nowMillis()` 와 `zoneId()` 를 제공한다. `zoneId` 는 광고 횟수 자정 초기화(기기 로컬 시간)용이다. | `core/time/Clock.kt` |
| D-016 | 보상 모델 | 모든 보상을 `sealed interface Reward`(Gold/Diamond/Egg/Item)로 통일하고, 확률은 정수 퍼센트(`ChanceReward.chancePercent`)로 표현한다. | `domain/model/Reward.kt` |
| D-017 | 공룡 id | 공룡 id 는 영문 이름 소문자(`velociraptor`)로 하고, 리소스 이름 `dino_{id}` 와 맞춘다. | `GameConfig.Character` |
| D-018 | 밸런스 | 가속 아이템 가격(명세에 없음): 자동 망치 800골드, 부화 물약 1,200골드. 부화 망치는 판매하지 않는다(보상 전용). | `GameConfig.ItemPrice` |
| D-019 | 밸런스 | 탐험 공룡 추가 보너스(+20%/마리)는 골드에만 적용하고, 알 확률·개수는 그대로 둔다. | `GameConfig.Expedition` |
| D-020 | 밸런스 | 운석 균열 이미지는 알과 같은 3단계로 한다. | `GameConfig.Meteor` |
| D-021 | 밸런스 | BGM·효과음 기본 음량은 0.7(70%)이다. | `GameConfig.SettingsDefault` |
| D-022 | 밸런스 | 러너의 물리 수치(중력·점프력·속도 증가율)는 러너 엔진을 만들 때 플레이 테스트로 정해 `GameConfig.Runner` 에 추가한다. | `GameConfig.Runner` |
