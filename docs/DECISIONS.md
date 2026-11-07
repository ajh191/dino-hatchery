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
| D-012 | 데이터 | ~~Room 구현 전까지 재화바는 `InMemoryWalletRepository` 로 연결한다.~~ → 2단계에서 `RoomWalletRepository` 로 교체하고 임시 구현은 삭제했다. | `data/repository`, `data/di` |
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

## 2단계 — 데이터 계층 (2026-11-08)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-023 | 공룡 데이터 | 크기는 `lengthM`(대표값·하한) + `lengthMaxM`(범위 상한, 선택) + `lengthAtLeast`("이상" 여부)로 나눠 "약 5~10m", "약 20m 이상"을 표현한다. | `DinosaurSpecies.kt` |
| D-024 | 공룡 데이터 | "초식(추정)", "육식(주로 물고기)"의 괄호 안 설명은 `dietNote` 에 두고, 필터·컬렉션 판정은 `diet` 만 쓴다. | `DinosaurSpecies.kt`, `dinosaurs.json` |
| D-025 | 공룡 데이터 | 도메인 모델이 Android 를 모르게 `imageRes`/`soundRes` 는 리소스 id 가 아니라 이름(`dino_{id}`, `roar_{id}`)으로 들고, UI 계층에서 리소스로 바꾼다. 파서가 이름 규칙을 검사한다. | `DinosaurCatalogParser.kt` |
| D-026 | 공룡 데이터 | json 은 모르는 키를 무시한다(50종 확장 때 필드를 추가해도 구버전이 안 깨짐). 형식이 틀리면 `DinosaurCatalogException` 으로 바로 실패시킨다(앱 내장 파일이라 개발 중에 드러나야 함). | `DinosaurCatalogParser.kt` |
| D-027 | 공룡 데이터 | 카탈로그는 처음 조회할 때 한 번 읽어 메모리에 캐시한다. 바뀌지 않는 데이터라 Flow 대신 suspend 조회. | `AssetDinosaurCatalogRepository.kt` |
| D-028 | DB | 부화대에 올린 알도 `egg` 테이블에 남기고 `incubator.eggId` 로 가리킨다(색 변형 보존). 인벤토리 = 전체 알 − 부화대 알. 부화가 끝나면 알 행을 지운다. 외래 키는 두지 않고 UseCase 트랜잭션으로 정합성을 지킨다. | `EggEntity.kt`, `EggDao.kt` |
| D-029 | DB | enum 은 Room 기본 변환(이름 TEXT)으로 저장한다 → 저장된 enum 상수 이름은 바꾸지 않는다. `List<String>` 은 JSON 배열 문자열로 저장한다. | `Converters.kt` |
| D-030 | DB | 재화 차감·아이템 사용·보상 수령·광고 횟수는 "조건부 UPDATE 한 문장"으로 처리하고 바뀐 행 수로 성공 여부를 판단한다 → 음수·중복 수령이 구조적으로 불가능. | `dao/*` |
| D-031 | DB | minSdk 26 의 SQLite 는 UPSERT 문법이 없어 "INSERT OR IGNORE(0) → 상대값 UPDATE" 를 `@Transaction` 으로 묶는다. | `ItemInventoryDao`, `AdWatchDao`, `MiniGameRecordDao`, `CollectionRewardDao` |
| D-032 | DB | 여러 Repository 에 걸친 원자적 작업은 `TransactionRunner`(Room `withTransaction`)로 묶는다. UseCase 가 Room 을 직접 알지 않게 인터페이스로 둔다. | `TransactionRunner.kt`, `RoomTransactionRunner.kt` |
| D-033 | DB | `fallbackToDestructiveMigration` 은 쓰지 않는다(아이 진행 데이터 보호). 스키마 변경 시 version 올리고 Migration 작성. | `DinoDatabase.kt` |
| D-034 | DB | 행이 없으면 기본값으로 본다: 컬렉션 보상 = 미수령, 광고 = 0회, 미니게임 최고 기록 = 0. 지난 날짜 광고 기록은 오늘 기록을 올릴 때 지운다. | `dao/*`, `Room*Repository` |
| D-035 | 시드 | "시드 완료" 표시는 같은 DB 의 지갑 행 존재 여부로 판단한다. DataStore 플래그는 DB 와 함께 커밋되지 않아 중간 종료·백업 복원 시 중복/누락 위험이 있어 쓰지 않는다. | `RoomInitialSeedStore.kt` |
| D-036 | 시드 | 확인(isSeeded)과 쓰기를 한 트랜잭션 + 시더 Mutex 안에서 한다. 중간에 실패하면 롤백되고 다음 실행에서 다시 시도한다. 시드 실패로 앱을 죽이지 않고 로그만 남긴다. | `InitialDataSeeder.kt`, `DinoHatcheryApp.kt` |
| D-037 | 시드 | 시드는 `Application.onCreate` 에서 앱 스코프로 비동기 실행한다. 지갑·부화대 Flow 는 행이 생길 때까지 아무것도 내보내지 않으므로(filterNotNull) 화면은 시드 커밋 순간 자동으로 채워진다. | `DinoHatcheryApp.kt`, `RoomWalletRepository.kt` |
| D-038 | 시드 | 시작 알의 `colorVariant` 는 0(기본 무늬)으로 고정한다(시드 결과가 항상 같음). 아이템 행은 모든 종류를 0 이상으로 미리 만든다. | `GameConfig.NewUser`, `NewUserSeed.kt` |
| D-039 | 설정 | 설정 파일을 읽다 IOException 이 나면 앱을 멈추지 않고 기본값으로 동작한다. 음량은 0.0~1.0 으로 잘라서 저장한다. | `SettingsDataStore.kt` |
| D-040 | 백업 | Auto Backup 은 Room DB(`dino_hatchery.db` + wal/shm)와 설정 파일(`datastore/settings.preferences_pb`)만 포함한다. 복원되면 지갑 행이 있으므로 시드가 다시 돌지 않는다. | `res/xml/backup_rules.xml`, `data_extraction_rules.xml` |
| D-041 | 이미지 | 공룡 placeholder 는 공룡별 단색 둥근 사각형 + 흰색 영문 이니셜이다. VectorDrawable 은 글자를 못 그려서 이니셜을 선(stroke) 경로로 그렸다. 같은 이니셜(A·C·D·K·P·S·T·G)은 배경색으로 구분한다. | `res/drawable/dino_*.xml` |
| D-042 | 테스트 | JVM 단위 테스트는 Robolectric 없이 돌린다: 시드 "1회 보장" 논리는 롤백을 흉내 내는 가짜 DB 로 검증하고, 실제 Room 동작(재실행 시 중복 없음)은 `androidTest/RoomInitialSeedTest` 에서 검증한다. | `test/…/InitialDataSeederTest.kt`, `androidTest/…/RoomInitialSeedTest.kt` |
| D-043 | 패키지 | 코루틴 디스패처/앱 스코프 주입용 `core/coroutine`, 초기 데이터 시드용 `data/local/seed` 패키지를 추가했다. | `core/coroutine`, `data/local/seed` |
