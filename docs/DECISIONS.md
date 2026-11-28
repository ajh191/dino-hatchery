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
| D-015 | 시간 | `Clock` 은 `nowMillis()` 와 `zoneId()` 를 제공한다. ~~`zoneId` 는 광고 횟수 자정 초기화(기기 로컬 시간)용이다.~~ → 광고 코드는 지웠고(D-182) `zoneId` 는 날짜·시각 표시(D-176)에 쓴다. | `core/time/Clock.kt` |
| D-016 | 보상 모델 | 모든 보상을 `sealed interface Reward`(Gold/Diamond/Egg/Item)로 통일하고, 확률은 정수 퍼센트(`ChanceReward.chancePercent`)로 표현한다. | `domain/model/Reward.kt` |
| D-017 | 공룡 id | 공룡 id 는 영문 이름 소문자(`velociraptor`)로 하고, 리소스 이름 `dino_{id}` 와 맞춘다. | `GameConfig.Character` |
| D-018 | 밸런스 | 가속 아이템 가격(명세에 없음): 자동 망치 800골드, 부화 물약 1,200골드. 부화 망치는 판매하지 않는다(보상 전용). | `GameConfig.ItemPrice` |
| D-019 | 밸런스 | 탐험 공룡 추가 보너스(+20%/마리)는 골드에만 적용하고, 알 확률·개수는 그대로 둔다. | `GameConfig.Expedition` |
| D-020 | 밸런스 | 운석 균열 이미지는 알과 같은 3단계로 한다. → 8단계에서 부순 양 33%·66%(40·80번째 탭)로 만들었다(D-136). | `GameConfig.Meteor` |
| D-021 | 밸런스 | BGM·효과음 기본 음량은 0.7(70%)이다. | `GameConfig.SettingsDefault` |
| D-022 | 밸런스 | ~~러너의 물리 수치(중력·점프력·속도 증가율)는 러너 엔진을 만들 때 플레이 테스트로 정해 `GameConfig.Runner` 에 추가한다.~~ → 5단계에서 `GameConfig.Runner.Physics·Speed·Spawn·Size` 로 정했다(D-080). | `GameConfig.Runner` |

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
| D-031 | DB | minSdk 26 의 SQLite 는 UPSERT 문법이 없어 "INSERT OR IGNORE(0) → 상대값 UPDATE" 를 `@Transaction` 으로 묶는다. | `ItemInventoryDao`, `MiniGameRecordDao`, `CollectionRewardDao` (`AdWatchDao` 는 D-182 에서 지움) |
| D-032 | DB | 여러 Repository 에 걸친 원자적 작업은 `TransactionRunner`(Room `withTransaction`)로 묶는다. UseCase 가 Room 을 직접 알지 않게 인터페이스로 둔다. | `TransactionRunner.kt`, `RoomTransactionRunner.kt` |
| D-033 | DB | `fallbackToDestructiveMigration` 은 쓰지 않는다(아이 진행 데이터 보호). 스키마 변경 시 version 올리고 Migration 작성. | `DinoDatabase.kt` |
| D-034 | DB | 행이 없으면 기본값으로 본다: 컬렉션 보상 = 미수령, ~~광고 = 0회~~, 미니게임 최고 기록 = 0. ~~지난 날짜 광고 기록은 오늘 기록을 올릴 때 지운다.~~ (광고 부분은 D-182 에서 지움) | `dao/*`, `Room*Repository` |
| D-035 | 시드 | "시드 완료" 표시는 같은 DB 의 지갑 행 존재 여부로 판단한다. DataStore 플래그는 DB 와 함께 커밋되지 않아 중간 종료·백업 복원 시 중복/누락 위험이 있어 쓰지 않는다. | `RoomInitialSeedStore.kt` |
| D-036 | 시드 | 확인(isSeeded)과 쓰기를 한 트랜잭션 + 시더 Mutex 안에서 한다. 중간에 실패하면 롤백되고 다음 실행에서 다시 시도한다. 시드 실패로 앱을 죽이지 않고 로그만 남긴다. | `InitialDataSeeder.kt`, `DinoHatcheryApp.kt` |
| D-037 | 시드 | 시드는 `Application.onCreate` 에서 앱 스코프로 비동기 실행한다. 지갑·부화대 Flow 는 행이 생길 때까지 아무것도 내보내지 않으므로(filterNotNull) 화면은 시드 커밋 순간 자동으로 채워진다. | `DinoHatcheryApp.kt`, `RoomWalletRepository.kt` |
| D-038 | 시드 | 시작 알의 `colorVariant` 는 0(기본 무늬)으로 고정한다(시드 결과가 항상 같음). 아이템 행은 모든 종류를 0 이상으로 미리 만든다. | `GameConfig.NewUser`, `NewUserSeed.kt` |
| D-039 | 설정 | 설정 파일을 읽다 IOException 이 나면 앱을 멈추지 않고 기본값으로 동작한다. 음량은 0.0~1.0 으로 잘라서 저장한다. | `SettingsDataStore.kt` |
| D-040 | 백업 | Auto Backup 은 Room DB(`dino_hatchery.db` + wal/shm)와 설정 파일(`datastore/settings.preferences_pb`)만 포함한다. 복원되면 지갑 행이 있으므로 시드가 다시 돌지 않는다. | `res/xml/backup_rules.xml`, `data_extraction_rules.xml` |
| D-041 | 이미지 | 공룡 placeholder 는 공룡별 단색 둥근 사각형 + 흰색 영문 이니셜이다. VectorDrawable 은 글자를 못 그려서 이니셜을 선(stroke) 경로로 그렸다. 같은 이니셜(A·C·D·K·P·S·T·G)은 배경색으로 구분한다. | `res/drawable/dino_*.xml` |
| D-042 | 테스트 | JVM 단위 테스트는 Robolectric 없이 돌린다: 시드 "1회 보장" 논리는 롤백을 흉내 내는 가짜 DB 로 검증하고, 실제 Room 동작(재실행 시 중복 없음)은 `androidTest/RoomInitialSeedTest` 에서 검증한다. | `test/…/InitialDataSeederTest.kt`, `androidTest/…/RoomInitialSeedTest.kt` |
| D-043 | 패키지 | 코루틴 디스패처/앱 스코프 주입용 `core/coroutine`, 초기 데이터 시드용 `data/local/seed` 패키지를 추가했다. | `core/coroutine`, `data/local/seed` |

## 3단계 — 알 부화 (FN-MAIN-001·002·003) (2026-11-08)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-044 | 시간 | 탭 속도 제한은 벽시계가 아닌 단조 증가 시계(`Clock.elapsedRealtimeMillis`)로 잰다. 사용자가 기기 시계를 바꿔도 흔들리지 않는다. 이 값은 저장하지 않는다. | `core/time/Clock.kt` |
| D-045 | 탭 제한 | 슬라이딩 윈도우에는 받아들인 탭만 넣는다. 무시한 탭까지 넣으면 계속 연타하는 아이가 영영 반응을 못 받기 때문. | `TapRateLimiter.kt` |
| D-046 | 탭 입력 | 손가락이 닿는 순간(down)을 1탭으로 센다. 멀티터치는 새로 닿은 손가락마다 1탭이고, 같은 제한을 받는다. TalkBack 은 접근성 클릭으로 1탭. | `TappableEgg.kt` |
| D-047 | 패키지 | 유스케이스가 아닌 순수 규칙 계산(`TapRateLimiter`, `HatchingEngine`)은 `domain/logic` 에 둔다. | `domain/logic` |
| D-048 | 균열 | 균열 경계는 "완료 탭 × 100 ≥ 기준% × 전체 탭" 정수 비교로 판정한다(일반 33·66탭, 희귀 165·330탭, 전설 3,300·6,600탭). 부화한 탭에서는 균열 연출 대신 부화 연출만 한다. | `HatchingEngine.kt`, `HatchProgress.kt` |
| D-049 | 탭 처리 | `TapEggUseCase` 는 속도 제한 창을 가진 상태 있는 UseCase 라 싱글턴이 아니다(ViewModel 마다 하나). 다 깬 알을 두드린 것은 제한 횟수를 쓰지 않는다. | `TapEggUseCase.kt` |
| D-050 | 저장 | 탭 진행 저장은 "남은 탭이 줄어들 때만" 쓴다. 늦게 도착한 오래된 저장이나 다른 알에 대한 저장은 무시한다. 같은 이유로 DB 값이 흘러와도 메모리가 더 많이 깼으면 메모리를 따른다. | `SaveHatchProgressUseCase.kt`, `HatcheryViewModel.kt` |
| D-051 | 저장 | 디바운스(300ms) 대기는 viewModelScope, 실제 DB 쓰기는 앱 스코프에서 한다. 화면을 떠나거나 ViewModel 이 정리돼도 쓰기가 취소되지 않는다. ON_STOP 과 onCleared 에서 즉시 저장한다. | `HatcheryViewModel.kt` |
| D-052 | 부화 | 100% 가 되면 진행(0)을 먼저 저장하고, `HatchEggUseCase` 는 DB 의 남은 탭이 0 일 때만 부화시킨다. 그 사이에 앱이 꺼졌다면 다시 열 때 0 인 알을 보고 이어서 부화한다. 같은 알이 두 번 부화하지 않도록 eggId 로 확인한다. | `HatchEggUseCase.kt`, `HatcheryViewModel.kt` |
| D-053 | 부화 | 에셋 IO 가 DB 트랜잭션을 붙잡지 않도록 공룡 카탈로그는 트랜잭션 밖에서 먼저 읽는다(캐시됨). | `HatchEggUseCase.kt` |
| D-054 | 무작위 | 공룡 결정·알 색 변형은 주입받은 `kotlin.random.Random` 을 쓴다(테스트에서 고정). | `core/random/RandomModule.kt` |
| D-055 | 보상 | 모든 보상은 `GrantRewardUseCase` 한 곳에서 지급한다(골드·다이아·아이템·알). 보상 알의 색 변형은 균등 랜덤. 호출하는 쪽 트랜잭션 안에서 부른다. | `GrantRewardUseCase.kt` |
| D-056 | 알 그림 | 등급마다 색 조합 3개(`GameConfig.Egg.COLOR_VARIANT_COUNT`), 무늬는 일반 = 점, 희귀 = 지그재그 띠, 전설 = 별 + 반짝임. 균열 1단계는 꼭대기 금 하나, 2단계는 금이 길어지고 가지·양옆 금이 생긴다. | `core/designsystem/component/EggImage.kt` |
| D-057 | 연출 | 탭 연출(눌림·흔들림·파티클)은 ViewModel 이 받아들인 탭에만 일회성 이펙트로 보낸다. 화면이 멈춰 있을 때 생긴 이펙트는 버린다(돌아왔을 때 몰아서 재생되지 않음). | `HatcheryViewModel.kt`, `TappableEgg.kt` |
| D-058 | 사운드 | 효과음은 res/raw 에서 이름으로 찾고, 파일이 없으면 조용히 무시한다. 자주 쓰는 효과음은 미리 읽고, 울음소리는 처음 재생할 때 읽은 뒤 재생한다. | `core/sound/SoundManager.kt` |
| D-059 | 진동 | Compose HapticFeedback 은 기기 "터치 진동" 설정에 묶여 있어서 Vibrator 를 쓴다(일반 권한 VIBRATE). Android 10+ 는 기본 진동 효과(TICK/HEAVY_CLICK/DOUBLE_CLICK), 그 아래는 짧은 단발 진동. | `core/haptic/HapticManager.kt` |
| D-060 | 리소스 | 이름으로 찾는 리소스(`dino_*`, 효과음)는 `res/raw/keep.xml` 로 릴리스 축소에서 보존한다. | `res/raw/keep.xml` |
| D-061 | 화면 | [다음 알 올리기] 는 바로 올리지 않고 보유 알 목록을 열어 아이가 고르게 한다. 알이 없으면 [상점에 가기]. | `EmptyIncubator.kt` |
| D-062 | 화면 | 부화 결과 팝업은 알 깨짐 연출 동안 바깥 터치·뒤로 가기로 닫히지 않는다. ~~도감 상세 화면이 생기기 전까지 [도감에서 보기] 는 도감 탭으로 이동한다.~~ → 4단계에서 해당 공룡 상세로 바로 가게 바꿨다(D-071). | `HatchResultDialog.kt`, `DinoNavHost.kt` |
| D-063 | 범위 | ~~가속 도구 슬롯(1.1.3, FN-MAIN-004)은 다음 단계에서 만든다.~~ → 7단계에서 만들었다(D-113~D-133). | — |

## 4단계 — 공룡 도감 (FN-DOCK-001·002) (2026-11-09)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-064 | 도감 | 도감 번호는 `dinosaurs.json` 순서대로 1번부터 매긴다(명세 7절 표 번호와 같다). | `Dex.kt` |
| D-065 | 도감 | 수집률 퍼센트는 버림한다(29/30 = 96%) → 100% 는 전부 모았을 때만 보인다. 전체가 0종이면 0%. | `Dex.kt` |
| D-066 | 도감 | 카탈로그에 없는 보유 기록(나중에 빠진 종)과 보유 수 0 이하 기록은 도감·수집률에 넣지 않는다. | `Dex.kt` |
| D-067 | 도감 | 미획득 공룡의 UI 상태(`DexCardUi.Locked`, `DexDetailUiState.Locked`)는 이름·등급 등을 아예 들고 있지 않는다 → 화면에 새어 나갈 수 없다. 미획득 카드는 등급 색도 숨기고 무채색으로 그린다. | `DexUiState.kt`, `DexCard.kt` |
| D-068 | 도감 | 미획득 상세의 시대 힌트는 `periodDetail`("후기 백악기")로 보여 준다. 미획득 공룡은 울음소리도 비밀이라 그림을 누를 수 없다. | `DexDetailViewModel.kt`, `DexDetailScreen.kt` |
| D-069 | 도감 | 불러오기 전에는 수집 현황을 비워 둔다("0 / 0마리" 깜빡임 방지, D-014 와 같은 이유). 수집 현황은 그리드 위에 고정돼 스크롤해도 보인다. | `DexScreen.kt` |
| D-070 | 내비게이션 | 상세는 탭 밖 전체 화면(하단 탭 없음, 뒤로 가기 상단 바)이다. 도감 목록 위에는 상세를 하나만 둔다(`popUpTo<DexRoute>`) → 카드를 두 번 눌러도 뒤로 가기 한 번이면 목록이다. 다른 공룡을 열 때 이전 ViewModel 이 재사용되지 않도록 `launchSingleTop` 은 쓰지 않는다. | `DexScreen.kt` |
| D-071 | 내비게이션 | 부화 결과의 [도감에서 보기] 는 도감 탭으로 옮긴 뒤 그 위에 상세를 연다 → 상세에서 뒤로 가면 방금 컬러로 바뀐 도감 목록과 늘어난 수집률이 보인다. | `DinoNavHost.kt`, `HatcheryScreen.kt` |
| D-072 | 아키텍처 | 상세 ViewModel 은 공룡 id 를 Hilt assisted injection 으로 받는다. `SavedStateHandle.toRoute` 는 Bundle 이 필요해 JVM 단위 테스트를 못 하기 때문. | `DexDetailViewModel.kt`, `DexScreen.kt` |
| D-073 | 연출 | 바운스: 색 바탕(무대)은 가만히 있고 공룡만 무대 위 빈자리에서 0.9초 동안 점점 낮게 세 번 튀며 착지할 때 살짝 찌그러진다(스크롤 화면 맨 위에서도 잘리지 않음). 튀는 동안 다시 누르면 무시한다 → 연타해도 울음소리가 겹치지 않는다. | `DinosaurStage.kt` |
| D-074 | 카드 | 3열 카드의 이름 칸은 두 줄 높이로 고정하고(카드 높이 통일), 긴 이름은 두 줄로 고르게 나눈다(Balanced). 그래도 넘치면 12sp 까지 줄인다. 360dp 폭에서 "아르카이옵테릭스(시조새)" 까지 잘리지 않음을 확인했다. | `DexCard.kt` |
| D-075 | 문구 | 상세 항목 이름은 쉬운 말로 쓴다: 시대 / 먹이 / 몸길이 / 발견된 곳. 식성 값은 배울 용어(초식·육식·잡식)에 쉬운 설명("풀과 나뭇잎을 먹어요")을 붙이고, `dietNote` 는 "육식 (주로 물고기)" 처럼 괄호로 단다. | `strings.xml`, `DinosaurLabels.kt` |
| D-076 | 아이콘 | 식성 픽토그램(초식 = 잎, 육식 = 닭다리, 잡식 = 잎 + 닭다리)과 정보 아이콘(모래시계·자·지도 핀·전구·스피커)은 직접 그린 벡터로, 색이 들어 있어 tint 없이 쓴다(D-007 과 같은 이유). | `res/drawable/ic_diet_*`, `ic_info_*`, `ic_sound` |
| D-077 | 접근성 | 카드·수집 현황은 TalkBack 이 한 문장으로 읽게 합친다("14번 벨로키랍토르. 일반 등급", "3번 공룡. 아직 만나지 못했어요"). "???" 는 "물음표…" 로 읽히지 않게 숨긴다. | `DexCard.kt`, `CollectionProgressHeader.kt`, `DexDetailScreen.kt` |
| D-078 | 숫자 | 몸길이는 소수 한 자리까지 쓰고 0 이면 뺀다(8.0 → "8", 반올림 HALF_UP). "약 ~m", "~ 이상" 같은 글자는 strings.xml 에 둔다. | `AmountFormat.kt`, `DinosaurLabels.kt` |
| D-079 | 리소스 | 맨 앞이 `?` 인 문자열은 테마 속성 참조로 읽히므로 `\?\?\?` 로 쓴다. | `strings.xml` |

## 5단계 — 미니게임 로비·공룡 러닝·결과 (FN-GAME-001, 3.1, 3.4) (2026-11-09)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-080 | 러너 | 월드 단위는 미터·초, 땅 = 0, 위쪽 +. 화면 가로에는 항상 땅 10m 가 보인다(기기 크기와 상관없이 앞을 볼 수 있는 거리가 같다). 물리·속도·배치·크기 수치는 `GameConfig.Runner.Physics·Speed·Spawn·Size` 에 둔다(점프 최고 약 1.6m, 체공 약 0.7초, 속도 6 → 12m/s, 1초마다 +0.08). | `GameConfig.kt` |
| D-081 | 게임 루프 | 물리는 1/120초 고정 타임스텝으로 돌리고, 그릴 때는 직전·현재 스텝 사이를 보간한다 → 60·90·120Hz 화면에서 결과가 같고 움직임이 끊기지 않는다. 한 프레임 간격은 0.1초까지만 계산한다(멈췄다 돌아와도 순간이동 없음). | `FixedTimestep.kt` |
| D-082 | 게임 루프 | `withFrameNanos` 루프는 달리는 동안에만 돈다. 프레임 시각을 그리기 단계에서만 읽어서 프레임마다 화면 구성(recomposition)을 하지 않고 그리기만 다시 한다. HUD 숫자(거리·코인)는 바뀔 때만 StateFlow 로 내보낸다. | `RunnerScreen.kt`, `RunnerGameCanvas.kt`, `RunnerViewModel.kt` |
| D-083 | 아키텍처 | 러너 엔진은 순수 Kotlin(`domain/logic/runner`)이고 ViewModel 이 들고 있다(글자 크기 변경 등 구성 변경에도 판이 이어짐). 그리기는 엔진을 복사하지 않고 직접 읽는다(물리·그리기 모두 메인 스레드). 진행 중인 판은 저장하지 않는다. | `RunnerEngine.kt`, `RunnerViewModel.kt` |
| D-084 | 장애물 배치 | 간격은 거리 대신 "공룡에 닿는 시각" 의 차이로 정한다. 운석(+1.5m/s)·익룡(+1m/s)은 땅보다 빨리 다가와서 거리로 정하면 준비 시간이 줄기 때문. 첫 장애물 3초, 초반 20초 간격 2.4~3.4초, 그 뒤 1.3~2.2초. 종류 비중 운석 35·나무 35·익룡 30. | `RunnerSpawner.kt`, `RunnerEngine.kt` |
| D-085 | 코인 | 장애물 뒤 땅 위 코인 줄(50%, 3~5개)과 나무 위 점프 아치(60%, 3개). 코인 줄은 다음 장애물 2m 앞에서 끝나도록 개수를 줄인다(코인을 먹으려다 부딪히지 않게). | `RunnerEngine.kt` |
| D-086 | 충돌 | 히트박스는 그림보다 사방 15% 작게, 코인은 반대로 그림 둘레 0.15m 더 넓게 먹는다(아동 배려). | `GameConfig.Runner`, `RunnerEngine.kt` |
| D-087 | 입력 | ~~톡(점프)은 손을 뗄 때, 아래로 쓸기(슬라이딩)는 24dp 를 넘는 순간 처리한다. 위로 쓸기도 점프. 0.2초 누르고 있으면 점프하고 그대로 아래로 쓸면 이어서 슬라이딩.~~ → 조작을 버튼으로 바꿨다(D-097). 엔진 규칙은 그대로: 착지 0.12초 전에 누른 점프는 착지하자마자 뛰고, 공중에서 슬라이딩을 누르면 빠르게 내려와 착지하자마자 슬라이딩, 슬라이딩 중 점프 = 슬라이딩을 멈추고 점프. | `RunnerEngine.kt` |
| D-088 | 일시정지 | 일시정지 버튼·앱 백그라운드(ON_PAUSE)·뒤로 가기로 멈춘다. [계속하기] 후 3, 2, 1(0.6초씩) 뒤 이어 달리고, 쉬는 시간은 계산하지 않는다. 일시정지 중 뒤로 가기 = 계속하기, 시작 전·결과 팝업에서 뒤로 가기 = 로비. | `RunnerViewModel.kt`, `RunnerScreen.kt` |
| D-089 | 게임 끝 | 부딪히면 0.8초 동안 멈춘 화면(흔들림 + "쿵" 별)을 보여 준 뒤 결과 팝업. 일시정지의 [그만하기] 도 여기까지 달린 만큼 정산한다(아이가 손해 보지 않게). | `RunnerViewModel.kt`, `RunnerDrawing.kt` |
| D-090 | 정산 | 점수 = 달린 거리(m, 버림), 최고 기록도 거리로 저장. 골드·부화 망치·최고 기록을 한 트랜잭션으로 저장하고, 한 판에 한 번만 정산한다(ViewModel 단계 확인). 정산은 앱 스코프에서 해서 화면을 떠나도 취소되지 않는다. 저장에 실패하면 보상 없이 점수와 "다시 해 볼까요?" 를 보여 준다. 최고 기록은 트랜잭션 안에서 Flow 대신 한 번 읽기(`getBestScore`)로 읽는다. | `SettleRunnerGameUseCase.kt`, `MiniGameRecordDao.kt` |
| D-091 | 결과 팝업 | 바깥을 눌러도 닫히지 않는다. 합계 골드는 0 부터 카운트업, 500m 를 못 넘었으면 "500m 까지 달리면 부화 망치를 받아요!" 로 다음 목표를 알려 준다. 처음 기록이나 기록 경신이면 제목이 "최고 기록이에요!" + NEW!. | `RunnerResultDialog.kt`, `CountUpText.kt` |
| D-092 | 로비 | 플레이 캐릭터는 `ObservePlayCharacterUseCase`(~~지금은 벨로키랍토르 고정~~ → 8단계에서 고른 공룡·보유·탐험으로 정한다, D-144)로 로비·러너가 함께 읽는다. ~~운석 부수기 카드는 "곧 만나요!" 로 누를 수 없게 둔다.~~ → 8단계에서 [시작하기] 로 열었다. | `ObservePlayCharacterUseCase.kt`, `MiniGameLobbyScreen.kt` |
| D-093 | 그림 | 장애물·코인·하늘·언덕·땅은 Canvas 로 직접 그린다(그림 파일 불필요). 공룡만 도감 그림을 쓰고, 슬라이딩은 같은 그림을 납작하고 길게 그린다. | `RunnerDrawing.kt` |
| D-094 | 화면 | ~~상단 숫자 칸과 시작 안내는 Surface 대신 Box 로 그려 터치를 막지 않는다 → 화면 어디를 눌러도 시작·점프.~~ → 버튼 조작(D-097)으로 바뀌어 화면 터치는 쓰지 않는다. 러너는 탭 밖 전체 화면(하단 탭·재화바 없음). | `RunnerHud.kt`, `RunnerOverlays.kt` |
| D-095 | 접근성 | ~~게임 화면은 TalkBack 두 번 탭 = 점프, 사용자 동작 메뉴 = 슬라이딩.~~ → [점프]·[슬라이딩] 버튼이 TalkBack 버튼으로 읽히고 두 번 탭하면 동작한다(D-097). 카운트다운은 실시간 안내(live region), 결과 합계는 올라가는 숫자 대신 최종 합계만 읽는다. | `RunnerControls.kt`, `RunnerOverlays.kt`, `RunnerResultDialog.kt` |
| D-096 | 진동·패키지 | 부딪힘 진동 `HapticType.BUMP` 를 추가했다. 미니게임은 `feature/minigame/{lobby, runner, result}` 로 나눴다(명세 3절). | `HapticManager.kt`, `feature/minigame` |

## 5단계 보완 — 공룡 러닝 버튼 조작 (2026-11-09)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-097 | 입력 | 공룡 러닝 조작을 화면 쓸기 대신 버튼 두 개로 한다: 기본은 왼쪽 [점프](주황)·오른쪽 [슬라이딩](파랑). 위치는 `RunnerControls(jumpOnLeft = …)` 값 하나로 바꿀 수 있게 해 두었다(나중에 "버튼 위치 바꾸기" 설정을 만들 때). | `RunnerControls.kt` |
| D-098 | 입력 | 버튼은 손을 뗄 때가 아니라 누르는 순간 동작한다(점프가 늦지 않게). [점프] 는 한 번 누를 때마다 한 번(누르고 있어도 반복하지 않음). ~~슬라이딩은 명세대로 0.6초.~~ → 슬라이딩은 누르고 있는 동안 계속(D-100). 손가락마다 따로 받아서 두 버튼을 동시에 눌러도 둘 다 동작한다. | `RunnerControls.kt` |
| D-099 | 화면 | 버튼은 땅 아래 흙 부분에 놓아 공룡·장애물을 가리지 않는다. 높이 104dp(명세 최소 56dp 보다 크게), 가운데를 비워 두 손 엄지로 나눠 누르기 좋게 했다. 시작 전·달리는 중에만 누를 수 있고, 카운트다운·일시정지·결과 팝업 동안은 흐리게 보인다. 시작 전에는 어느 버튼이든 누르면 시작한다(점프·슬라이딩은 하지 않음). | `RunnerScreen.kt`, `RunnerUiState.kt` |
| D-100 | 입력 | [슬라이딩] 은 누르고 있는 동안 계속 숙이고 떼면 일어난다. (D-282: 아래의 최소 0.6초와 "숙이는 중 점프" 는 없앴다) 명세의 "슬라이딩 0.6초" 는 최소 시간으로 바꿨다 → 톡 짧게 눌러도 0.6초는 숙여서 익룡 밑을 지나갈 수 있다. 공중에서는 숙이지 않고(점프 중에 누르고 있으면 빠르게 내려와 착지한 뒤 숙임), 숙이는 중 [점프] 를 누르면 일어나서 뛰고 그때도 계속 누르고 있으면 착지 후 다시 숙인다. 버튼에서 손이 떨어지는 모든 경우(뗌·버튼 밖으로 나감·팝업으로 취소·비활성)에 "뗌" 을 보내고, ViewModel 은 뗌을 단계와 상관없이 엔진에 전한다 → 일시정지 뒤에 "누르고 있음" 이 남지 않는다. | `RunnerEngine.kt`, `RunnerControls.kt`, `RunnerViewModel.kt`, `GameConfig.Runner` |

## 6단계 — 상점 알 상자 (FN-SHOP-001) (2026-11-10)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-101 | 구매 | 알 구매는 `BuyEggUseCase` 한 트랜잭션(`TransactionRunner` = Room `withTransaction`, `@Transaction` 과 같은 원자성)에서 "조건부 차감(D-030) → 알 행 추가" 로 처리한다. 가격은 화면이 보낸 값이 아니라 `GameConfig.EggPrice` 에서 읽고, 알 저장이 실패하면 차감도 롤백된다. 실제 Room 에서 20번 동시 구매해도 음수가 되지 않음을 `RoomBuyEggTest` 로 확인한다. | `BuyEggUseCase.kt`, `RoomBuyEggTest.kt` |
| D-102 | 구매 | 상점 알은 `source = SHOP`, 색 변형은 보상 알과 같이 균등 랜덤(D-055). 산 알은 보유 알 목록에만 들어가고 부화대에 저절로 올라가지 않는다(올리기는 바로가기 버튼으로 따로). | `BuyEggUseCase.kt` |
| D-103 | 화면 | 가격 버튼은 잔액이 모자라도 누를 수 있다(눌러야 안내를 받는다). 살 수 있는 가격은 주황, 모자라는 가격은 연한 색으로 구분한다. 모자라면 확인 팝업 없이 바로 재화 부족 팝업. 화면에서 본 잔액은 안내용이고 최종 판정은 트랜잭션이 한다(확인 팝업 뒤에 잔액이 줄었으면 재화 부족 팝업으로 바뀜). | `EggBoxCard.kt`, `ShopViewModel.kt` |
| D-104 | 화면 | 구매 확인 팝업에 "골드 N개를 써요. 사고 나면 M개가 남아요." 를 보여 줘서 아이가 쓰는 양을 이해하게 한다. [살래요] 연타·팝업이 떠 있는 동안의 다른 가격 버튼은 무시한다(한 번만 산다). 처리 중에는 팝업을 닫을 수 없다. | `ShopDialogs.kt`, `ShopViewModel.kt` |
| D-105 | 문구 | 재화 부족: 골드는 "골드가 조금 모자라요! / 골드 N개가 더 있어야 해요. 미니게임에서 골드를 모아 보세요!". 다이아는 미니게임에서 얻을 수 없어서 "골드로 살 수 있는 알도 있어요" 라고 안내하되, 버튼은 명세대로 [미니게임 하러 가기] + [다음에 할게요]. | `strings.xml`, `ShopDialogs.kt` |
| D-106 | 바로가기 | 구매 완료 팝업의 [부화대에 올리기] 는 부화대가 비어 있을 때만 보인다(팝업을 띄운 순간이 아니라 DB 의 실시간 부화대 상태로 판단). 누르면 `PlaceEggUseCase` 로 올린 뒤 부화장 탭으로 간다. 그 사이 다른 알이 올라갔으면 올리지 않고 부화장으로만 간다. 부화대가 차 있으면 "내 알 목록에 넣었어요" + [확인]. | `ShopViewModel.kt`, `ShopDialogs.kt` |
| D-107 | 확률 공개 | 등급별로 나올 수 있는 공룡과 확률을 바텀시트로 공개한다(명세 9절). 확률 = 1 / 종 수(균등), 소수 둘째 자리까지 반올림(7.14% / 9.09% / 20%). 부화와 공개 목록이 같은 `HatchingEngine.speciesPool` 을 써서 어긋날 수 없고, "공개 목록 i번째 = 실제 i번째 부화 결과" 를 단위 테스트로 확인한다. 중복일 때 돌려받는 양도 함께 보여 준다. | `HatchOdds.kt`, `GetHatchOddsUseCase.kt`, `HatchOddsSheet.kt` |
| D-108 | 확률 공개 | 확률 공개가 도감 비밀(D-067)보다 우선이다: 아직 못 만난 공룡도 이름·확률을 보여 주고 그림만 실루엣으로 둔다(처음 부화할 때 모습을 보는 재미는 남김). 이미 모은 공룡에는 "모았어요" 표시. | `HatchOddsSheet.kt` |
| D-109 | 화면 | [상점][탐험] 세그먼트 선택은 화면 상태(`rememberSaveable`)로 둔다(D-011). ~~탐험(FN-SHOP-003)은 "곧 만나요!" 자리만 있다.~~ → 9단계에서 탐험 화면을 넣었다(D-156). 가속 아이템(4.1.2)·~~광고 보상(4.1.3)~~은 P1 단계에서 알 상자 목록 아래에 붙인다(광고는 명세에서 빠짐, D-182). → 가속 아이템은 7단계에서 붙였다(D-124). | `ShopScreen.kt` |
| D-110 | 이동 | 부화장 이동 요청은 `Channel` 로 보내 화면이 잠깐 멈춰 있어도 잃지 않는다. [미니게임 하러 가기] 는 팝업을 닫고 미니게임 탭으로 간다(하단 탭 이동 규칙 그대로). 구매 효과음은 `coin` 을 재사용한다. | `ShopViewModel.kt`, `ShopScreen.kt`, `DinoNavHost.kt` |
| D-111 | 저장소 | `WalletRepository.get()` 을 추가했다. 재화 부족량을 같은 트랜잭션 안에서 읽어 "N개가 더 있어야 해요" 를 정확히 알려 준다. | `WalletRepository.kt` |

## 6단계 보완 — 부화 실패 복구 (2026-11-10)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-112 | 부화 | 부화 처리가 실패하면(저장·카탈로그 오류 등) 알은 100% 로 남고 안내가 "알을 한 번 더 톡 두드려 주세요!" 로 바뀐다. 다 깬 알을 두드리면 부화를 다시 시도한다. 저절로 되풀이하지 않고(고장이 계속돼도 끝없이 재시도하지 않음) 한 번에 하나만 돈다. 결과 팝업이 떠 있는 동안의 탭은 무시하고, 늦게 끝난 시도가 떠 있는 결과를 지우지 않는다. `NoEgg`(이미 부화했거나 다른 알로 바뀜)는 실패로 보지 않는다. 앱을 다시 켜면 이어서 부화하는 규칙(D-052)은 그대로이고, 같은 알이 DB 쪽에서 100% 가 되는 경우(앞으로의 자동 망치 정산 등)도 저절로 부화한다. 다만 화면이 이미 100% 로 보고 있던 같은 알은 DB 변경이 와도 저절로 다시 시작하지 않는다(부화 중에 저장한 진행 0 이 실패 뒤 늦게 도착해 생기던 우연한 재시도를 없앰). | `HatcheryViewModel.kt`, `HatcheryScreen.kt` |

## 7단계 — 가속 아이템·설정·알림 (FN-MAIN-004, 4.1.2, FN-SYS-002) (2026-11-13)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-113 | 자동 망치 | 친 횟수는 시작 시각만으로 정한다: `⌊(t − 시작) × 5 / 1000⌋`(0.2초마다 1번, 최대 300). 화면의 0.2초 정산과 재진입 오프라인 정산이 같은 함수를 써서, 나눠 정산하든 30초 뒤 한 번에 하든 결과가 같고 같은 탭을 두 번 세지 않는다. 시작·종료 시각과 "어디까지 반영했는지(lastSettledAt)" 를 부화대 행에 저장한다(스키마 변경 없음). | `AutoHammerEngine.kt`, `AutoHammer.kt` |
| D-114 | 저장·병합 | D-050 "남은 탭은 줄어들기만" 을 넓혔다: 메모리·DB 진행은 더 늦은 정산 시각으로 맞춘 뒤 더 많이 깬 쪽을 따른다. 자동 망치는 더 늦게 켠 것을 따르고, 맞춘 시각에 끝났으면 지운다. 순서·횟수와 상관없는 규칙이라(교환·멱등) 재진입 정산과 늦게 온 메모리 저장이 섞여도 아이 탭도 자동 망치 탭도 잃지 않는다. 저장·아이템 사용·화면이 모두 이 한 함수(`merge`)를 쓴다. | `AutoHammerEngine.kt`, `SaveHatchProgressUseCase.kt`, `HatcheryViewModel.kt` |
| D-115 | 시간 | 정산 시각은 뒤로 가지 않는다. 기기 시계를 뒤로 돌리면 그 시각을 다시 지날 때까지 자동 망치가 멈춰 있고, 앞으로 돌려도 자동 망치 하나가 깎는 양은 최대 300탭이다(지속시간 상한). | `AutoHammerEngine.kt` |
| D-116 | 연출 | 화면이 켜져 있을 때만 0.2초마다 정산하며 알 오른쪽 위의 망치가 내려치고 조각이 튄다. 초당 5번 효과음·진동은 시끄러워서 내지 않고, 균열 단계가 바뀔 때만 소리·진동을 낸다. 화면에 다시 들어오면 첫 정산에서 밖에 있던 동안의 탭이 한 번에 들어가고 망치는 한 번만 친다. 앱을 처음 열 때는 불러오는 순간 정산해서 보여 주고 그 결과를 저장한다. | `HatcheryViewModel.kt`, `TappableEgg.kt` |
| D-117 | 저장 | 자동 망치 탭만으로는 디바운스 저장을 하지 않는다(시각으로 다시 계산되므로 앱이 갑자기 죽어도 잃지 않는다). 아이 탭의 디바운스 저장·ON_STOP 저장 때 정산 시각과 함께 저장하고, 자동 망치가 끝나는 순간 한 번 저장한다. | `HatcheryViewModel.kt` |
| D-118 | 자동 망치 | 작동 중에는 다시 쓸 수 없다(버튼이 남은 초를 보여 주고 눌러도 아무 일 없음, 아이템 낭비 방지). 알이 다 깨지면 남은 시간은 부화대와 함께 사라진다(다음 알로 넘어가지 않음). | `UseBoostItemUseCase.kt`, `HatcheryViewModel.kt` |
| D-119 | 아이템 | 아이템 버튼을 누르면 바로 쓰지 않고 "○○를 쓸까요?" 를 묻는다 → 알을 연타하다 옆 버튼을 잘못 눌러 산 아이템을 낭비하지 않는다. 팝업에 실제로 줄어들 탭 수("지금 쓰면 17번 줄어들어요")를, 다 깰 수 있으면 "지금 쓰면 알이 바로 깨어나요!" 를 보여 준다. 다 깬 알·부화 중·결과 팝업 동안은 버튼을 누를 수 없다. | `ItemDialogs.kt`, `HatcheryUiState.kt` |
| D-120 | 아이템 | 아이템 사용은 한 트랜잭션: 화면 메모리 진행을 함께 받아 DB 와 합침 → 지금까지 자동 망치 정산 → 수량 조건부 차감(D-030) → 효과 → 저장. 디바운스 전의 아이 탭도 잃지 않고 물약 30% 도 화면에 보이던 남은 탭 기준이다. 쓰는 동안(수 ms)의 알 탭은 무시하고, 쓰지 않은 경우(0개·작동 중·다 깸)에도 합친 진행은 저장한다. | `UseBoostItemUseCase.kt` |
| D-121 | 밸런스 | 부화 물약 30% 는 버림(58 → 17), 최소 1. 부화 망치 200탭은 남은 탭보다 많으면 0 에서 멈춘다. | `BoostItemRules.kt` |
| D-122 | 아이템 | 수량 0 버튼도 누를 수 있다(흐리게 그림). 자동 망치·물약은 "○○가 없어요! / 상점에서 구매할까요?" → [상점에 가기] 로 상점 탭의 가속 아이템 목록까지 바로 내려간다. 부화 망치는 팔지 않으므로(D-018) "공룡 러닝에서 500m 넘게 달리면 받을 수 있어요!" + [미니게임 하러 가기]. | `ItemDialogs.kt`, `DinoNavHost.kt` |
| D-123 | 내비게이션 | 상점 탭은 탭 상태를 복원(restoreState)해서 경로 인자로는 "가속 아이템을 보여 줘" 가 전달되지 않는다. 요청을 NavHost 의 화면 상태로 들고 있다가 상점 화면이 [상점] 세그먼트로 바꾸고 목록을 옮긴 뒤 지운다. | `DinoNavHost.kt`, `ShopScreen.kt` |
| D-124 | 상점 | 4.1.2 는 알 상자 아래 "가속 아이템" 칸: 자동 망치(800골드)·부화 물약(1,200골드) 카드에 설명·지금 가진 수를 보여 주고, 부화 망치는 "선물로만 받아요" 안내 카드로 둔다. 구매는 알 상자와 같은 규칙(가격은 GameConfig, 한 트랜잭션, 확인 팝업에 쓰는 양·남는 양, 모자라면 바로 재화 부족 팝업)이고 완료 팝업에 [부화장에 가기]. | `ShopScreen.kt`, `BoostItemCard.kt`, `BuyItemUseCase.kt` |
| D-125 | 알림 | 자동 망치로 다 깨질 시각에 WorkManager 지연 작업 하나(고유 이름, 새로 예약하면 바뀜)로 로컬 알림을 예약한다. 정확한 알람 권한 대신이라 절전 중엔 조금 늦을 수 있다. 쓰는 순간·화면을 떠날 때(ON_STOP)·작동 중 물약/망치를 쓸 때 다시 예약하고, 다 못 깨면 지운다. 띄우기 직전에 다시 확인한다(알림 설정 ON, 같은 알이 아직 부화대에 있음, 지금까지 정산하면 다 깨짐). 앱을 보고 있으면 띄우지 않는다(부화장이 바로 부화 연출을 보여 줌). | `HatchReadyNotificationScheduler.kt`, `HatchReadyWorker.kt`, `HatchReadyNotificationUseCases.kt` |
| D-126 | 알림 | 문구는 "알이 깨어날 준비가 됐어요! / 부화장에 가서 아기 공룡을 만나 보세요!" — 개인정보·외부 링크 없음(명세 9절). 누르면 런처와 같은 인텐트로 앱을 연다. 채널 "알 부화 알림" 은 앱 시작 때 만든다(기기 설정 목록에 보이게). | `HatchReadyNotifier.kt`, `DinoHatcheryApp.kt` |
| D-127 | 빌드 | WorkManager 기본 자동 초기화를 매니페스트에서 빼고 `DinoHatcheryApp` 이 `HiltWorkerFactory` 로 초기화한다(작업이 UseCase 를 주입받게). 앱 전체가 화면에 보이는지 알기 위해 `lifecycle-process` 를 추가했다. | `AndroidManifest.xml`, `DinoHatcheryApp.kt`, `libs.versions.toml` |
| D-128 | 권한 | Android 13+ 알림 권한은 처음 필요한 순간(자동 망치 사용)에 한 번만 묻고 물어봤다는 사실을 DataStore 에 기록한다(사용자 설정과 별개 키). 알림 설정을 꺼 둔 아이에게는 묻지 않는다. 그 뒤로는 설정 화면에서 알림 스위치를 켤 때만 다시 묻는다. 거절했거나 기기에서 막혀 있으면 "어른에게 기기 설정에서 켜 달라고 부탁해 보세요" 안내만 하고 기기 설정 화면으로 바로 보내지 않는다(앱 밖은 어른 영역, 명세 9절). | `ShouldAskNotificationPermissionUseCase`, `SettingsViewModel.kt`, `SettingsDataStore.kt` |
| D-129 | 설정 | 줄 전체를 눌러도 스위치가 바뀌고 "켜짐/꺼짐" 을 글자로도 보여 준다. 음량은 10% 단위 슬라이더로, 끄는 동안은 화면에만 반영하고 손을 떼면 한 번 저장한다. 효과음은 새 음량으로 한 번 들려준다(`SoundManager.preview`: 저장이 반영되기 전이라도 그 음량으로). 꺼진 항목의 슬라이더는 움직일 수 없다. 불러오기 전에는 비워 둔다. 설정 변경은 `UpdateSettingUseCase` 하나로 한다(D-013). | `SettingsScreen.kt`, `SettingsViewModel.kt`, `UpdateSettingUseCase.kt` |
| D-130 | 사운드 | 배경 음악은 MediaPlayer 반복 재생: 설정을 읽기 전에는 틀지 않고(BGM 을 끈 아이에게 잠깐 소리가 나지 않게), 앱이 화면 밖이면 멈췄다 돌아오면 이어서 튼다. 공룡 러닝 화면은 `bgm_game`, 나머지는 `bgm_main`. 파일이 없으면 아무것도 하지 않는다(D-058 과 같음). | `BgmPlayer.kt`, `SoundManager.kt`, `DinoApp.kt`, `DinoAppViewModel.kt` |
| D-131 | 화면 | 알의 폭 상한(화면 폭 62%)을 알을 감싼 Box 로 옮기고 알에는 비율만 둔다. 알에 바로 폭을 고정하면 세로가 모자랄 때(가속 도구 슬롯이 생긴 화면) 알이 줄지 못하고 등급 뱃지·안내 문구 위로 넘쳤다. | `HatcheryScreen.kt` |
| D-132 | 패키지 | 알림 예약·작업·권한 확인을 위한 `core/notification` 패키지를 추가했다. 도메인·ViewModel 은 인터페이스(`HatchReadyNotificationScheduler`, `NotificationPermissionChecker`)만 안다. | `core/notification` |
| D-133 | 그림 | 자동 망치(하늘색 머리 + 번개)·부화 물약(분홍 유리병)·설정 아이콘(음표·진동·종)·알림 작은 아이콘(금 간 알, 흰색 한 가지)을 직접 그린 벡터로 만들었다(D-007 과 같은 이유). 휘두르는 망치는 아이콘을 좌우로 뒤집어 손잡이 끝을 축으로 돌린다. | `res/drawable/ic_item_*`, `ic_music`, `ic_vibration`, `ic_bell`, `ic_notification`, `TappableEgg.kt` |

## 8단계 — 운석 부수기·캐릭터 선택·도감 필터 (FN-GAME-002·003, FN-DOCK-003) (2026-11-14)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-134 | 운석 | 첫 탭에 15초가 흐르기 시작하고 그 탭도 1 로 센다(아이가 준비되기 전에 시간이 줄지 않음). 탭마다 먼저 흐른 시간을 반영하므로 시간이 다 된 순간의 탭은 세지 않는다. 탭은 알과 같은 `TapRateLimiter`(최근 1초 10회, 멀티터치는 손가락마다 1회)를 따로 하나 가진다. | `MeteorGame.kt` |
| D-135 | 운석 | 시간은 단조 시계(`elapsedRealtimeMillis`, D-044)로 재고 프레임·탭마다 흐른 만큼 더하되 한 번에 0.1초까지만 더한다(`GameConfig.Meteor.MAX_STEP_MILLIS`) → 화면이 버벅여 아이가 못 누른 시간은 세지 않는다(러너 D-081 과 같은 이유). 쉬는 동안(앱이 화면 밖·쉬는 팝업)은 세지 않는다. | `MeteorGame.kt` |
| D-136 | 운석 | 균열 3단계(D-020)는 알과 같은 정수 비교로 부순 양 33%·66% 에서 바뀐다(120 → 40·80번째 탭). 2단계는 금 사이로 용암빛이 보인다. 보통 탭 = `tap` 소리 + 가벼운 진동 + 눌림·돌 부스러기, 단계가 바뀌는 탭 = `crack` 소리 + 강한 진동 + 크게 흔들림, 부서짐 = 새 효과음 `smash` + 두 번 진동 + 조각이 사방으로, 시간 끝 = `fail` + 도리도리 흔들림. 연출은 받아들인 탭에만 보낸다(D-057). | `MeteorGame.kt`, `MeteorViewModel.kt`, `MeteorDrawing.kt`, `SoundManager.kt` |
| D-137 | 운석 | 하는 중 일시정지 버튼·뒤로 가기·앱이 화면 밖(ON_PAUSE) → 쉬는 팝업. [계속하기] 뒤에는 러너의 3, 2, 1 대신 "운석을 톡 누르면 이어서 해요!" — 다음 탭부터 시간이 다시 흐른다. 이어 하기를 기다리는 중의 뒤로 가기는 쉬는 팝업을 다시 띄우고(그만하기를 고를 수 있게), 시작 전·결과 팝업의 뒤로 가기는 로비로 간다. | `MeteorViewModel.kt`, `MeteorScreen.kt` |
| D-138 | 운석 | 쉬는 팝업의 [그만하기] 는 정산 없이 로비로 돌아간다(팝업에 "그만하면 이번 판 선물은 받을 수 없어요" 로 미리 알림). 보상이 결과(부숨/시간 끝)로만 정해져 도중 몫이 없고, 시작하자마자 그만둬 실패 보상(골드 30)을 몇 초마다 받는 반복을 막는다. 러너(D-089: 달린 만큼 정산)와 다르다. | `MeteorOverlays.kt`, `MeteorScreen.kt` |
| D-139 | 운석 | 정산은 `SettleMeteorGameUseCase` 한 트랜잭션(골드·부화 망치·기록)이고 앱 스코프에서 한 판에 한 번만 한다. 30% 보너스는 트랜잭션 전에 주입 Random 으로 한 번 뽑는다: 0~99 중 0~29 당첨(`RewardRoller`, 탐험 확률 보상도 이것을 쓴다). 저장에 실패하면 보상 없이 결과와 "다시 해 볼까요?" 를 보여 준다. | `SettleMeteorGameUseCase.kt`, `RewardRoller.kt`, `MeteorRewardCalculator.kt` |
| D-140 | 기록 | 운석 최고 기록 = 가장 빨리 부순 시간(ms, 작을수록 좋음, 0 = 기록 없음). `MiniGameType.lowerScoreIsBetter` 로 방향을 정하고 DAO 는 조건부 UPDATE 한 문장(`updateIfLower`, D-030)으로 저장한다. 못 부순 판은 기록을 남기지 않는다. 남은 시간이 아니라 걸린 시간으로 저장해서 제한 시간을 바꿔도 지난 기록의 뜻이 그대로다. 표시는 소수 첫째 자리 버림("12.3초", 14.99초가 "15.0초" 로 보이지 않게). 스키마 변경 없음. | `MiniGameType.kt`, `MiniGameRecordDao.kt`, `MeteorResult.kt`, `AmountFormat.kt` |
| D-141 | 운석 화면 | 탭 밖 전체 화면(D-008)·게임 BGM(D-130). 밤하늘 위에 화면 폭 90% 정사각형 운석 칸(손가락이 닿는 순간 1탭, TalkBack 은 클릭). 시간은 초 숫자(바뀔 때만 화면 구성) + 프레임마다 그리기만 다시 하는 막대(D-082), 마지막 3초는 칸·막대가 빨갛고 숫자가 두근두근. "내구도" 대신 쉬운 말 "운석 단단함 95 / 120" + 막대. 안내는 운석 아래 높이 고정 칸에 둬서 운석이 움직이지 않는다. 부서짐·시간 끝 연출 0.9초(`FINISH_PAUSE_MILLIS`) 뒤 결과 팝업. | `MeteorScreen.kt`, `MeteorHud.kt`, `MeteorOverlays.kt`, `DinoApp.kt` |
| D-142 | 결과 팝업 | 운석 결과: 제목(최고 기록이에요! / 운석을 부쉈어요! / 아쉬워요! 시간이 다 됐어요), 부순 시간 또는 남은 단단함, 최고 기록(+ NEW!), 받은 선물(기본 보상 카운트업 + 보너스 줄). 보너스를 못 받았으면 "부수면 30% 확률로 부화 망치도 받아요!"(확률 공개, 명세 9절 원칙), 실패면 "15초 안에 부수면 골드 200개를 받아요!" 로 다음 목표를 알린다. 보상 종류는 GameConfig 에서 바꿔도 보이게 모든 `Reward` 를 그린다. 바깥을 눌러도 닫히지 않는다(D-091). | `MeteorResultDialog.kt` |
| D-143 | 캐릭터 | 고른 공룡 id 하나를 설정과 같은 DataStore 에 저장한다(`play_character_id`): 진행 데이터가 아니라 "고른 것" 이고 Room 스키마를 바꾸지 않는다. 읽을 때마다 보유·탐험을 다시 확인하므로 로그아웃·기록 초기화 뒤 남은 값도 안전하다. 클라우드 저장 목록(FN-SYS-004)에는 없어서 올리지 않는다. | `SettingsDataStore.kt`, `PlayCharacterRepository.kt` |
| D-144 | 캐릭터 | 지금 캐릭터 = 고른 공룡 → 기본 벨로키랍토르 → 탐험 중이 아닌 첫 보유 공룡(도감 순) → (모두 탐험 중이면) 기본 캐릭터 그림으로 논다(게임은 막지 않음). 고른 공룡이 탐험을 떠나도 고른 값은 지우지 않아 돌아오면 다시 그 공룡이다. 탐험 중 판정은 종 단위(탐험 기록이 종 id)이고 보상을 받기 전까지다. → 탐험(FN-SHOP-003)은 한 마리는 남기게 하면 마지막 경우가 생기지 않는다. | `PlayCharacterRules.kt`, `ObservePlayCharacterUseCase.kt` |
| D-145 | 캐릭터 | 로비의 "함께 뛸 친구" 카드 전체가 [바꾸기] 버튼이다(TalkBack 한 문장). 선택 화면(탭 밖 전체 화면)은 보유 공룡만 3열·도감 순, 지금 친구 = 주황 굵은 테두리 + "골랐어요", 탐험 중 = 흑백·흐리게 + "탐험 중" + 누를 수 없음. 카드를 누르는 순간 저장하고 그 공룡 울음소리 + 짧은 진동, [다 골랐어요]·뒤로 가기는 돌아가기만 한다. 저장 전에 UseCase 가 보유·탐험을 다시 확인한다(화면이 오래된 목록을 보고 있어도 안전). | `CharacterSelectScreen.kt`, `CharacterSelectViewModel.kt`, `SelectPlayCharacterUseCase.kt`, `MiniGameLobbyScreen.kt` |
| D-146 | 도감 필터 | 칸(시대·먹이·등급)마다 하나만 고르고(전체 / 값 하나), 칸끼리는 AND. 고른 칩을 다시 누르면 그 칸만 전체로 돌아간다. 칩은 버튼과 같은 56dp 높이 알약이고 고르면 진하게 채워진다(등급 칩은 등급 색). 한 줄에 다 안 들어가면 옆으로 밀지 않고 다음 줄로 넘긴다(FlowRow) → 작은 폰에서도 "백악기" 칩이 잘려 숨지 않는다(기기 확인 때 411dp 폭에서 잘려 바꿨다). 식성은 `diet` 만 본다(D-024). | `DexFilter.kt`, `DexFilterBar.kt` |
| D-147 | 도감 필터 | 아직 못 만난 공룡도 조건에 맞으면 실루엣 그대로 결과에 넣는다(이름은 여전히 "???") → "백악기 공룡 17마리 중 몇 마리를 모았나" 를 볼 수 있다(컬렉션 보상 목표와 같음). 시대 힌트(D-068)·확률 공개(D-108)로 이미 알려 주는 정도의 정보다. | `DexFilter.kt` |
| D-148 | 도감 필터 | 칩 세 줄은 그리드 맨 위 칸으로 넣어 카드와 함께 스크롤한다(고정하면 작은 폰에서 카드가 한 줄만 보임). 수집 현황은 그대로 고정·전체 기준(D-069)이고, 조건을 고르면 칩 아래 "N마리 중에 M마리를 모았어요" 를 보여 준다. 0건이면 카드 자리에 "이 조건에 맞는 공룡은 없어요" + [모두 보기](모든 칸 전체). 고른 칩은 ViewModel 메모리에 둔다(탭을 오가도 유지, 앱을 새로 켜면 전체). | `DexScreen.kt`, `DexViewModel.kt`, `DexUiState.kt` |
| D-149 | 그림·문구 | 체크 아이콘 `ic_check`(tint), 흑백 공룡 그림(`DinosaurImage(grayscale)`), 시대 이름 문자열(`Period.labelRes`)을 추가했다. 운석 설명의 "15초" 는 GameConfig 값으로 채운다. | `res/drawable/ic_check.xml`, `DinosaurImage.kt`, `DinosaurLabels.kt`, `strings.xml` |
| D-150 | 테스트 | 로비에 [시작하기] 가 둘이라 게임별 testTag(`RUNNER_PLAY_TAG`, `METEOR_PLAY_TAG`)로 찾는다. 운석 UI 테스트는 실제 시간으로 흘러 판마다 십몇 초 걸린다. 부수는 판은 프레임을 멈추고(`autoAdvance = false`) 0.11초마다 탭한다(탭마다 최대 0.1초씩 시간이 반영돼 약 11.9초에 부서짐). | `MiniGameLobbyScreen.kt`, `MeteorScreenTest.kt` |

## 9단계 — 도감 수집 보상·탐험대 파견 (FN-DOCK-004, FN-SHOP-003) (2026-11-14)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-151 | 탐험 규칙 | 탐험지마다 한 번에 탐험대 하나(동시에 최대 3개). 보내도 탐험 중이 아닌 공룡이 1마리는 집에 남아야 한다(`MIN_DINOS_AT_HOME`) → 미니게임 친구가 늘 있다(D-144 의 "모두 탐험 중" 경우가 생기지 않음). 그래서 공룡이 1종뿐인 신규 유저는 튜토리얼 알을 부화시킨 뒤에야 보낼 수 있다. 공룡은 종 단위(D-144), 보상을 받기 전까지 탐험 중이다. | `GameConfig.Expedition`, `ExpeditionRules.kt` |
| D-152 | 탐험 시간·보상 | 명세대로 기기 시간(벽시계): 끝 = 시작 + 시간 × 1시간, 그 순간부터 받을 수 있다. 기기 시간을 앞으로 돌리면 바로 끝나고, 뒤로 돌리면 남은 시간은 전체 시간을 넘지 않게 자른다. 보상은 받는 순간 트랜잭션 전에 한 번 뽑는다(운석 D-139 와 같음, 출발 때 정해 두지 않아 스키마 변경 없음). 공룡 수 보너스는 떠날 때 기록한 마리 수로 골드에만(D-019): 1시간 300/360/420, 4시간 1,000/1,200/1,400 + 30% 일반 알, 8시간 2,000/2,400/2,800 + 일반 알 + 10% 희귀 알. 알은 획득 경로 EXPEDITION. | `ExpeditionRules.kt`, `ExpeditionUseCases.kt` |
| D-153 | 탐험 알림 | 탐험마다 WorkManager 고유 작업 하나(`expedition_done_{id}`, REPLACE)를 끝나는 시각에 예약한다. 알림 설정과 상관없이 예약하고 띄우기 직전에 다시 확인한다(설정 ON, 아직 안 받음, 기기 시간으로 끝남) → 나중에 알림을 켜도 온다. 앱을 보고 있으면 띄우지 않는다(D-125 와 같음). 채널은 "탐험 알림" 으로 부화 알림과 나눴고(기기 설정에서 따로 끔), 알림 id 가 탐험마다 달라 서로 덮지 않는다. 보상을 받으면 예약과 떠 있는 알림을 지운다. 예약은 기기에만 있어 백업·기록 복원으로 돌아오지 않으므로 앱을 켤 때마다 진행 중인 탐험을 다시 예약한다(이미 끝난 탐험은 건드리지 않음: 그 알림 작업 때문에 앱이 켜졌을 수 있다). WorkManager 지연은 기기가 켜진 뒤 흐른 시간으로 세서 기기 시간을 앞으로 돌려도 원래 지연만큼 기다린다(기기에서 확인) → 매니페스트 리시버로 기기 시간 변경(TIME_SET)을 받아 받지 않은 탐험 모두를 끝나는 시각(기기 시간) 기준으로 다시 예약하고, 이미 끝났으면 바로 띄운다. 리시버는 Hilt EntryPoint 로 의존성을 꺼낸다(@AndroidEntryPoint 리시버의 super.onReceive 는 Kotlin 에서 컴파일되지 않음). 알림 권한은 처음 탐험을 보낼 때 묻는다(자동 망치와 같은 "물어봤음" 기록, D-128). 예약 실패로 출발을 막지 않는다. | `ExpeditionNotificationScheduler.kt`, `ExpeditionDoneWorker.kt`, `ExpeditionNotifier.kt`, `TimeChangeReceiver.kt`, `DinoHatcheryApp.kt`, `AndroidManifest.xml` |
| D-154 | 컬렉션 규칙 | "모은 공룡" = 보유 수 1 이상이고 카탈로그에 있는 종(D-066). 식성은 `diet` 만 본다(D-024: 테리지노사우루스 = 초식, 스피노사우루스 = 육식). "N마리 모으기" 진행도는 N 에서 멈춘다. 목표가 0 인 컬렉션은 끝나지 않은 것으로 본다(공짜 보상 방지). 받기는 한 트랜잭션: 지금 보유 공룡으로 조건을 다시 계산 → 조건부 수령 표시(D-030, 연타·중복 방지) → 지급. 지급이 실패하면 수령 표시도 되돌린다. 알 보상은 획득 경로 REWARD. | `CollectionRules.kt`, `CollectionRewardUseCases.kt` |
| D-155 | 도감 보상 화면 | 도감 제목 줄 오른쪽 [도감 보상] 버튼(받을 수 있으면 주황 + 빨간 숫자 뱃지) → 탭 밖 전체 화면(D-008). 카드 7장은 GameConfig 순서 그대로(받는 순간 카드가 움직이지 않게): 이름 / 조건 설명 / 진행 막대 + "3 / 5마리" / 선물 알약 + 버튼. 버튼은 조건 전 = 꺼진 [보상 받기], 달성 = 주황 테두리 카드 + 켜진 [보상 받기], 받은 뒤 = 체크 + "받았어요". 명세의 [수령 완료] 는 아이가 읽기 쉬운 "받았어요" 로 썼다(D-141 "내구도 → 단단함" 과 같은 원칙). 받으면 "선물을 받았어요!" 팝업(카운트업, 알이면 "내 알 목록에 넣었어요"). | `CollectionRewardScreen.kt`, `DexRewardsButton.kt`, `DexScreen.kt` |
| D-156 | 탐험 화면 | 상점 탭 [탐험] 세그먼트에 탐험지 카드 3장: 쉬는 중 = [탐험 보내기], 탐험 중 = 함께 간 친구 그림 + "3시간 12분 남았어요" + 진행 막대(탐험지 색), 끝남 = 주황 테두리 + [보상 받기]. 남은 시간은 화면을 보는 동안만 1초마다 다시 센다. [탐험 보내기] → 탭 밖 "○○ 탐험 준비" 화면 하나에서 위에서 아래로 친구(3열, 고르면 "같이 가요", 탐험 중 = 흑백 "탐험 중", 자리가 없으면 흐리게) → 시간(1/4/8시간 세그먼트) → 받을 선물(골드 보너스 반영, 확률 보상은 "30% 확률로 일반 알 1개" 로 공개, 명세 9절 원칙) → 아래 고정 [탐험 출발!]. 처음 골라져 있는 시간은 가장 짧은 1시간(`DEFAULT_DURATION_HOURS`, 아이가 금방 결과를 본다)이고, 고른 값은 ViewModel 메모리에만 둔다. [탐험 출발!] 을 누르면 돌아갈 때까지 그 순간 화면을 그대로 둔다(기기 확인 때 출발 직후 알림 권한 창 뒤로 "탐험 중"·"보낼 수 있는 친구가 없어요" 가 보여서 고쳤다). 탐험지는 보상이 같고 이름·그림·색만 다르다(명세에 탐험지별 보상 없음). | `ExpeditionScreen.kt`, `ExpeditionSetupScreen.kt`, `ExpeditionDestinations` |
| D-157 | 클라우드 저장 | FN-SYS-003·004(Firebase)는 아직 없어서 이번 단계에서 `SaveSnapshot`(schemaVersion 1)과 기기 쪽 절반(`SaveSnapshotStore`: Room 전체 읽기 → 사본, 사본 → Room 통째로 바꾸기, 각각 한 트랜잭션)을 만들었다. 명세 목록(지갑·아이템·알·부화대·보유 공룡·컬렉션 보상·탐험·미니게임 기록)을 모두 담고, 광고 횟수·설정·고른 캐릭터(DataStore, D-143)는 담지 않는다. Entity 와 따로 둔 직렬화 모델이고 enum 은 이름으로(D-029), 알·탐험 id 를 그대로 담아 부화대가 같은 알을 가리킨다. 모르는 키는 무시하고 더 새 schemaVersion 은 거절한다. 테이블을 더하지 않아 DB 버전은 1 그대로. Firestore 업로드·병합은 FN-SYS-004 단계에서 이 위에 붙인다. → 10단계에서 붙였다. 기기에 넣을 때 id 는 새로 매기도록 바꿨다(D-168). | `data/sync/*`, `SaveSnapshotDao.kt` |
| D-158 | 공통 부품 | 운석 결과 팝업에만 있던 보상 줄(아이콘 + 양 + TalkBack 문구)을 `RewardRow`·`RewardList`·`RewardPill` 로 옮겨 운석·도감 보상·탐험이 함께 쓴다. 알 보상 아이콘(`ic_tab_hatchery`, 한 가지 색)은 색을 지정하지 않아 검게 보였다 → 등급 색으로 칠한다. | `core/designsystem/component/RewardRow.kt`, `MeteorResultDialog.kt` |
| D-159 | 시간 표시 | 남은 시간은 올림: 1시간 이상 "3시간 12분"(분 올림, 3:59:30 → "4시간"), 1시간 밑 "12분 30초", "30초". 끝나기 전에는 "0초" 가 보이지 않는다. | `TimeFormat.kt` |
| D-160 | 데이터 | 트랜잭션 안에서 조건을 다시 확인할 수 있게 `OwnedDinosaurRepository.getAll()`·`ExpeditionRepository.getActive()`(suspend)를 더했다(Room Flow 는 트랜잭션 밖에서 흐른다). | `OwnedDinosaurDao.kt`, `ExpeditionDao.kt` |
| D-161 | 문구 | 설정의 알림 설명을 "알이 깨어날 준비가 되거나 탐험대가 돌아오면 알려 줘요" 로 바꿨다. 탐험지 설명(화산 지대 "뜨거운 용암 옆에서 보물을 찾아요" 등)을 더했다. 컬렉션·탐험지 이름은 id → 문자열 표로 두고 GameConfig 와 1:1 인지 단위 테스트로 확인한다. | `strings.xml`, `CollectionLabels.kt`, `ExpeditionLabels.kt` |
| D-162 | 그림 | 선물 상자(tint / 색 포함), 시계, 탐험지 3곳(화산·숲·절벽) 아이콘을 직접 그린 벡터로 만들었다(D-007 과 같은 이유). | `res/drawable/ic_gift*`, `ic_clock`, `ic_expedition_*` |

## 10단계 — 로그인·클라우드 저장·시작 화면·계정 관리 (FN-SYS-003·004, 0.0, 5.2) (2026-11-15)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-163 | 빌드·Firebase | `app/google-services.json` 이 있을 때만 google-services 플러그인을 적용한다 → 파일 없이도 빌드되고 게스트로 모든 기능을 한다. Firebase 가 설정되지 않은 빌드에서 [Google로 로그인] 은 "지금은 로그인할 수 없어요" 안내로 끝난다(`FirebaseServices` 가 null). 웹 클라이언트 id(`default_web_client_id`)는 json 이 있을 때만 생기는 리소스라 이름으로 찾는다. json 은 `.gitignore` 에 넣었다(공개 저장소 경고 방지, 지우면 커밋 가능). 의존성: Firebase BOM 35.2.0(auth·firestore), credentials 1.6.0 + play-services-auth, googleid 1.2.1, coroutines-play-services. 분석·광고 SDK 없음. | `app/build.gradle.kts`, `FirebaseServices.kt`, `GoogleIdTokenRequester.kt` |
| D-164 | 계정 저장 | 계정 상태(accountMode, uid, displayName, lastCloudSavedAt, startScreenDone, lastPlayedAt)는 설정과 다른 DataStore 파일(`account`)에 둔다. 백업 규칙은 진행 DB·설정 파일만 포함(include)하므로 계정 파일·Firebase 로그인 정보·Firestore 캐시는 자동 백업에서 빠진다 → 백업으로 되살린 앱은 시작 화면부터 다시 고르고, 로그인하면 병합 규칙을 탄다. | `AccountDataStore.kt`, `DataStoreModule.kt`, `res/xml/*rules.xml` |
| D-165 | 계정 상태 | 계정 상태의 기준은 DataStore 다. Firebase 로그인 → 클라우드 확인·병합이 끝난 뒤에야 GOOGLE 로 확정한다 → 병합 중에 앱이 꺼져도 "반쯤 로그인" 이 남지 않는다. 앱을 켤 때 DataStore 가 GOOGLE 이 아닌데 Firebase 세션이 있으면 끊는다. 반대로 DataStore 는 GOOGLE 인데 Firebase 세션이 없으면(계정 삭제·토큰 폐기 등) 업로드는 실패로 보고 기기 기록으로 계속 논다. | `AuthRepository.kt`, `SyncManager.start()` |
| D-166 | Google 로그인 | Credential Manager 의 `GetSignInWithGoogleOption`(버튼으로 여는 Sign in with Google)을 쓴다 → 아이가 버튼을 눌렀을 때만 계정 창이 뜨고 자동 로그인·자동 선택은 없다. 창은 Activity 위에 떠야 해서 화면(`rememberGoogleSignInLauncher`)이 띄우고 ViewModel 은 결과(토큰/실패)만 받는다. 취소·계정 없음·네트워크·설정 오류는 모두 같은 안내("지금은 로그인할 수 없어요. 게스트로 먼저 놀아 볼까요?"). 토큰은 Firebase 로 바로 넘기고 저장하지 않는다. | `GoogleIdTokenRequester.kt`, `GoogleSignInLauncher.kt` |
| D-167 | Firestore | 문서 `users/{uid}/save/main` 에 SaveSnapshot 을 JSON 한 덩어리가 아니라 필드(지갑·아이템·알·부화대·공룡·컬렉션 보상·탐험·미니게임 기록·schemaVersion·updatedAt)로 저장한다(kotlinx JSON 트리 ↔ Map 변환: 콘솔에서 읽히고 규칙이 형식을 확인). 정수는 Long 으로 돌아와도 그대로 읽고, 모르는 필드는 무시, 더 새 schemaVersion 은 해석 전에 거절. 로그인 직후 병합은 서버 값(`Source.SERVER`)을 읽는다. 기기 캐시는 Firestore 기본값(켜짐) → 오프라인 쓰기는 쌓였다가 연결되면 자동 업로드. | `SaveSnapshotFirestoreCodec.kt`, `FirestoreSaveDataSource.kt`, `SaveSnapshot.kt` |
| D-168 | 기록 바꾸기 | ~~D-157: 알·탐험 id 를 그대로 넣는다~~ → 사본을 기기에 넣을 때 알·탐험 id 를 새로 매기고(AUTOINCREMENT, 이 기기에서 안 쓴 번호) 부화대가 새 알 id 를 가리키게 고친다. 기기마다 시드 알 id 가 1·2 로 같아서, 그대로 넣으면 부화장 화면이 메모리에 들고 있던 옛 알의 탭 진행(더 깬 쪽을 따르는 저장, D-052)이나 예약된 알림이 같은 번호의 새 알·탐험에 붙는다. 번호가 바뀌면 "알이 바뀜" 으로 무시된다(연결 테스트로 확인). 부화대가 가리키는 알이 사본에 없으면 빈 부화대. 로그아웃 초기화도 지운 뒤 다시 시드하므로 새 번호다. | `SaveSnapshotDao.replaceAll`, `RoomSaveSnapshotStoreTest` |
| D-169 | 병합 규칙 | "기기 기록이 초기 상태(게스트로 거의 플레이 안 함)" = 처음 받은 벨로키랍토르 말고 깨운 공룡이 없고, 골드·다이아가 처음(1,000 / 50)보다 많지 않고, 받은 컬렉션 보상·탐험·미니게임 기록이 없음. 처음 재화로 알·아이템을 사거나 튜토리얼 알을 조금 두드린 것은 초기 상태로 본다. 순서: 클라우드 없음 → 업로드 / 기기 초기 → 내려받기 / 클라우드가 초기 상태(다른 기기에서 로그인만 함) → 묻지 않고 업로드 / 둘 다 진행 → 묻기. 요약의 "모은 공룡 수" 는 1마리 이상 가진 종 수(도감 수집률 기준). | `SaveMergeRules.kt` |
| D-170 | 업로드 시간 | 자동 업로드(5초 디바운스·ON_STOP)는 서버 확인을 기다리지 않고 쓰기만 시작한다. 서버가 받으면 그때 lastCloudSavedAt 을 적는다(같은 계정이고 더 새 시각일 때만). [지금 저장하기]·계정 연결·로그아웃은 서버 확인을 최대 10초 기다리고, 넘으면 "인터넷이 연결되면 저장할게요"(기기에 쌓임). Firebase 로그인·클라우드 읽기는 각 15초 넘으면 로그인 실패. 값은 `GameConfig.CloudSave`. | `SyncManager.kt`, `GameConfig.kt` |
| D-171 | 업로드 시점 | "주요 이벤트" 를 UseCase 마다 알리지 않고 Room 테이블 변화로 안다: 부화대(incubator)·광고 횟수를 뺀 진행 테이블(지갑·아이템·알·보유 공룡·컬렉션 보상·탐험·미니게임 기록)이 바뀌면 5초 디바운스 뒤 올린다. 부화 완료·구매·보상·탐험·미니게임 정산이 모두 걸리고 새 기능도 빠지지 않는다. 탭·자동 망치는 부화대만 바꾸므로 올리지 않는다(명세: 탭마다 업로드 금지) — 탭 진행은 앱을 닫을 때(ProcessLifecycle ON_STOP) 함께 올라간다. | `LocalChangeSource.kt`, `DinoHatcheryApp.kt` |
| D-172 | 동시성 | 업로드·병합·로그아웃은 SyncManager 의 Mutex 로 한 줄로 세운다 → 기록 바꾸기·초기화 도중의 데이터가 올라가지 않는다. 병합 중에는 계정이 아직 GOOGLE 이 아니라 자동 업로드가 "게스트" 로 보고 건너뛴다. 기록 바꾸기+계정 확정, 로그아웃의 계정 지우기+초기화는 `NonCancellable` 로 화면을 떠나도 끝까지 한다. 여러 기기를 동시에 쓰는 경우는 명세에 없어 "마지막에 올린 기록" 이 남는다(기준은 늘 기기 Room). | `SyncManager.kt` |
| D-173 | 로그아웃 | 확인 팝업 → 마지막 저장을 **서버가 받았다고 확인해야만** 진행 → 계정 지우기 → Firebase 로그아웃 → 기기 기록을 신규 유저 상태로(한 트랜잭션) → 시작 화면. 오프라인이면 기기 기록을 지우지 않고 "지금은 로그아웃할 수 없어요" (안내 "계정에는 남아 있어요" 가 거짓이 되지 않게). 계정을 먼저 지우고 초기화한다 → 중간에 앱이 꺼져도 "로그인된 채 초기 기록" 이 남아 클라우드를 덮는 일이 없다(최악: 기록이 남은 게스트). 지운 기록에 딸린 부화 알림 예약·고른 미니게임 캐릭터도 지운다. 광고 횟수 표는 진행 데이터가 아니라 건드리지 않는다(D-157). | `SyncManager.signOut`, `SignOutUseCase`, `SaveSnapshotStore.resetToNewUser` |
| D-174 | 계정 연결 | 설정의 [Google 계정 연결하기] 도 로그인과 같은 병합 규칙을 쓴다 → 처음 쓰는 계정이면 지금 기기 기록이 그대로 올라가고(명세: 진행 유지), 계정에 이미 기록이 있으면 말없이 덮지 않고 고르게 한다. 내려받았으면 진행 중인 탐험 알림을 다시 예약한다(D-153). | `SignInWithGoogleUseCase` |
| D-175 | 화면 | 시작 화면: 전설 알 그림 + 앱 이름 + 한 줄 소개, 명세 순서대로 [Google로 로그인](테두리 버튼, 위) [게스트로 시작하기](채운 주요 버튼, 아래 — 게스트가 기본, 명세 9절), 각 버튼 밑에 "기록이 어디에 저장되는지" 한 줄. Google 공식 로고 대신 직접 그린 계정 아이콘(브랜드 에셋은 출시 전에 교체, ASSETS.md). 기록 고르기 팝업: 카드 두 장(이 기기 / 계정)을 나란히, 카드 전체가 버튼("이걸로 할래요"), "고르지 않은 기록은 지워져요" 를 빨간 글씨로, [다음에 할게요] = 로그인 취소(Firebase 로그아웃, 원래 상태). 설정 5.2 는 설정 카드 아래 "계정" 칸: 게스트 = 안내 + 빨간 경고 + [Google 계정 연결하기], 로그인 = "○○ 님으로 로그인했어요" + 마지막 저장 + [지금 저장하기] [로그아웃]. 결과는 팝업으로 알린다(저장했어요 / 인터넷이 연결되면 저장할게요 / 저장할 수 없어요). | `StartScreen.kt`, `AccountDialogs.kt`, `AccountSection.kt` |
| D-176 | 시각 표시 | "11월 14일 오후 3시 20분"(12시간제, 기기 시간대), 올해가 아니면 앞에 연도. 기록 카드에서는 날짜와 시각을 두 줄로. | `TimeFormat.kt` (`DisplayTime`) |
| D-177 | 내비게이션 | 시작 화면(StartRoute)을 그래프에 넣고, 첫 화면은 계정 상태를 처음 읽은 값으로 한 번만 정한다(읽는 동안은 배경만 → 메인이 잠깐 보이는 깜빡임 없음). 메인에 들어가면 시작 화면을 백스택에서 지운다. 하단 탭 이동은 graph 시작 화면 대신 부화장까지 꺼낸다. 로그아웃은 설정이 보낸 일회성 이벤트가 아니라 "시작 화면 미완료" 상태를 보고 앱이 옮긴다(로그아웃 도중 화면을 떠나도 빠짐없이) → 메인 백스택을 모두 꺼내고 탭마다 저장해 둔 상태도 지운다. | `DinoApp.kt`, `DinoNavHost.kt`, `DinoAppViewModel.kt` |
| D-178 | 업데이트 사용자 | 이 단계 전에 설치해 놀던 기기는 계정 파일이 없어 시작 화면이 한 번 보인다. [게스트로 시작하기] 를 누르면 기록은 그대로다(Room 은 건드리지 않음). 따로 옮기는 코드는 두지 않았다. | `AccountDataStore.kt` |
| D-179 | 마지막 플레이 | 기록 고르기의 "이 기기 기록 · 마지막으로 논 때" 는 주요 기록이 바뀔 때(5초 디바운스)와 앱을 닫을 때 적는 `lastPlayedAt`(게스트도 적음), 없으면 지금. 계정 기록은 마지막으로 올린 시각(updatedAt). | `SyncManager.recordPlayedAndUpload`, `SaveMergeRules.decide` |
| D-180 | 구조 | 5.2 계정 관리는 설정 ViewModel 과 나눈 `AccountViewModel` 이 맡는다(설정 화면 한 칸). 로그인 실패·기록 고르기 팝업과 로그인 창 띄우기는 시작 화면과 함께 쓴다(`feature/start/component`). 병합 판단은 `SaveMergeRules`(순수 Kotlin), 업로드 시점·병합 실행·로그아웃 순서는 `SyncManager`, 화면은 UseCase(`SignInWithGoogleUseCase`, `SaveNowUseCase`, `SignOutUseCase`, `ContinueAsGuestUseCase`)만 부른다. | `feature/settings/account/*`, `data/sync/*`, `AccountUseCases.kt` |
| D-181 | 테스트 | MainActivity 를 띄우는 UI 테스트는 시작 전에 게스트로 정하는 규칙(`StartAsGuestRule`, 앱의 계정 저장소 싱글턴을 그대로 씀 — 같은 파일에 DataStore 를 하나 더 만들면 안 된다)으로 시작 화면을 건너뛴다. 실제 Firebase 를 쓰는 로그인·업로드는 콘솔 설정이 필요해 자동 테스트하지 않고, 같은 계약의 가짜(`FakeCloudSaveDataSource`·`FakeAuthRepository`)로 SyncManager·병합·로그아웃·완료 기준 시나리오(게스트 3마리 → 연결 → 재설치 → 복원)를 단위 테스트한다. 수동 확인 절차는 `docs/FIREBASE_SETUP.md` 6단계. | `androidTest/testutil/StartAsGuestRule.kt`, `test/testutil/FakeAccount.kt`, `SyncManagerTest.kt` |

## 10단계 보완 — 광고 코드 정리 (2026-11-15)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-182 | 아동 정책 | 명세 9절(광고 의존성·코드·자리 UI 금지)에 맞춰 예전 명세(FN-SHOP-002 리워드 광고)에서 남아 있던 광고 코드를 지웠다: `ad_watch` 표(AdWatchEntity·AdWatchDao), AdWatchRepository·구현·Hilt 바인딩, `GameConfig.Ad`, 그 단위 테스트, 광고를 말하던 주석. 화면·의존성에는 원래 광고가 없었다. DB 는 버전 2 로 올리고 Room 자동 마이그레이션(`@DeleteTable` 로 `ad_watch` 만 삭제)을 쓴다 → 다른 표의 진행 데이터는 그대로다(fallbackToDestructiveMigration 은 여전히 쓰지 않음). 스키마 JSON 을 androidTest 에셋에 넣어 `MigrationTestHelper` 로 1 → 2 를 검증한다. `Clock.zoneId` 는 날짜·시각 표시용으로 남긴다. | `DinoDatabase.kt`, `app/schemas/.../2.json`, `app/build.gradle.kts`, `DinoDatabaseMigrationTest.kt` |

## 11단계 — 공룡 도트 스프라이트 시스템·샘플 3종 (명세 11절) (2026-11-18)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-183 | 구조 | 스프라이트는 순수 Kotlin(포즈·팔레트·레이어·합치기·검증)과 Android(비트맵 캐시·Composable)로 나눈다. 공룡마다 `sprite/{이름}Sprite.kt` 하나에 부위별 레이어 변형(`PixelLayer`: 64×64 칸 안 위치 + 여러 줄 문자열)을 두고, 포즈는 `LayerPlacement(칸, 변형, dx, dy)` 목록으로만 정한다(프레임 전체를 다시 그리지 않음). 등록은 `DinoSprites.all`. | `core/designsystem/dino/*` |
| D-184 | 레이어 순서 | 칸(`DinoLayerSlot`) 선언 순서대로 그린다: 먼 앞다리 → 먼 뒷다리 → 몸통+머리 → 꼬리 → 가까운 뒷다리 → 가까운 앞다리(두 발 공룡은 팔·날개). 꼬리를 몸통 위에 그려 뿌리가 몸통 외곽선을 덮게 한다 → 이음새에 선이 없다. 먼 쪽 다리는 그림자 색으로 칠한다(그림자 1단계 규칙 안에서 앞뒤 구분). 몸통 안으로 들어가는 다리·꼬리 뿌리 부분은 외곽선 없이 칠해 둔다. 숨쉬기·달리기의 1픽셀 들썩임은 몸통·꼬리·팔만 옮기고 다리는 바닥에 둔다. | `DinoSprite.kt`, `sprite/*` |
| D-185 | 검증 | 자동 검사 = 64줄×64글자, 팔레트 밖 문자, 볼터치 뺀 8색 이하(같은 색은 한 번), 반투명 없음, 고립 픽셀(8방향 이웃 모두 투명) 없음, 바깥 테두리는 외곽선 문자뿐, 레이어가 칸 밖으로 안 나감, 6포즈 모두 있음. 디자인 규칙은 테스트로: 발 = y=59(점프 제외), 긴 쪽 길이 45~59px(약 80%), 슬라이딩 높이 = IDLE 의 0.5~0.7, 애니메이션 두 프레임이 다름, 공룡끼리 실루엣 겹침(IoU) 0.75 미만. 계단 고르기·베개 명암은 미리보기 화면에서 눈으로 본다. 문자 규칙상 9번째 색은 생길 수 없어서 색 세기는 제한값을 낮춰 테스트한다. | `DinoSpriteValidator.kt`, `DinoSpritesTest.kt` |
| D-186 | 확대 | 칸의 짧은 변에 들어가는 가장 큰 정수 배율 + 정수 px 가운데 정렬 + `FilterQuality.None`. 칸이 64px 보다 작으면(정수 배율 불가) 잘리는 대신 칸에 맞게 줄인다. | `DinoSpriteLayout.kt`, `DinoImage.kt` |
| D-187 | PNG 시트 | `drawable-nodpi/dino_{id}.png` 가 384×64 로 읽히면 6칸으로 잘라 우선 쓴다. 지금의 벡터 placeholder(같은 이름 xml)는 비트맵으로 읽히지 않아 자연히 격자 스프라이트로 넘어간다. 크기가 다르면 경고 로그 후 무시. 반투명 픽셀은 알파 128 기준으로 0/255 로 맞춘다(도트 규칙 보장). 캐시는 (speciesId, pose) 키의 프로세스 전역 `ConcurrentHashMap`(64×64 × 6 × 30종 ≈ 3MB 이하). | `DinoSpriteCache.kt` |
| D-188 | 디버그 화면 | ~~"공룡 도트 미리보기" 는 `src/debug` 의 별도 Activity(+ 디버그 전용 런처 아이콘 "도트 미리보기", 별도 task)로 둔다 → 게임 내비게이션·시작 화면·Hilt 와 섞이지 않고 릴리스 빌드에는 코드·문구가 없다. 배율은 화면 픽셀 기준(1× = 실제 64px)이라 칸 크기를 px 로 맞춘다. 보기 옵션은 화면 안에서만 쓰는 상태라 ViewModel 없이 `rememberSaveable`. 바닥줄(y=59) 겹쳐 보기 옵션을 더했다.~~ → D-218 에서 지움 | ~~`app/src/debug/*`~~ |
| D-189 | 팔레트 | 팔레트 칸은 메인/배/포인트1/포인트2 고정, 외곽선(45%)·그림자(20%)는 계산. 명세 색이 칸과 딱 맞지 않는 공룡은: 벨로키랍토르 포인트1 = 팔 깃털 끝, 포인트2 없음(발톱은 외곽선 색) / 트리케라톱스 배 = 목덜미 판 안쪽 #F5B27A(배도 같은 색), 포인트1 = 뿔, 포인트2 = 목덜미 판 테두리 / 브라키오사우루스 포인트1 = 반점, 포인트2 = 코 혹. | `sprite/*Sprite.kt` |
| D-190 | 얼굴 | 눈 = 외곽선 고리 안 3×3 흰자, 오른쪽 아래 2×2 눈동자, 눈동자 오른쪽 위 1칸을 흰 반짝이로(빛은 왼쪽 위지만 앞을 보는 눈빛이 잘 읽힘). 입 = 볼 쪽 끝이 1픽셀 올라간 미소선, 볼터치 2픽셀. 벨로키랍토르 이빨은 미소선 아래 1픽셀 흰색 2개. | `sprite/*Sprite.kt` |
| D-191 | 전설 반짝이 | 브라키오사우루스(전설)의 몸 둘레 반짝이 픽셀(명세 "허용")은 그리지 않았다. 몸에서 떨어진 1픽셀은 고립 픽셀 규칙과 부딪히고, 전설 표시는 카드 테두리의 도는 빛(명세 11-1)이 맡는다. | — |
| D-192 | 접근성 | `DinoImage` 는 `name` 을 받아 설명으로 쓰고, 실루엣이면 이름 대신 "아직 만나지 못한 공룡". name 이 null 이고 실루엣이 아니면 장식용(읽지 않음). 아직 도트가 없는 공룡은 아무것도 그리지 않는다 — 기존 화면은 Step 13 까지 `DinosaurImage`(placeholder)를 그대로 쓴다. | `DinoImage.kt` |
| D-193 | 제작 방법 | 샘플 3종 격자는 도형(타원·캡슐·다각형) → 1픽셀 외곽선·방향 그림자 → 얼굴 찍기 순서의 임시 생성 스크립트로 초안을 만들고 Kotlin 문자열로 옮겼다. 저장소에는 넣지 않는다 → 앞으로는 `*Sprite.kt` 격자를 손으로 고치거나 PNG 시트로 바꾸는 것이 정본이고, 고친 뒤 `DinoSpritesTest` 가 규칙을 지킨다. | `sprite/*Sprite.kt` |
| D-194 | 볼터치 | 사용자 피드백으로 세 공룡 모두 볼터치(2픽셀 #F7A1B5)를 없앴다 → 명세 11-1 "볼에 2픽셀 볼터치" 와 D-190 의 볼터치 부분을 대신한다. 얼굴은 눈 + 미소선만. 팔레트 문자 규칙('K' = #F7A1B5)과 검증의 "볼터치 1색 따로 허용" 은 그대로 둔다(명세 공통 색, 나중에 되돌리기 쉬움). 테스트가 격자에 'K' 가 없는지 지킨다. | `sprite/*Sprite.kt`, `DinoSpritesTest.kt` |

## 12단계 — 공룡 도트 1~12번 (명세 11-3) (2026-11-19)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-195 | 레이어 재사용 | 비슷한 체형끼리 다리·꼬리 레이어를 같이 쓴다(`SharedSpriteLayers.kt`): 가는 두 발 다리(에오랍토르·코엘로피시스·시조새·콤프소그나투스), 튼튼한 두 발 다리(플라테오·헤레라·딜로포·알로), 골판 공룡 네 다리(스테고·켄트로), 목 긴 공룡 기둥 다리(디플로도쿠스·마멘키), 골판 공룡 꼬리 바탕(스테고·켄트로). 격자 문자만 같고 색은 공룡 팔레트가 칠한다. 공룡은 `dx` 로 엉덩이·어깨 위치만 맞춘다(발은 늘 y=59 라 `dy` 0). 변형은 stand / fwd / back / tuck / crouch 5개 × 가까운(메인 색)·먼(그림자 색). 공룡마다 다른 장식은 같은 칸에 한 번 더 얹는다: 스테고 꼬리 끝 가시 4개·켄트로 꼬리 가시 = TAIL 칸에서 꼬리 바탕 다음, 켄트로 어깨 가시 = FRONT_LEG_NEAR 칸에서 앞다리 다음(어깨 옆이라 다리 위). 공유 다리의 윗부분은 그 다리를 쓰는 모든 몸통이 덮는 곳만 외곽선을 생략해서, 몸통이 얇은 공룡에서도 테두리 규칙이 깨지지 않는다(대신 몇몇 공룡은 몸통 안에 허벅지 윤곽선이 1~2픽셀 보인다). | `sprite/SharedSpriteLayers.kt`, `sprite/*Sprite.kt` |
| D-196 | 실루엣 과장 | 실루엣이 헷갈리는 쌍은 자세부터 갈랐다. 스테고 ↔ 켄트로: 스테고 = 등이 높이 솟고 크고 엇갈린 오각 골판 2줄 + 꼬리 끝 가시 4개만 / 켄트로 = 몸을 더 작고 낮게, 앞쪽만 작은 판, 허리부터 꼬리 끝까지 길고 가는 가시가 빗처럼 줄지음, 어깨 가시는 뒤아래로 길게 뻗어 배 아래로 튀어나오게. 디플로도쿠스 ↔ 마멘키(↔ 브라키오): 디플로 = 거의 수평인 목 + 땅 가까이 늘어졌다가 끝이 말리는 채찍 꼬리(꼬리 > 목) / 마멘키 = 오른쪽 위 대각선으로 몸 길이 절반쯤인 목 + 짧은 꼬리 / 브라키오 = 세로로 선 목. 중간 크기 두 발 육식 셋: 헤레라 = 몸을 수평으로 두고 긴 주둥이를 앞으로 / 딜로 = 몸을 세우고 머리를 높이 들어 큰 반원 볏 2개(두 볏 사이 홈이 실루엣에 보이게) / 알로 = 큰 머리 + 눈 위 뿔을 실제보다 크게. 이 6쌍은 일반 기준(IoU 0.75)보다 엄격한 0.70 미만을 테스트로 지킨다(현재 최대 0.66, 스테고 ↔ 켄트로). | `sprite/*Sprite.kt`, `DinoSpritesTest.kt` |
| D-197 | 팔레트 칸 | 명세 색이 메인/배/포인트1/포인트2 칸에 딱 맞지 않는 공룡: 플라테오 = 잎사귀는 몸 색 + 잎맥(포인트1, 등 얼룩 색), 엄지 큰 발톱은 배 색 / 시조새 = 얼굴 #D8CBBE 를 배 칸(가슴도 같은 색), 날개·꼬리 깃털 #3A3A44 를 포인트1, 날개 안 깃털 나눔선은 외곽선, 날개 앞전(팔)은 몸 색 / 딜로 = 볏 #E5533D 를 포인트2 + 배 색 세로 줄무늬, 등 점선 #E89A2C 를 포인트1 / 스테고 = 골판 포인트1, 꼬리 가시 포인트2 / 켄트로 = 판·가시 같은 색 하나라 포인트1 만(포인트2 없음) / 알로 = 줄무늬 포인트1, 눈 위 뿔 포인트2. 손·날개의 발톱은 1픽셀 외곽선 색(D-189 와 같음). | `sprite/*Sprite.kt` |
| D-198 | 성격·자세 | 명세 성격을 IDLE 자세로: 에오랍토르 = 머리를 기울임(갸웃), 코엘로피시스 = 가까운 다리를 든 채 서 있음(공유 tuck 다리를 IDLE 에도 씀), 플라테오 = 잎을 쥔 손을 가슴 앞에, 헤레라 = 편 가슴, 시조새 = IDLE_A 날개 위 ↔ IDLE_B 날개 아래(날갯짓 연습), 콤프소그나투스 = 꼬리를 치켜든 깡충 자세, 딜로 = 머리를 높이 들어 볏 뽐내기, 마멘키 = 머리를 들어 위를 봄, 디플로 = 꼬리 끝이 말림. 콤프소그나투스의 "큰 눈" 은 눈 크기가 공통 규칙(3×3)이라 머리·몸을 작게 그려 상대적으로 크게 보이게 했다. | `sprite/*Sprite.kt` |
| D-199 | 주의 항목 | 자동으로 확인할 수 있는 "주의" 는 테스트로 지킨다: 육식 공룡(이번 6종 + 벨로키랍토르) 이빨 = 미소선 아래 1픽셀 2~3개, 초식 공룡은 이빨 없음(눈 흰자 6픽셀을 뺀 흰 픽셀 수로 셈), 플라테오사우루스 앞발은 모든 포즈에서 바닥줄보다 5픽셀 이상 위(네 발 보행 금지 — 슬라이딩에서도 손은 가슴 앞). 그 밖의 주의(딜로 목 프릴·독 뿜기 없음, 시조새 날개 발톱 3개)는 미리보기 화면에서 눈으로 확인했다. | `DinoSpritesTest.kt` |
| D-200 | 제작 방법 | D-193 과 같은 방식: 임시 생성 스크립트(도형 → 1픽셀 외곽선·아래쪽 그림자 1단계 → 얼굴·무늬 찍기, 판·가시는 하나씩 외곽선)로 초안을 만들어 Kotlin 격자로 옮겼고 스크립트는 저장소에 넣지 않는다. 정본은 `*Sprite.kt`·`SharedSpriteLayers.kt` 격자다. | `sprite/*` |

## 13단계 — 공룡 도트 15~30번 (명세 11-3) (2026-11-19)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-201 | 레이어 재사용 | 새 공유 세트 2개: 굵은 두 발 다리 `HeavyBipedLegs`(티라노·기가노토), 짧고 뭉툭한 네 발 다리 `ShortQuadLegs`(프로토·안킬로·코리아케라톱스, 스피노사우루스는 이 세트의 뒷다리만 두 발 걸음에 씀 — 명세 "짧은 뒷다리"). 기존 세트를 쓰는 공룡이 늘었다: 가는 두 발 + 오비랍토르, 튼튼한 두 발 + 파키·코리아노·파라사우롤로푸스·테리지노·데이노니쿠스, 앞이 짧은 네 발 + 이구아노돈. 비슷한 체형이 없는 두 종만 자기 다리를 쓴다: 갈리미무스(타조 같은 긴 다리, 보폭이 큰 달리기), 아르헨티노사우루스(공유 기둥보다 굵은 다리). 공유 레이어의 "몸통에 묻히는 윗부분" 은 쓰는 공룡 전체가 덮는 곳으로 다시 계산돼, 12단계 공룡 몇몇의 허벅지 윤곽선이 1~2픽셀 달라졌다(D-195 규칙 그대로). | `sprite/SharedSpriteLayers.kt` |
| D-202 | 덧붙이는 레이어 | 부위 칸에 한 번 더 얹는 장식(공룡별): 데이노니쿠스 갈고리 발톱 = HIND_LEG_NEAR 칸 다리 다음(공유 다리 변형마다 발 위치에 맞춘 5개), 이구아노돈 엄지 가시 = FRONT_LEG_NEAR 칸 다리 다음(같은 방식 5개), 오비랍토르 알 2개·스피노 물고기·아르헨티노 발밑 새 = IDLE 에서만 FRONT_LEG_NEAR 칸. 바닥에 놓인 알·새는 발과 함께 y=59 에 닿는다. | `sprite/DeinonychusSprite.kt` 등 |
| D-203 | 팔레트 칸 | 갈리미무스 = 메인 깃털 #F4F1EA, 배 칸 = 다리 #F2A65A(깃털 몸의 배는 메인 색), 포인트1 = 등, 포인트2 = 부리. 명세에 없는 색 2개를 8색 안에서 더했다: 테리지노 잎 #7DBE6A(포인트1), 코리아케라톱스 물방울 #7FC8EA(포인트2). 파라사우롤로푸스 볏의 "흰 줄" 은 배 색(#EEF6FD) — 눈 흰자(W)는 눈 전용이고 이빨 세기와 겹치지 않게. 오비랍토르 볏 = 포인트1, 부리 = 포인트2, 알 = 배 색. 스피노 돛 = 포인트1(아래)·포인트2(위) 2단 + 경계 2줄 체크무늬 디더링(전설 등급 포인트에만 허용, 명세 11-1), 물고기 = 배 색 + 눈동자 1픽셀. 아르헨티노 새 = 외곽선 + 배 색 + 눈동자. 코리아노 코의 흙 = 외곽선 색 점 2개. | `sprite/*Sprite.kt` |
| D-204 | 성격·자세 | 오비랍토르 IDLE = 알 두 개를 날개로 덮고 앉은 자세(알 도둑으로 보이지 않게 알은 늘 품 안). 그만큼 IDLE 이 낮아 슬라이딩은 더 낮게. 티라노 IDLE = 짧은 두 손가락 팔로 인사, 몸은 비늘(그림자 색 점)·깃털 없음. 테리지노 IDLE = 팔을 머리 위로 들어 발톱으로 잎을 걸어 당김(달리기·슬라이딩은 발톱을 아래로 — 휘두르지 않음). 이구아노돈 = 네 발로 서서 가까운 앞발의 엄지 가시를 위로 세운 "엄지 척". 코리아노 = 굵은 앞발을 앞아래로 내민 땅파기. 파키 = 몸을 수평으로 두고 돔 머리를 앞으로. 파라사우롤로푸스 볏에서 나오는 음표는 그리지 않았다(몸에서 떨어진 픽셀, D-191 과 같은 이유). | `sprite/*Sprite.kt` |
| D-205 | 실루엣 점검 | 30종 실루엣 격자(IDLE_A)에서 IoU 0.75 이상이던 쌍을 자세로 갈랐다: 헤레라 ↔ 기가노토 0.81 → 0.72 (기가노토 몸을 두껍게 + 긴 꼬리를 뒤위로 치켜듦), 알로 ↔ 티라노 0.78 → 0.69 (티라노 몸을 세우고 머리를 더 크게, 꼬리는 낮게), 플라테오 ↔ 테리지노 0.77 → 0.73 (테리지노 팔을 머리 위로), 파키 ↔ 파라사우롤로푸스 0.74 → 0.55 (파키 몸 수평). 요청한 쌍: 벨로키랍토르 ↔ 데이노니쿠스 0.61 (데이노는 회색·수평 몸·곧은 꼬리·들린 갈고리 발톱·빨간 깃털 끝), 티라노 ↔ 기가노토 0.46, 프로토 ↔ 코리아케라톱스 0.47 (큰 목덜미 판·통통한 몸 vs 높고 납작한 꼬리·작은 판). 엄격한 0.70 기준 테스트에 이 3쌍 + 프로토 ↔ 트리케라톱스 + 아르헨티노 ↔ 목 긴 공룡 셋을 더했다. 30종 전체 최대 IoU 0.73. | `DinoSpritesTest.kt` |
| D-206 | 테스트 | 등록 목록은 `dinosaurs.json` 순서와 같아야 한다(30종). 이빨 규칙은 json 의 식성으로: 육식 2~3개, 초식 0개, 잡식 0~3개(오비랍토르·갈리미무스는 부리라 0). 주의 항목 테스트 추가: 이구아노돈 엄지 가시 색은 가까운 앞다리 칸에만(머리·코에는 없음), 테리지노 IDLE 발톱 맨 위가 눈보다 위(잎을 향함). | `DinoSpritesTest.kt` |

## 14단계 — 공룡 도트를 앱 전체에 적용 (명세 11절) (2026-11-20)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-207 | 교체 | placeholder(`dino_{id}.xml`)와 `DinosaurImage` 를 지우고 공룡 그림은 모두 `DinoImage` 로 그린다: 도감 그리드·상세, 부화 결과, 미니게임 로비·캐릭터 선택·러닝, 탐험 파견 준비·탐험대 카드, 상점 확률 공개(명세 목록 밖이지만 placeholder 를 쓰던 곳이라 함께). 화면 상태는 리소스 이름(`imageRes`) 대신 `speciesId` 를 들고 다닌다(`DinosaurSpecies.imageRes`·json 은 PNG 시트 이름 규칙으로 남긴다). `DinoImage` 에 `grayscale`(탐험 중 공룡)을 더했다. 도트가 정수 배율로 크게 들어가게 그림 칸 안쪽 여백을 없앴고(스프라이트 칸에 이미 여백이 있다), 작은 칸(탐험대·확률 공개)은 48 → 56dp 로 키웠다(420dpi 에서 2배). 고른 공룡(캐릭터 선택·탐험 준비)과 로비 캐릭터는 숨쉬기 애니메이션. 카드 설명이 이름을 읽는 곳은 그림을 따로 읽지 않는다. D-192 의 "기존 화면은 placeholder" 를 대신한다. | `DinoImage.kt`, `feature/*` |
| D-208 | 러닝 배율 | ~~도트 36픽셀 = 1m(64픽셀 칸 ≈ 1.8m).~~ → D-219 에서 27픽셀 = 1m(칸 ≈ 2.4m). 모든 공룡이 같은 배율이라 실제처럼 큰 공룡은 크고 작은 공룡은 작다(명세 11-1 "같은 64×64 칸"). 예전 고정 상자(0.9×1.2m)보다 공룡이 조금 커져 점프 여유가 줄었지만, 30종 모두 아래 D-212 의 기준을 넘는다. | `GameConfig.Runner.Size` |
| D-209 | 러닝 화면 | 도트를 정수 배율로만 그리려고(흐림·들쭉날쭉 금지) 화면 배율을 "도트 1픽셀 = k×k 화면 픽셀" 로 맞춘다. k = 화면 폭 ÷ ~~360~~ 270(D-219) 의 정수 부분(최소 1) → ~~720·1080·1440px~~ 540·1080·1350px 은 딱 10m, 그 사이 폭은 10m 보다 조금 더(720px 은 13.3m) 보인다(앞을 보는 거리가 10m 보다 줄지 않는다). 대신 기기마다 보이는 길이가 달라서, 화면이 폭을 알려 주면(`ViewSized`) 엔진이 "보이는 땅 끝 + 1m" 밖에서 장애물을 내보낸다(물리·크기는 기기와 상관없이 같다). 땅 줄·공룡 위치·흔들림도 정수 픽셀로 맞춘다. | `RunnerViewport.kt`, `RunnerEngine.kt`, `RunnerDrawing.kt` |
| D-210 | 익룡 높이 | 공룡마다 키가 달라 고정 높이로는 작은 공룡이 그냥 지나가고 큰 공룡은 숙여도 부딪힌다. 그래서 익룡 높이를 플레이 공룡에 맞춘다: 숙인(SLIDE) 히트박스 위와 서 있는(RUN_A·RUN_B 중 낮은 쪽) 히트박스 위의 한가운데에 익룡 히트박스 아래가 온다 → 30종 모두 "서 있으면 부딪히고 숙이면 지나간다" 가 같은 비율의 여유로 성립하고, 화면에서는 익룡이 늘 공룡 머리 높이로 날아온다. 장애물은 인스턴스마다 높이(`Obstacle.bottom`)를 가진다. 공룡이 뛰면 이 높이에서 따라 오르내린다(D-220). | `RunnerCharacter.kt`, `RunnerWorld.kt` |
| D-211 | 달리기 프레임 | RUN_A ↔ RUN_B 는 시작 속도에서 0.12초(명세), 빨라질수록 √(시작 속도 / 지금 속도) 배로 짧아진다(최고 속도 약 0.085초) → 발이 미끄러져 보이지 않으면서 너무 바쁘지 않다. 땅에서 달릴 때만 진행하고(공중·숙임·끝난 뒤 멈춤) 엔진이 고정 스텝으로 세서 화면 주사율과 상관없다. 발걸음 들썩임은 RUN 프레임에 들어 있어 화면에서 따로 흔들지 않는다. | `RunnerEngine.kt` |
| D-212 | 러닝 히트박스 | 공룡 모양 = 지금 그리는 프레임(땅 RUN_A/RUN_B, 공중 JUMP, 숙임 SLIDE)의 불투명 픽셀 영역, 히트박스 = 그 가운데 80%(가로·세로 각각 양쪽 10%씩, 명세 11-2). 영역은 화면이 실제로 그리는 비트맵(PNG 시트가 있으면 그 그림)에서 계산해 캐시한다(`DrawnDinoFrameBounds`) → 그림을 바꾸면 판정도 따라간다. 장애물 히트박스(15% 작게)·코인(공룡 그림 둘레 +0.15m)은 그대로. 도메인은 그림을 모르고 프레임 4개의 픽셀 사각형(`FrameRect`)만 받는다. 공정성은 30종 전부를 테스트로 지킨다: 서면 익룡에 부딪히고 숙이면 지나감(+ 언제 뛰어도 부딪힘, D-220), 나무·운석 점프 타이밍 여유 0.2초 이상(가장 좁은 디플로도쿠스·나무 ~~0.217초~~ → D-219 뒤 0.233초, 장애물이 가장 천천히 오는 시작 속도 기준 — 빨라질수록 넓어진다), 같은 반응 속도의 로봇이 2분 동안 무사고. | `RunnerCharacter.kt`, `DrawnDinoFrameBounds.kt`, `RunnerFairnessTest.kt` |
| D-213 | 카드 테두리 | 등급 테두리는 모서리 한 칸을 깎은 2칸 두께 도트 테두리(한 칸 3dp, 정수 픽셀): 바깥 칸 = 짙은 외곽선, 안쪽 칸 = 위·왼쪽 밝게 / 아래·오른쪽 진하게(스프라이트처럼 빛은 왼쪽 위). 일반 = 초록, 희귀 = 파랑(위·왼쪽)-보라(아래·오른쪽) + 테두리 네 곳에서 차례로 깜빡이는 + 모양 반짝이, 전설 = 금색 + 꼬리 3칸을 단 빛 픽셀이 시계 방향으로 돈다. 움직이는 테두리는 `Modifier.Node` 가 무한 애니메이션 프레임에서 칸이 바뀔 때만 다시 그린다(화면 재구성 없음, UI 테스트를 막지 않음). 미획득·탐험 중은 회색, 고른 카드는 포인트 색 한 색 테두리. 적용: 도감 카드·상세 무대, 부화 결과, 로비 캐릭터, 캐릭터 선택·탐험 준비 카드. 작은 목록(확률 공개·탐험대)은 그대로 둥근 칸. | `PixelFrame.kt`, `Color.kt` |
| D-214 | 우리나라 공룡 리본 | 양 끝을 도트 계단으로 판 빨간 띠 + 흰 글자 "우리나라 공룡"(좁으면 글자를 줄여 한 줄). 획득한 우리나라 공룡의 도감 카드·상세 무대·부화 결과 카드 위쪽에 붙인다. 미획득 카드에는 붙이지 않는다(미획득 힌트는 시대뿐). 리본 글자는 읽지 않고 카드 설명 끝에 "우리나라 공룡이에요" 를 붙인다. | `KoreanRibbon.kt`, `DexCard.kt` |
| D-215 | 부화 공개 연출 | 알 깨짐 → 카드가 튀어나오며 공룡은 실루엣(0.45초 두근두근) → 위에서 아래로 도트 한 줄씩 색이 채워짐(0.5초, 반쯤 칠한 줄 없음, `DinoImage(revealProgress)` 를 그리기 단계에서만 읽음) → 두 번 통통 튐(0.7초, 점점 낮게, 공중에서는 JUMP 프레임, 정수 픽셀 이동) → 숨쉬기. 이름·등급·메시지·NEW·리본은 색이 다 채워진 뒤 나타난다(실루엣일 때 누구인지 미리 보이지 않게). 버튼은 처음부터 누를 수 있다. | `HatchResultDialog.kt` |
| D-216 | 상세 터치 | 공룡을 누르면 0.3초 동안 JUMP 프레임으로 한 번 폴짝(4t(1−t) 곡선, 28dp) + 울음소리, 그 뒤 다시 숨쉬기. 예전의 세 번 튀기·찌그러뜨리기(크기 바꾸기)는 도트 크기를 들쭉날쭉하게 해서 뺐다. 뛰는 0.3초 동안 다시 누르면 무시(울음소리 겹침 방지). 미획득 상세는 실루엣·누를 수 없음, 그림 설명은 명세의 "아직 만나지 못한 공룡"(`cd_dex_silhouette` 문구는 지웠다). 상세 맨 아래에 작은 글씨로 상상 색 안내(명세 11-1, 획득한 공룡만). | `DinosaurStage.kt`, `DexDetailScreen.kt` |
| D-217 | 시트 내보내기 | ~~디버그 "도트 미리보기" 화면의 [스프라이트 시트 PNG 내보내기] 버튼(또는 `--ez export_sheets true`)이 코드 격자 30종을 `dino_{id}.png`(384×64, 6칸, PNG 무손실, 알파 0/255)로 앱 전용 외부 저장소 `files/sprite_sheets/` 에 저장한다 — 저장 권한이 필요 없고 `adb pull` 로 꺼낸다.~~ (내보내기는 D-218 에서 지움) 시트 배치(합치기·자르기)는 순수 Kotlin `DinoSpriteSheet` 하나를 내보내기와 앱의 PNG 읽기가 같이 쓴다 → "내보낸 PNG 를 그대로 넣으면 픽셀까지 같은 그림" 을 단위 테스트로 지킨다. 원본은 코드 격자(이미 넣은 PNG 가 아니라)다. | ~~`debug/DinoSpriteSheetExporter.kt`~~, `DinoSpriteSheet.kt` |

## 14단계 보완 — 도트 미리보기 삭제 (2026-11-20)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-218 | 디버그 화면 | 디버그 전용 "공룡 도트 미리보기" 화면(별도 Activity·런처 아이콘 "도트 미리보기")을 지웠다 → `app/src/debug` 소스 세트 전체(매니페스트·Activity·화면·문구). 내보내기 버튼이 이 화면에만 있어서 시트 PNG 내보내기(`DinoSpriteSheetExporter`, D-217)도 함께 지웠다. 앱의 PNG 시트 읽기(`DinoSpriteSheet`·`DinoSpriteCache`)와 그 단위 테스트는 그대로라 `drawable-nodpi/dino_{id}.png` 를 넣으면 여전히 그 그림을 쓴다. 도트 규칙은 `DinoSpriteValidator`·`DinoSpritesTest` 가 계속 지킨다. | `app/src/debug/*`(삭제), `docs/ASSETS.md` |

## 14단계 보완 — 러닝 공룡 크기·익룡은 숙여서만 (2026-11-20)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-219 | 러닝 배율 | 러닝 공룡을 키웠다: 도트 36 → 27픽셀 = 1m(64픽셀 칸 ≈ 2.4m, 월드에서 1.33배). 화면 배율은 폭 ÷ 270 의 정수 부분이라 1080px 폰은 도트 3배 → 4배로 그리고 보이는 땅은 그대로 10m(장애물·코인의 화면 크기는 같다). 공룡이 길어진 만큼 나무를 넘는 시간이 줄어서 쓰러진 나무를 1.4 × 0.7m → 1.0 × 0.6m 로 줄였다 → 가장 좁은 점프 여유 = 디플로도쿠스·나무 0.233초(예전 0.217초). 크기만으로 "점프하면 익룡에 부딪힘" 을 만들려면 약 3.6배(칸 ≈ 7m)가 필요했다 — 코리아노·안킬로처럼 키는 작고 몸이 긴 공룡은 익룡이 낮게 날아야 해서 점프(1.55m)로 넘을 수 있는데, 그만큼 키우면 긴 공룡은 나무를 넘을 수 없다. 점프를 낮고 둥실하게(중력 ≈7, 체공 0.95초) 바꾸는 방법도 계산했지만 손맛이 너무 바뀌어 D-220 을 골랐다. 아치 코인(1.35·1.85m)은 그대로라 키 큰 공룡은 서서도 아래 코인에 닿지만, 아치는 나무 위에만 있어 어차피 점프하며 먹는다. | `GameConfig.Runner.Size`, `RunnerCharacterTest.kt` |
| D-220 | 익룡 추적 | 익룡은 공룡이 뛰면 따라 오르내린다: 목표 높이 = D-210 의 높이 + 공룡 발 높이, 한 스텝에 최대 12m/s(`PTEROSAUR_FOLLOW_SPEED`) — 점프 속도 9.1m/s 보다 빨라 늦지 않는다 → 30종 모두 어느 순간에 뛰어도 부딪히고 숙여야만 지나간다(테스트: 30종 × 0~1초 사이 120가지 점프 순간). 멀리 있는 익룡도 따라 움직여서 "날 노린다" 가 화면에 보인다(보이는 대로 부딪힌다, D-212). 공중에서 아래로 쓸면(빠른 낙하 12m/s 이상) 익룡이 조금 늦지만 그건 슬라이딩으로 피한 것이다. 그릴 때는 높이도 보간한다(`Obstacle.prevBottom`). | `RunnerEngine.followPlayer`, `RunnerWorld.kt`, `RunnerDrawing.kt`, `RunnerFairnessTest.kt` |

## 15단계 — 공룡별 러닝 능력 (명세 12절, 2026-11-21)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-221 | 능력 데이터·엔진 | `assets/abilities.json` 은 dinosaurs.json 처럼 `{version, abilities: {speciesId: …}}` 로 감싸고, 표 한 줄의 능력 이름·한 줄 설명·"왜 이런 능력일까?"(특징)도 함께 둔다(정적 데이터, 공룡 상식과 같은 취급). 표의 오타 "날쌔 점프"→"날쌘 점프", "움켜쥐 수"→"움켜쥘 수" 로 고쳤다. params 에 없는 값은 `GameConfig.Ability` 기본값. 파서가 형식(1~2개, 중복·액티브 2개 금지, IGNORE_OBSTACLE·BONUS_ITEM 필수값, 쿨타임 ≥ 지속시간)을 검사하고, 30종 빠짐없음·모르는 id 없음·전설 = 액티브 1 + 패시브 1 은 단위 테스트가 dinosaurs.json 과 맞춰 본다. 엔진(`RunnerAbilityEngine`): 쿨타임은 누른 순간부터(판 시작 때 바로 사용 가능), 충돌 순서 = 땅굴 → 돌진 → 부활 무적 → ~~슬라이딩 무적~~(D-281 에서 뺌) → 밟기 → 특정 장애물 → 시간 보호막 → 보호막 개수 → 부활 → 게임 오버(공룡에게 좋은 쪽부터, 보호막·부활은 아낀다). SLOW_TIME 의 "N%" 는 바뀐 게임 속도(브라키오 50% = 절반 속도, 파라사우롤로푸스 60%). 명세에 없던 수치: 활공 낙하 1.2m/s, 보호막 최대 3개, 밟기 튕김 7m/s·여유 0.3m, 특별 아이템 장애물당 20%(그 장애물 뒤 코인 줄 대신), 자석 범위 5m·끌림 14m/s, 전설 HELPER 0.5초(지금 해당 공룡 없음). 알(BONUS_ITEM)은 코인이 아니라 정산 때 골드 +20(`RunnerReward.itemGold`). 코인은 배율 때문에 소수로 쌓고 보이는 수는 버림. REACH = 코인을 먹는 상자를 위로 그림 높이의 N배까지. | `abilities.json`, `AbilityCatalogParser.kt`, `domain/ability/*`, `GameConfig.Ability` |
| D-222 | 러닝 루프 연결 | `RunnerEngine` 은 능력 종류를 모른다: 질문(점프 높이·히트박스·게임 속도·코인 배율·줍는 범위·자석·슬라이딩 시간·경고·아이템)과 충돌 답(`CollisionOutcome`), 버튼 명령(`AbilityAction`: 앞 장애물 쳐 내기·화면 정리·코인)으로만 처리한다. 통과한 장애물은 `PASSED`(다시 안 부딪힘), 부순 장애물은 `KNOCKED`(앞쪽 위로 빙글빙글 날아가 화면 위에서 지움). ~~SLOW_TIME 은 월드 시계(땅·장애물·속도 증가·장애물 배치)만 늦추고 공룡 물리·익룡 따라오기·능력 시간은 실제 시간 → 장애물 간격(거리)이 그대로다.~~ (D-231: 판 전체 슬로 모션으로 바뀜) 화면 정리로 사라진 장애물 자리에는 코인이 생긴다. "화면 안" 에는 막 나타나는 중인 장애물(화면 오른쪽 밖 1m 안)도 넣고, 앞 장애물 쳐 내기는 쳐 낼 것이 없을 때 누르면 다음 장애물이 나타나는 순간 쳐 낸다(에뮬레이터에서 첫 운석이 보이기 직전에 눌렀더니 아무것도 없어 쿨타임만 쓰이던 것을 고침 — 아이에게는 고장으로 보인다). 활공은 [점프] 버튼을 누르고 있는 동안(뗌 이벤트 추가). 연출 시각은 실제 시간(`realSeconds`), 0.7초 뒤 지운다. 능력별 그림 고르기는 `RunnerAbilityDrawing.kt` 한 곳에만 있다. | `RunnerEngine.kt`, `RunnerWorld.kt`, `RunnerAbilityDrawing.kt` |
| D-223 | 디버그 메뉴 | 디버그 빌드에만 설정 화면 맨 아래 [디버그 메뉴] → "공룡 러닝 능력 시험": 30종 중 아무 공룡이나 눌러(보유하지 않아도) 그 공룡으로 러닝 게임을 연다. `RunnerRoute(debugSpeciesId)` 경로 인자로 넘기고 ViewModel 이 SavedStateHandle 에서 읽는다(고른 플레이 캐릭터는 바꾸지 않음, 보상은 그대로 받음). 코드·문구는 `src/debug`, 같은 이름의 빈 구현은 `src/release` → 릴리스 앱에는 디버그 메뉴가 없다(D-188 과 같은 이유). | `app/src/debug/*`, `app/src/release/*`, `RunnerScreen.kt`, `SettingsScreen.kt`, `DinoNavHost.kt` |
| D-224 | 능력 버튼·아이콘 | ~~능력 칸은 [점프] [슬라이딩] 줄의 오른쪽 끝(땅 아래 흙 부분) → 하늘의 장애물을 가리지 않고,~~ (위치·크기는 D-225 로 바뀜) 버튼마다 터치를 따로 받아(능력 버튼은 터치를 소비) 점프와 섞이지 않는다. ~~버튼 지름 84dp,~~ 쿨타임 둘레는 그리기 단계에서만 읽고(프레임마다 재구성 없음), 켜져 있는 동안은 남은 시간만큼 줄어드는 둘레. 다 차면 한 번 커졌다 돌아오며 흰 빛 + ability_ready. 시작 전에는 능력 버튼이 시작 버튼 역할을 하지 않는다. 패시브만 있으면 작은 아이콘 칸, 전설은 버튼 왼쪽 위에 패시브 아이콘. 보호막·부활은 왼쪽 위 상단 표시 아래 아이콘 개수. 능력 아이콘은 12×12 코드 격자 도트(그림 파일 없음, 나중에 캐릭터 선택·도감도 같은 그림). | `RunnerAbilityControls.kt`, `RunnerControls.kt`, `RunnerHud.kt`, `AbilityIcon.kt` |

## 15단계 보완 — 능력 버튼 위치·크기 (2026-11-21)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-225 | 능력 버튼 위치 | 사용자 요청: 능력 칸을 [점프] [슬라이딩] 줄에서 빼서 가로는 화면 오른쪽 끝(16dp 여백), 세로는 화면 가운데에 둔다. [점프] [슬라이딩] 버튼은 능력 버튼을 만들기 전 자리·간격(가운데 32dp)으로 되돌렸다(활공용 [점프] 뗌 알림만 남김). ~~능력 버튼은 1.5배(지름 84 → 126dp, 둘레 6 → 9dp, 아이콘 36 → 54dp, 글자 labelMedium → titleMedium, 전설의 패시브 모서리 아이콘 30 → 45dp).~~ (크기는 D-226 에서 되돌림) 패시브만 있는 공룡의 작은 아이콘도 같은 자리. 능력 칸은 시작 안내·카운트다운·팝업보다 먼저 그려서 그 아래에 깔린다(시작 전에는 어차피 누를 수 없다). 게임 화면은 터치를 받지 않으므로 하늘 위에 놓여도 점프와 섞이지 않는다. | `RunnerScreen.kt`, `RunnerControls.kt`, `RunnerAbilityControls.kt` |
| D-226 | 능력 버튼 크기 | 사용자 요청: 능력 버튼 크기를 1.5배 키우기 전으로 되돌린다(지름 84dp, 둘레 6dp, 아이콘 36dp, 글자 labelMedium, 전설의 패시브 모서리 아이콘 30dp). 위치(오른쪽 끝·세로 가운데, D-225)는 그대로. | `RunnerAbilityControls.kt` |

## 16단계 — 운석 보너스·능력 표시·안내·밸런스 시뮬레이터 (명세 12절 나머지, 2026-11-21)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-227 | 운석 보너스 | `MeteorBonusCalculator`(한 판 = 하나, 탭 수·BITE 누적을 기억)가 탭 피해·제한 시간·자동 탭 간격·성공 골드를 답하고 `MeteorGame` 은 그것만 쓴다. BITE 소수점은 "피해 × 퍼센트" 정수로 쌓아 100 이 모일 때마다 1(1.5배 → 1,2,1,2). POWER 는 사람 탭·자동 탭을 함께 세어 5번째마다. HELPER 자동 탭은 플레이 시간이 1초 배수를 지날 때 `advance` 안에서 두드리고(10회/초 제한과 별개), 제한 시간이 끝나는 바로 그 순간의 자동 탭은 세지 않으며, 자동 탭으로 부수면 부순 시각 = 그 자동 탭. 전설 HELPER(0.5초)는 명세에 없어 정했다(지금 해당 공룡 없음). 실패 보상 30 은 그대로, 성공 골드만 `MeteorRunResult.rewardBonusPercent` 로 늘린다. 화면: HUD 아래 "공룡 + 보너스 한 줄", 시작 안내의 "N초 안에 M번" 은 보너스를 반영(TIME 18초, POWER 40번, BITE 80번), HELPER 는 운석 왼쪽 아래 공룡이 1초마다 JUMP 프레임으로 폴짝 + 운석 아래쪽이 맞는다. 결과 팝업의 실패 안내도 이 판의 시간·성공 골드. 공룡 정보가 첫 탭보다 늦게 오면 시작 전 판을 새로 만든다. 디버그 메뉴 공룡마다 [러닝] [운석] 버튼 — 운석도 `MeteorRoute(debugSpeciesId)` 로 보유하지 않은 공룡을 시험한다(D-223 과 같은 방식). | `domain/ability/MeteorBonusCalculator.kt`, `MeteorGame.kt`, `MeteorViewModel.kt`, `MeteorCompanion.kt`, `MeteorResultDialog.kt` |
| D-228 | 능력 보여 주기 | 캐릭터 선택 카드 아래에 능력 아이콘(전설 2개) + 이름 + 한 줄 설명 + "운석 부수기: …" 작은 줄. 글자가 아이가 읽을 크기로 들어가도록 그리드를 3열 → 2열로. 도감 상세에는 생태·상식 다음에 "미니게임 능력" 칸(아이콘·이름·설명, 운석 부수기 보너스, "왜 이런 능력일까?"). 미획득은 "???" + "부화시키면 어떤 능력인지 알 수 있어요!" — 상태에도 능력 정보를 싣지 않는다. 보너스 문구는 계산기 값에서 만들어(`meteorBonusText`) 전설 강화 수치가 그대로 보인다. 능력 정보를 못 읽어도 캐릭터 선택·도감은 그대로 쓴다(칸만 빠짐). | `AbilitySummary.kt`, `AbilityTexts.kt`, `CharacterSelectScreen.kt`, `DexAbilityCard.kt` |
| D-229 | 능력 안내 말풍선 | 공룡별로 처음 그 공룡으로 러닝을 할 때만, 시작 전 안내 패널 맨 위에 "공룡 + 꼬리 달린 말풍선(능력 아이콘·이름·설명)". 본 기록은 DataStore(설정 파일)의 문자열 집합 `seen_ability_tips` — 보기만 하고 나가면 다음에 또 나오고, 그 상태로 [점프]/[슬라이딩]으로 시작해야 "봤다" 로 남는다. 진행 기록이 아니라 기기의 안내 기억이라 로그아웃해도 지우지 않는다. 디버그 메뉴로 시작해도 같은 규칙. | `SettingsDataStore.kt`, `AbilityTipRepository.kt`, `RunnerAbilityTip.kt`, `RunnerViewModel.kt` |
| D-230 | 밸런스 시뮬레이터 | 순수 Kotlin `RunnerBalanceSimulator`: 공룡마다 16판, 판 i 는 30종 모두 같은 시드(장애물 순서·코인·실수 순간이 같음), 최대 180초, 골드는 실제 정산 규칙(부화 망치 제외). 아이 모델(`GameConfig.Ability.Simulation`): 장애물마다 "실수할까?" 를 뽑고 확률은 속도에 따라 4% → 40%, 실수하면 반반으로 일찍(0~0.4초)·늦게(0.05~0.45초, 실제 시간) 누른다. 익룡은 늦는 실수만. 실수한 장애물 위로 떨어지면 한 번 더 누른다(2단 점프만 효과). 점프는 톡(활공 안 씀), 액티브는 준비되면 바로. 결과 표는 디버그 메뉴 [시뮬레이터 돌리기](백그라운드)와 단위 테스트(`build/reports/balance/runner-balance.md` 에 저장, 비율 ≤ 2 검사)가 같이 쓴다. | `domain/logic/runner/sim/RunnerBalanceSimulator.kt`, `RunnerBalanceSimulationTest.kt`, `app/src/debug/.../DebugMenu.kt` |
| D-231 | 밸런스 조정 | 시뮬레이터가 찾은 문제와 조정(같은 시드 기준). ① 버그: SLOW_TIME 이 월드만 늦춰서 점프가 덮는 땅이 반으로 줄어 긴 공룡이 나무를 못 넘었다(브라키오 꼴찌) → 판 전체 슬로 모션으로 바꿈(공룡 물리·익룡·자석도 느리게, 능력 시간·연출만 실제 초), D-222 대체. ② 조정 전 1위 플라테오사우루스 370 ÷ 30위 프로토케라톱스 119 = 3.12배 → `MAX_SHIELDS` 3 → 2, `BONUS_ITEM_CHANCE_PERCENT` 20 → 10, `DIG_TREASURE_COINS` 10 → 5(명세 기본값에서 바꿈), 초반 20초 장애물 뒤 코인 줄 100% · 5~6개(`EASY_COIN_ROW_*`, 보통 구간은 50% · 3~5개 그대로). 조정 뒤 1위 안킬로사우루스 365.9 ÷ 30위 프로토케라톱스 209.3 = **1.75배**. 다른 시드 1·777·4242 에서는 1.99·2.02·1.73배(안킬로사우루스가 늘 1위 — 표의 보호막 2개는 바꾸지 않았다). 영향: 짧게 끝난 판의 골드가 약 120 → 210 으로 늘었다(일반 알 500골드까지 약 4판 → 2.5판). 수치는 표(abilities.json)는 건드리지 않고 GameConfig 만 바꿨다. | `GameConfig.Ability.Runner`, `GameConfig.Runner.Spawn`, `RunnerSpawner.kt`, `RunnerEngine.kt` |

## 17단계 — 오늘의 퀴즈·일일 미션·러닝 기록 달성 (명세 13절 FN-ECON-001·002·003, 2026-11-22)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-232 | 하루의 기준 | 하루 = `Clock.zoneId()` 시간대의 자정 ~ 다음 자정. 날짜 키는 ISO 글자("2026-11-22", 글자 순서 = 날짜 순서). `GameDay.observeToday` 는 "자정까지 남은 시간"과 `GameConfig.Daily.DATE_CHECK_INTERVAL_MILLIS`(30초) 중 짧은 쪽을 기다렸다 다시 보고 날짜가 바뀔 때만 내보낸다 → 앱을 켜 둔 채 자정이 지나도, 기기 날짜를 손으로 넘겨도(자정 대기는 기기가 켜진 시간 기준이라) 30초 안에 퀴즈·미션이 바뀐다. 날짜 시드 난수는 `kotlin.random.Random(seed)` 대신 직접 둔 SplitMix64(`DailyRandom`) — Kotlin 버전이 바뀌어도(앱 업데이트 날) 같은 날 같은 문제·미션. 퀴즈·미션은 서로 다른 소금(salt)을 쓴다. | `core/time/GameDay.kt` |
| D-233 | 퀴즈 출제 | 문제는 저장하지 않고(QuizDayEntity = 푼 기록만) 날짜 시드로 다시 만든다. 그래서 "보유" 는 오늘 자정 전에 처음 얻은 공룡 + 시작 공룡(벨로키랍토르) — 낮에 부화해도 그날 문제가 바뀌지 않는다. 문제마다 70% 보유 공룡(유형·공룡 모두 아직 안 낸 것부터), 아니면 미획득 공룡의 "시대 맞히기". 공룡 이름 보기(실루엣·크기·능력)는 보유 공룡끼리만 만든다(미획득 그림이 보기로 새지 않게) → 보유가 1마리면 시대·식성·지역만 나온다. 보기: 시대·식성 3개 전부(시대 순), 크기 2개, 이름·지역 3개까지(5세 아이 배려, 명세 2~4개 안). 크기는 범위값의 중간값, "이상" 은 하한, 2m 미만 차이는 내지 않는다. 지역은 region 의 첫 나라가 정답, 오답 나라는 그 공룡이 발견된 나라가 아니다. "대한민국" 은 화면에서 "우리나라". 능력 퀴즈는 설명이 같은 공룡끼리 보기로 내지 않는다. 오답 때 상식 한 줄은 보유 공룡만(미획득은 "부화시키면 더 알 수 있어요" — 도감처럼 비밀), 틀린 보기는 빨강·X 없이 부드러운 색. 말끝(이에요/예요)은 마지막 한글의 받침으로 고른다(`hasFinalConsonant`). 문제 글은 "○○ 공룡은 …" 으로 써서 조사(은/는)를 고정했다. 실루엣 퀴즈는 보기에 컬러 그림 + 이름(그림자 짝 맞추기). | `domain/quiz/QuizGenerator.kt`, `feature/quiz/`, `core/designsystem/KoreanText.kt` |
| D-234 | 미션 집계 | `GameEventBus`(앱 하나, SharedFlow, 보내는 쪽은 기다리지 않음)를 `MissionEventCollector` 가 앱 시작 때(UNDISPATCHED) 듣고 `RecordGameEventUseCase` → `MissionProgressTracker`(순수) 로 한 트랜잭션에 반영한다. 기능 코드는 이벤트만 보낸다: 부화(HatchEggUseCase), 러닝·운석 정산, 퀴즈 답(처음 푼 답만), 탐험 출발, 도감 상세 ViewModel 생성, 러닝 능력 버튼(ABILITY_USE). 알 두드리기는 탭마다 보내지 않고 300ms 디바운스 저장·화면 멈춤·부화 때 아이가 직접 두드린 수만 모아 보낸다(자동 망치·물약 제외, 탭마다 DB 쓰기 금지). 러닝 거리·코인은 오늘 여러 판을 더한다(실제 거리). 진행은 목표에서 멈추고 받은 미션은 바뀌지 않는다. 미션은 그날 처음 볼 때 3개를 골라 저장(DailyMissionEntity 에 목표도 함께) → 그 뒤에 공룡이 늘어도 그날 미션은 그대로. 지금 할 수 없는 미션(액티브 능력 공룡 없음 → 능력 미션, 공룡 2마리 미만 → 탐험 미션)은 고르지 않는다. 지난 날 미션·보너스·퀴즈 기록은 그날 처음 쓸 때 지운다(못 한 미션은 조용히 사라짐). 받기는 "다 했고 안 받았을 때만" 조건부 UPDATE + 지급을 한 트랜잭션에 → 연타·두 화면에서도 한 번. 보너스는 3개를 모두 받은 뒤 한 번. | `domain/mission/`, `domain/usecase/DailyMissionUseCases.kt` |
| D-235 | 저장·클라우드 | Room 3: quiz_day(날짜+문제 번호 키), daily_mission(날짜+slot 키), daily_bonus(날짜 키), milestone(단계 id 키) 표만 더해 자동 마이그레이션 2 → 3(스키마 `app/schemas/.../3.json`). SaveSnapshot `schemaVersion` 1 → 2 로 올리고 네 목록을 더했다(1 은 빈 목록으로 읽음; 이전 앱은 2 를 "새 형식" 으로 거절해 새 기록을 지우지 않는다). 로그아웃 초기화·기록 바꾸기도 새 표를 함께 지운다. 업로드 신호(LocalChangeSource)에 quiz_day·daily_bonus·milestone 을 더하고 daily_mission 은 뺐다(탭 진행만 바뀌어도 올리지 않게 — 미션을 받으면 지갑이 바뀌어 함께 올라간다). 병합의 "진행 기록 있음" 에 퀴즈를 풀었거나 미션 보상·기록 달성을 받은 경우를 더했다. 새 다이아는 모두 무료 다이아다(지갑은 아직 다이아 한 칸, FN-SHOP-004 에서 나눈다). | `DinoDatabase.kt`, `SaveSnapshotDao.kt`, `SaveSnapshot.kt`, `LocalChangeSource.kt`, `SaveMergeRules.kt` |
| D-236 | 기록 달성 | 러닝 정산 트랜잭션 안에서 판정·지급(실패하면 함께 되돌림). 판정 거리 = max(이번 판 실제 거리, 지금까지 최고 기록) — 최고 기록도 한 번의 러닝에서 실제로 달린 거리라 명세와 같고, 보상이 생기기 전에 이미 500m 를 넘었던 아이는 다음 판에서 받는다. DISTANCE_BONUS 배율은 쓰지 않는다. 한 번에 넘은 단계는 모두, 단계마다 저장 행 하나라 한 번만. 결과 팝업에 "기록 달성!" 칸(살짝 튀어 오름) + jingle_milestone. 로비 막대 = 최고 기록 ÷ 다음 목표, 문구 "다음 목표: 1,000m (다이아 20개)", 다 받으면 "모든 기록을 달성했어요!". | `SettleRunnerGameUseCase.kt`, `RunMilestoneRules.kt`, `RunnerResultDialog.kt`, `MiniGameLobbyScreen.kt` |
| D-237 | 화면 | 상단 바: 설정 왼쪽에 미션(체크리스트) 아이콘, 받을 보상이 있으면 작은 빨간 점만(숫자·깜빡임 없음). 미션 화면: 미션 카드 3장(아이콘·진행 막대·"1 / 3"·다이아 3·[받기]) + 모두 받기 보너스 카드 + [오늘의 퀴즈 풀러 가기]. 재촉 표현 없음 — 안내는 "내일은 새 미션이 와요" 뿐. 받으면 다이아 아이콘 + "+3" 이 받은 칸에서 둥글게 날아 화면 오른쪽 위 다이아 보유량으로 간다(미션 화면은 탭 밖이라 공통 재화바 대신 다이아 칩을 둔다). 도감: 제목 줄 아래 넓은 [오늘의 퀴즈] 버튼(남은 문제 수 빨간 뱃지, 다 풀면 연한 버튼). 퀴즈 화면은 답하면 결과·[다음 문제] 까지 자동으로 내리고, 다음 문제는 맨 위부터. 효과음 키 quiz_correct·quiz_wrong·reward_claim·jingle_milestone(파일이 없으면 조용히 넘어감). 퀴즈 전용 BGM(bgm_quiz)·mission_done 소리는 14절 사운드 단계에서. | `DinoTopBar.kt`, `feature/mission/`, `feature/quiz/`, `DexQuizButton.kt`, `SoundManager.kt` |

## 18단계 — 유료 다이아 (명세 13절 FN-SHOP-004 · 9절 결제 규칙, 2026-11-22)

> 19단계(D-242~D-244)에서 유료 다이아를 모두 없앴다. D-238·D-239 와 D-240 의 결제 부분은 기록으로만 남긴다.

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-238 | 결제 구조 | Play Billing Library 9.1.0(billing-ktx). `BillingRepository` 경계 뒤에 실제(`PlayBillingRepository`)·가짜(`FakeBillingRepository`)를 둔다. 결제 알림은 화면이 아니라 앱 하나의 `PaidDiamondCoordinator`(앱 시작 때 start)가 받아 `ProcessPurchasesUseCase` 로 처리한다 → 결제 도중 상점을 떠나도 다이아를 준다. 처리 순서: 검증(`PurchaseVerifier`) → 한 트랜잭션(구매 기록 GRANTED + 유료 다이아 지급) → consume → CONSUMED. purchaseToken 이 키라 "처음 보는 구매·보류였던 구매" 일 때만 지급(같은 토큰이 두 번 와도 1번). 소비 전에 앱이 꺼지면 다음 실행의 복구(queryPurchasesAsync)가 다시 가져오고, 이미 GRANTED 라 소비만 한다. 보류(PENDING)는 기록만 하고(상점에 "결제를 확인하고 있어요" 줄) 승인 알림 때 지급, 복구 조회에 없는 보류 기록은 지운다(거절·취소). 검증 실패·지금은 확인 불가는 기록·소비하지 않는다(Play 가 3일 뒤 자동 환불, 다음 복구 때 다시 확인). 처리는 `@Singleton` + Mutex 로 한 건씩. 연결·호출은 15초 시간 제한(`BILLING_TIMEOUT_MILLIS`). 결제 화면은 `CurrentActivityHolder`(ActivityLifecycleCallbacks, 약한 참조)의 Activity 위에. 검증은 지금 앱 안(`LocalPurchaseVerifier`: 결제 완료·우리 상품 1개·수량 1·토큰 있음·라이선스 키가 있으면 SHA1withRSA 서명) — 서버 검증으로 바꿀 때 `DataModule` 한 줄. 라이선스 키는 local.properties `play.licenseKey` → BuildConfig(저장소에 넣지 않음, 없으면 서명 검사 생략). 지급 직후 로그인 사용자는 디바운스 없이 바로 업로드(`CloudSaveRequester`). 디버그 빌드는 디버그 메뉴 스위치로 가짜 결제(성공·보류·취소·실패·불가, 보류 승인, 지급 전 종료 복구)를 쓸 수 있고 기본은 진짜, 릴리스 빌드는 늘 진짜(src/debug·src/release 의 `BillingBindingModule`). 가짜 가격엔 "(시험)". | `data/billing/`, `domain/billing/PaidDiamondCoordinator.kt`, `domain/usecase/PaidDiamondUseCases.kt`, `src/debug/.../DebugBilling.kt` |
| D-239 | 무료·유료 다이아 | Room 4: `wallet.diamond` → `freeDiamond` 로 이름만 바꾸고(자동 마이그레이션 + `@RenameColumn`, 그때까지의 다이아는 모두 게임에서 받은 무료 다이아 → 합계 그대로) `paidDiamond`(기본 0)과 `purchase` 표(토큰 키, PENDING/GRANTED/CONSUMED)를 더했다. 도메인 `Wallet(gold, freeDiamond, paidDiamond)`, 화면은 합계 `diamond` 만. 보상·퀴즈·미션 다이아는 `earn` → 무료, 결제 다이아는 `earnPaidDiamond` → 유료. 차감은 무료부터(`DiamondSpending`, DAO 는 같은 규칙의 조건부 UPDATE 한 문장: SET 식은 바꾸기 전 값으로 계산). SaveSnapshot 3: 지갑을 freeDiamond·paidDiamond 로 나누고 구매 기록을 담는다. 버전 1·2 의 `wallet.diamond` 는 `@JsonNames` 로 freeDiamond 로 읽는다(합계 유지). 업로드 신호에 purchase 표 추가, 병합의 "진행 기록 있음" 에 구매 기록 추가. `firestore.rules` 는 지갑의 두 모양(형식 3 의 freeDiamond·paidDiamond, 형식 1·2 의 diamond)을 모두 받는다 → 다시 게시해야 한다(BILLING_SETUP 1-4). | `WalletEntity.kt`, `WalletDao.kt`, `PurchaseEntity.kt`, `DinoDatabase.kt`, `domain/model/Wallet.kt`, `SaveSnapshot.kt` |
| D-240 | 화면·정책 | 결제 버튼은 상점 맨 아래 "다이아" 칸에만(알·아이템을 먼저 보게). 칸 맨 위 "다이아는 진짜 돈으로 사는 물건이에요. 꼭 어른과 함께 사요." + "퀴즈와 미션에서도 매일 받을 수 있어요". 상품은 Play 가격 글자 그대로, Play 에 없는 상품은 빼고, 결제를 못 쓰면 안내 + [다시 불러오기](가격을 지어내지 않음). 확인 팝업: 다이아 수·가격을 크게, "진짜 돈으로 사는 거예요. 꼭 어른에게 먼저 물어봐요", 게스트면 "로그인하지 않으면 앱을 지울 때 다이아가 사라질 수 있어요", 버튼 [어른과 함께 사기] [안 살래요]. 완료·보류·취소·실패 팝업은 아이가 이해하는 말 + "다이아는 그대로예요". 다이아 부족 팝업은 결제 대신 [미션 보러 가기](무료 수급처), 골드 부족은 그대로 [미니게임 하러 가기]. 다른 화면에는 결제 진입점이 없다(문자열·코드 검색으로 확인). 알 상자 카드에도 "일반 공룡 14종 중 하나 · 한 마리마다 7.14%" 를 바로 보여 준다(공룡별 목록은 기존 [나올 수 있는 공룡 보기]). 설정 5.3 앱 정보: 버전 · 개인정보처리방침 · 결제·환불 안내(어른이 읽어 주세요). 문의·약관·방침 주소는 출시 전에 넣을 자리이고, 아이가 누르면 밖으로 나가는 링크는 두지 않는다(글자만). 효과음 키 purchase_ok. | `feature/shop/`, `DiamondSection.kt`, `ShopDialogs.kt`, `EggBoxCard.kt`, `AppInfoSection.kt`, `docs/BILLING_SETUP.md` |
| D-241 | 테스트 보완 | 17단계 2→3 마이그레이션 연결 테스트의 SQL 따옴표가 빠져 있던 것(셸 편집 중 사라짐)을 고치고 기기에서 1→2→3→4 마이그레이션 테스트를 모두 돌렸다. | `DinoDatabaseMigrationTest.kt` |

## 19단계 — 유료 다이아 없애기 (FN-SHOP-004 · 명세 9절 "유료 결제 없음", 2026-11-23)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-242 | 저장·클라우드 | 18단계 결제 코드(Play Billing 의존성, `data/billing/`, `PaidDiamondCoordinator`, 구매 기록, 무료·유료 다이아 나누기, 디버그 가짜 결제, BuildConfig 라이선스 키, `BILLING_SETUP.md`)를 모두 지웠다. 지갑은 다시 다이아 한 칸(`Wallet(gold, diamond)`). Room 은 4 로 되돌리지 않고 5 로 올렸다(4 를 깐 기기가 있을 수 있음): 5 는 3 과 모양이 같고, 4 → 5 는 손으로 쓴 마이그레이션으로 `diamond = freeDiamond + paidDiamond`(합계 유지 — 아이가 보던 숫자가 그대로) 후 `purchase` 표를 지운다. 3 → 5 는 할 일 없는 마이그레이션으로 4 를 건너뛴다. 4.json 은 연결 테스트용으로 남긴다. SaveSnapshot 은 4 로 올렸다: 버전 3(두 칸 지갑) 문서를 합계 한 칸으로 읽고 purchases 는 버린다. `firestore.rules` 는 다시 `wallet.diamond` 만 확인한다(18단계 규칙을 게시했더라도 diamond 모양을 받으므로 다시 게시하지 않아도 저장된다). | `DatabaseMigrations.kt`, `DinoDatabase.kt`, `DatabaseModule.kt`, `SaveSnapshot.kt`, `firestore.rules` |
| D-243 | 화면 | 상점의 "다이아" 칸·결제 팝업·결제 효과음(purchase_ok) 을 지웠다. 결제와 상관없는 18단계 화면 변경은 남긴다: 다이아 부족 팝업의 [미션 보러 가기](문구 "오늘의 퀴즈와 미션에서 다이아를 모아 보세요!"), 알 상자 카드의 "공룡 N종 중 하나 · 한 마리마다 X%". | `ShopScreen.kt`, `ShopDialogs.kt`, `EggBoxCard.kt`, `DinoNavHost.kt` |
| D-244 | 설정 | 5.3 앱 정보는 명세대로 버전 · 개인정보처리방침만 남기고 결제·환불 안내와 문의·약관 줄을 지웠다. 버전 표시에 쓰는 `buildConfig = true` 는 유지. | `AppInfoSection.kt`, `SettingsScreen.kt`, `app/build.gradle.kts` |

## 20단계 — 사운드 직접 만들기 (명세 14절 [14-7], 2026-11-23)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-245 | 도구 | Python 3.12 를 winget 으로 사용자 계정에만 설치하고 `tools/soundgen/.venv` 가상환경에 requirements.txt(numpy·scipy·soundfile·pyloudnorm·pytest, 버전 고정)를 깔았다(Kotlin JVM 대체안은 쓰지 않음). `.venv`·캐시는 git 에 넣지 않는다. 키마다 시드 = `zlib.crc32(키)`(레시피 `seed` 로 바꿀 수 있음). libsndfile 이 OGG 스트림 일련번호를 실행마다 무작위로 정해 같은 소리도 바이트가 달라지므로, 쓴 뒤 일련번호를 고정 값("DINO")으로 바꾸고 페이지 CRC 를 다시 계산한다 → 다시 만들어도 바이트까지 같고, 같으면 파일을 건드리지 않는다. 사각파·톱니파는 polyBLEP 로 모서리를 다듬어 쇳소리(앨리어싱)를 줄였다. 파형·스펙트로그램 PNG(명세 "가능하면")는 matplotlib 의존성을 늘리지 않으려고 도구에 넣지 않았다. | `tools/soundgen/render.py`, `oggio.py`, `synth/osc.py`, `requirements.txt`, `.gitignore` |
| D-246 | 키 목록 | 명세 14절 키 목록·쓰이는 곳·허용 길이를 `catalog.py` 한 곳에 두고, 레시피 키와 하나라도 다르면 build·pytest 가 실패한다. 앱 `SoundManager.kt` 는 아직 옛 이름(tap·crack·hatch·coin·jump·fail·smash·bgm_game)을 쓰므로 지금은 경고만 내고 SoundKey 단계에서 14절 키로 바꾼다(그때까지 이 옛 이름들은 파일이 없어 조용히 넘어간다). 소리는 이름(getIdentifier)으로 찾으므로 `keep.xml` 을 `@raw/*` 로 넓혀 릴리스 리소스 축소에서 지워지지 않게 했다. BGM 4곡은 다음 단계라 목록에 "예정"으로만 둔다(파일이 없어도 실패 아님). | `tools/soundgen/catalog.py`, `build.py`, `app/src/main/res/raw/keep.xml`, `docs/ASSETS.md` |
| D-247 | 크기·귀 보호 | 마무리 순서: DC 제거 → 40Hz 고역 통과 → 9kHz 저역 통과(4차) → 5ms 페이드 → 목표 크기 → 최고점 -3.8dBFS 넘으면 줄임(찌그러뜨리지 않음, OGG 로 바꾼 뒤 -3dBFS 아래 여유) → 페이드. 크기는 "들리는 부분의 K 가중 평균"(BS.1770 K 가중 + 10ms 조각 중 최대보다 20dB 이상 작은 조각 제외)으로 잰다 — 0.4초보다 짧은 효과음도 같은 잣대로 재려고 LUFS(0.4초 블록) 대신 썼다. 목표 -21dB, 명세가 "작게" 라고 한 소리만 `level_db` 로 낮춤(run_land -6, helper_tap -4, item_auto_hammer -3, timer_tick -2). 검사: 6kHz 위 에너지 5% 넘으면 경고·15% 넘으면 실패(지금 모두 1.2% 이하). | `synth/master.py`, `check.py` |
| D-248 | 울음소리 | 기본 음높이 = 420 × 몸길이(m)^-0.35 (0.5m ≈ 535Hz · 30m ≈ 128Hz) × 그룹 배율(chirp 1.7 · raptor 1.2 · honk 1.0 · grunt 0.9 · big 0.8 · hum 0.75, hum 은 최저 95Hz) × 공룡별 `pitch_mul`. 원천(사각·톱니·사인 + 숨소리 노이즈) → 모음 포먼트 3개(공명 필터, 몸 크기에 맞게 `formant_shift`) → 원천 12% 섞기(폰 스피커에서 낮은 울음도 배음으로 들리게) → 음절 엔벨로프(마지막 음절 릴리즈 1.8배 = 끝이 늘 둥글게). 같은 그룹 공룡은 음높이·음절 수·모음·음 계단·모양 중 여럿을 다르게 하고, 같은 조합이 없는지 테스트한다. 전설 5종은 1.2~1.5초 + 옥타브나 5도 위 두 번째 음(0.4~0.5, 살짝 어긋나게). 앱의 "roar 실패 시 voice_* 를 공룡별 피치로" 데이터는 SoundKey 단계에서 넣는다. | `recipes/roars.toml`, `synth/voice.py`, `render.py` |
| D-249 | 징글 | 9곡 모두 새로 작곡, 다장조·5음 음계 위주, 4채널(sq1 사각파 50% 멜로디 · sq2 25% 화음 · tri 베이스 · noise 작은 드럼, 각 채널 저역 통과 3~4.2kHz). 등급별 길이: 일반 1.48초(상승 하나) → 희귀 2.35초(화음·작은 드럼) → 전설 3.95초(작은 북 굴리기 + 팡파르 + 비브라토). jingle_result_try 는 단조 대신 장조로 "레" 에서 물음표처럼 멈춘다. 채널마다 박 수가 같은지 테스트한다(일반 부화 징글의 베이스·화음이 반 박 길던 것을 이 테스트로 찾아 고쳤다). 악보 형식은 order/patterns 도 읽을 수 있게 해 두어 BGM 단계에서 그대로 쓴다. | `songs/*.toml`, `synth/sequencer.py`, `tests/test_parts.py` |
| D-250 | 문서 | `docs/SOUND_LIST.md` 와 `docs/sound_preview.html` 은 build·check 가 늘 다시 만든다(시각을 적지 않아 내용이 같으면 바뀌지 않음). 검토 상태·변경 기록은 사람이 `tools/soundgen/review.toml` 에 적고 build 가 옮긴다(에이전트는 듣지 못하므로 처음엔 모두 "듣기 확인 전"). 미리듣기 페이지는 `../app/src/main/res/raw/키.ogg` 상대 경로라 인터넷 없이 저장소에서 바로 연다. | `soundlist.py`, `preview.py`, `review.toml`, `tools/soundgen/README.md` |

## 21단계 — BGM 4곡 작곡 (명세 14-2 · 14-7 "징글·BGM 작곡", 2026-11-23)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-251 | 루프 | 두 바퀴를 이어 연주하고 두 번째 바퀴만 잘라 쓴다. 바퀴마다 똑같이 나오도록 ① 한 박 = 정수 샘플(템포를 샘플 단위로 반올림, 100 BPM → 26,460샘플) ② 노이즈·드럼 난수는 음표마다 (시드, 채널, 음표 번호) 로 새로 만든다 → 두 번째 바퀴 = 세 번째 바퀴(테스트)라, 잘라 낸 한 바퀴를 반복하면 계속 연주한 것과 같다. 필터(채널 저역 통과, 마무리 고역·저역 통과)는 두 바퀴 전체에 건 뒤 잘라 이음새에서도 필터 상태가 이어진다. BGM 은 페이드를 넣지 않는다(넣으면 이음새에서 소리가 꺼졌다 켜진다). 이음새 검사: 끝 → 처음의 1·2차 샘플 차분이 앞뒤 50ms 안 최대 변화의 1.5배 이하(지금 0.01~0.41, 엉뚱한 곳에서 자른 루프는 실패하는지 테스트). 브라우저 `<audio loop>` 는 다시 시작할 때 끊길 수 있어, 미리듣기에는 파일 자체 이음새를 들려주는 조각(끝 4초 + 처음 4초, `docs/sound_seams/`)을 함께 만든다. 앱의 MediaPlayer `isLooping` 이 OGG 를 끊김 없이 되감는지는 기기에서 확인할 일(필요하면 SoundKey 단계에서 `setNextMediaPlayer` 두 개로 이어 붙이기). | `synth/sequencer.py` `render_loop`, `synth/master.py` `master_bgm`, `check.py` `seam_ratio`, `build.py` `seam_clip` |
| D-252 | 형식 | 스테레오: 멜로디(sq1) 왼쪽 0.25~0.3, 화음(sq2) 오른쪽 0.3~0.35, 베이스·드럼 가운데(같은 힘 법칙, 가운데 = 양쪽 1.0). 크기: 통합 LUFS 로 -16 에 맞춘 뒤 최고점이 -3.8dBFS 넘으면 줄인다(퀴즈는 그래서 -16.5, 허용 ±1 안). Vorbis 는 가변 비트레이트라 "128kbps" 는 정확히 고정할 수 없어 품질 0.35 → 곡별 평균 115~133kbps(4곡 평균 약 125). libsndfile Vorbis 인코더가 80초 스테레오를 한 번에 받으면 Windows 에서 스택 넘침으로 죽어서 늘 16,384 프레임씩 나눠 넘긴다 → 이 때문에 기존 효과음·징글·울음 12개 파일의 바이트가 한 번 바뀌었다(검사 수치는 같음). | `oggio.py`, `songs/bgm_*.toml` |
| D-253 | 작곡 | 4곡 모두 새로 작곡하고, 악보 파일 맨 위 주석에 분위기 · 템포 · 조 · 구성 · 화음 진행을 적었다. 4마디 패턴 + `order`. 곡마다 템포·조·반주 방식이 다르다: main 100 BPM 다장조 A-A'-B-A'' 32마디 77초(엇박 '쿵짝' → B 에서 긴 화음) / runner 140 BPM 사장조 48마디 82초(8분음표 옥타브 베이스, 엇박 멜로디, 가운데 C 다리에서 숨 고르기) / meteor 150 BPM 라장조 20마디 32초(도입부 없이 첫 박부터 펌프질 화음 + 패턴 끝 드럼 채움) / quiz 84 BPM 바장조 24마디 69초(12.5% 사각파 분산화음, 온음표 베이스, 드럼은 B 에서만 아주 작게). 각 곡은 마지막 마디를 딸림화음(G·D·A·C)에서 열어 두어 처음으로 자연스럽게 돌아간다. 반주·베이스·드럼 마디는 화음에서 펼쳐 써 넣었고(악보 파일이 원본), 패턴마다 채널 박 수가 같고 4박 마디로 떨어지는지 테스트한다. | `tools/soundgen/songs/bgm_*.toml`, `tests/test_bgm.py` |
| D-254 | 크기 | 명세 14-1 은 BGM 을 "효과음보다 작게(약 -16 LUFS)" 라고 하지만, 효과음은 20단계에서 들리는 부분 평균 -21dB 로 맞췄으므로 숫자로는 BGM 이 약 5dB 더 크다. 이번에는 명시된 -16 LUFS 를 따랐고, 앱 기본 음량(BGM 60%, 효과음 80%)으로 실제로 들어 본 뒤 BGM 을 낮출지(예: -19 LUFS) 효과음을 올릴지 정한다. | `synth/master.py` `BGM_TARGET_LUFS` |

## 22단계 — 사운드 시스템 완성·게임 전체에 연결 (명세 14절, 2026-11-23)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-255 | 장면·미리 읽기 | 화면 → `SoundScene` 4개(MAIN·QUIZ·RUNNER·METEOR): 장면마다 BGM 1곡 + 미리 읽을 효과음 묶음. 공통 묶음은 늘 들고 있고, 부화장 묶음은 메인 곡을 쓰는 모든 화면과 퀴즈에서 들고 있다(탭을 오갈 때마다 풀고 다시 읽지 않게). 러닝·운석에 들어가면 부화장 묶음을 풀고 그 게임 묶음을 읽는다. 울음소리·드문 징글·목소리 그룹(ON_DEMAND)은 처음 재생할 때 읽어 끝나면 바로 내고, 한 번 읽은 것은 풀지 않는다(작아서). 아직 안 읽은 키도 재생은 된다(읽는 동안만 늦음). | `core/sound/SoundKey.kt`, `SoundScene.kt`, `SoundManager.kt`, `navigation/DinoApp.kt` |
| D-256 | BGM | MediaPlayer 두 개로 0.5초 크로스페이드(이전 곡은 줄인 뒤 풀고 새 곡은 0 에서 올림), 같은 곡이면 그대로. 징글 = 길이만큼 30% 로 줄이고(0.15초 미끄러지듯) 되돌림, 길이는 MediaMetadataRetriever 로 재서 저장(앱 시작 때 징글 9개를 미리 잰다). 앱이 화면 밖으로 가거나 BGM 을 끄면 그 자리에서 pause(같은 플레이어라 위치 유지) + 오디오 포커스를 돌려주고, 돌아오면 포커스를 다시 받아 0.3초 페이드 인으로 이어 튼다. 포커스: LOSS = 멈춤(앱으로 돌아오면 다시 요청), LOSS_TRANSIENT = 멈췄다 이어서, CAN_DUCK = 20%(`setWillPauseWhenDucked(true)` 로 우리가 직접). 파일 없음·재생 오류 = 그 곡만 조용히 건너뜀. 루프는 MediaPlayer `isLooping` 그대로 — 이음새가 들리는지는 사람이 기기에서 들어 확인할 일(들리면 `setNextMediaPlayer` 로 이어 붙이기). | `core/sound/BgmPlayer.kt` |
| D-257 | 울음 대신 소리 | roar_{id} 가 없거나(목록에 없는 공룡 포함) SoundPool 읽기에 실패하면 voice_{그룹} 을 공룡별 재생 속도로 낸다. 그룹·속도는 `assets/voices.json` 으로, `tools/soundgen/build.py` 가 roars.toml 과 같은 음높이 계산(그 공룡 f0 ÷ 그룹 목소리 파일 f0)으로 만든다 → 울음 레시피를 고치면 함께 바뀐다(예: 벨로키랍토르 0.79, 시조새 1.28). 손으로 고치지 않고, pytest·단위 테스트가 최신인지·30종인지·0.5~2.0 인지 검사한다. | `VoiceProfiles.kt`, `SoundManager.kt` `playRoar`, `tools/soundgen/build.py` `voices_json` |
| D-258 | 연결 방식 | 기능 코드(ViewModel·UseCase)에는 소리 코드가 없다 — `GameEventBus` 로 "무슨 일이 일어났는지" 만 보내고 `SoundEffectsListener` 한 곳이 키를 고른다. 소리·연출용 순간 이벤트(EggHit·HatchRevealed·RunnerAction·MeteorHit·MiniGameResultShown·RewardClaimed 등)를 GameEvent 에 더했고, 미션 집계기는 `MissionProgressTracker.counts` 로 상관없는 이벤트를 DB 를 건드리지 않고 넘긴다. 미션이 막 완료되면 집계기가 MissionCompleted 를 다시 보낸다(mission_done). 순간 이벤트가 많아져 버스 버퍼 64 → 256. 리스너는 메인 스레드(Main.immediate)에서 들어 탭 → 소리 사이에 스레드를 오가지 않는다. 골드·다이아 받는 소리는 지갑이 늘어난 것을 보고 낸다(처음 읽은 값은 기준). 진동은 지금처럼 기능 코드에 남긴다(명세 14-6 "사운드와 별개"). | `domain/mission/GameEventBus.kt`, `MissionEventCollector.kt`, `core/sound/SoundEffectsListener.kt`, `DinoHatcheryApp.kt`, 각 ViewModel |
| D-259 | 부화 공개 | 알 깨짐(egg_hatch) → 0.35초 → 등급 징글 → (징글 길이 + 0.12초) → 울음 → 처음 만난 공룡이면 (울음 길이 + 0.12초) → jingle_new_dino. 서로 덮지 않게 이어 붙이고, 공개가 시작될 때 징글·울음을 미리 읽어 둔다(처음 재생 때 읽느라 늦어 겹치지 않게). 결과 팝업을 닫으면 남은 소리는 그만한다. 균열 단계가 바뀐 탭은 단계별 egg_crack_1·2, 부화시키는 마지막 탭은 보통 두드리기 소리(곧 egg_hatch). | `SoundEffectsListener.kt`, `HatcheryViewModel.kt` |
| D-260 | 공통 UI 소리 | 디자인 시스템이 낸다(`LocalUiSound`, 앱 루트에서 SoundManager 로 연결): 큰 버튼·보조 버튼·화면 안 버튼 = ui_tap, 상단 바 뒤로 가기 = ui_back, 하단 탭·상점/탐험 세그먼트 = ui_tab(같은 탭을 다시 누르면 없음), 팝업 열림 = ui_popup, 재화 부족·아이템 없음 팝업 = ui_soft_error, 설정 스위치 = ui_toggle. 팝업 자체 소리가 있는 것(구매 완료·보상 받음·부화 결과·미니게임 결과)은 열림 소리를 내지 않는다. 시스템 뒤로 가기(제스처)는 소리 없음. 미리보기·UI 테스트는 기본값(무음)이다. | `core/sound/UiSound.kt`, `DinoButton.kt`, `DinoPopup.kt`, `DinoTopBar.kt`, `DinoApp.kt`, `SettingsScreen.kt` |
| D-261 | 키 검사 | soundgen build 의 앱 키 검사를 경고에서 실패로 바꿨다: `SoundKey.kt` 의 enum 줄(`variants = N` 은 _1.._N 으로 펼침)과 명세 목록이 하나라도 다르면 build·pytest 실패. 앱 쪽은 `SoundKeyResourceTest` 가 SoundKey ↔ `res/raw/*.ogg` 를 비교해 빠진·남는 파일 목록을 출력하고 실패한다. | `tools/soundgen/build.py`, `tests/test_sounds.py`, `SoundKeyResourceTest.kt` |
| D-262 | 재생 규칙 | 순수 Kotlin `SfxPlaybackPolicy`: 효과음 OFF·음량 0·설정을 아직 못 읽음 → 효과음·징글·울음·목소리 모두 안 냄(꺼져 있던 요청은 중복 방지 시각도 남기지 않음). 같은 키는 50ms 안에 다시 안 냄(변형 파일이 달라도 같은 키면 막음). ROTATE 변형은 1→2→3→1, 반복 효과음(알·운석 두드리기, 자동 망치, 대신 두드리기, coin_get)은 ±5% 피치. 코인 연속(`CoinStreak`): 0.9초 안에 이어 주우면 run_coin_1→2→3, 그 뒤로는 한 번마다 +3% (최대 1.3배), 끊기면 처음으로. 효과음을 끄는 순간 나던 효과음도 멈추고, 앱이 화면 밖으로 가면 멈추고 새로 내지 않는다. 기본 음량은 명세 14-1 대로 BGM 60%·효과음 80%(이미 음량을 저장한 기기는 그 값). | `SfxPlaybackPolicy.kt`, `GameConfig.Sound`, `GameConfig.SettingsDefault` |
| D-263 | 러닝 이벤트 | 엔진 이벤트에 DOUBLE_JUMP(공중 점프)·LAND·SLIDE(땅에서 숙이기 시작, 꾹 누르는 동안 한 번)·GLIDE(활공 시작 순간)·STOMP(밟아 부숨, SMASH 대신)·SHIELD_ON(나뭇잎 보호막)을 더했다. 능력 사용 소리는 능력 종류로 고른다: 돌진·포효/발구름(CLEAR_SCREEN)·땅굴·자석·느리게·치기(SMASH_FRONT)는 전용 소리, 버튼 보호막(TIMED_SHIELD)은 shield_on, 나머지는 ability_use. 착지는 60% 음량. 러닝 결과 팝업 = jingle_result_good, 기록 달성이면 jingle_milestone 이 대신. | `RunnerWorld.kt`, `RunnerEngine.kt`, `RunnerViewModel.kt`, `SoundEffectsListener.kt` |
| D-264 | 운석 | 두드리기 meteor_hit_1~3(번갈아·피치), 균열 바뀜 meteor_crack, HELPER 자동 탭 helper_tap(파일 자체가 작음), 부서짐 meteor_break. 마지막 3초는 남은 초가 3·2·1 로 바뀔 때 timer_tick. 시간이 다 된 순간에는 소리를 내지 않고 결과 팝업에서 jingle_result_try(예전 fail 소리는 없앴다 — "다시 해 볼까?" 한 번만). 미션 완료 소리는 미니게임 중이면 25% 음량. 탐험 출발 = expedition_go(예전 jump 대신), 탐험 보상 = reward_claim + expedition_back, 도감 보상 = reward_claim + jingle_collection, 미션 보너스 = reward_claim + jingle_all_missions, 상점 구매 = purchase_ok. | `MeteorViewModel.kt`, `SoundEffectsListener.kt` |
| D-265 | 사운드 테스트 | 디버그 빌드 전용 화면(설정 맨 아래 [사운드 테스트], 릴리스는 빈 구현): 설정 상태 + res/raw 에 빠진 파일 목록, 장면 4개 전환(크로스페이드 확인, 나가면 메인 곡으로), 부화 공개 순서(일반·희귀·전설 + NEW)·코인 연속 8개를 실제 이벤트로 흘려 보기, SoundKey 전부의 재생 버튼(변형은 누를 때마다 다음), 공룡 30종 도트 + [울음] + [대신](목소리 그룹·공룡별 피치). 개발용이라 키 이름을 그대로 보여 준다. 디버그 빌드는 logcat `SoundManager`(▶ 파일·음량·속도, ⏱ 징글 길이)·`BgmPlayer`(♪ 곡) 로그를 남긴다. | `src/debug/.../SoundTest.kt`, `src/release/.../SoundTest.kt`, `SettingsScreen.kt`, `DinoNavHost.kt` |

## 23단계 — 탐험을 하단 탭으로 (사용자 요청, 2026-11-23)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-266 | 화면 구조 | 명세 4절의 "하단 탭 4개 + 상점 위 [상점][탐험] 세그먼트"(D-011) 대신 탐험을 따로 하단 탭으로 뺐다 → 탭 5개: 부화장 · 도감 · 미니게임 · 탐험 · 상점(놀이 두 개를 나란히, 상점은 맨 끝). 탐험 탭 아이콘은 나침반(`ic_tab_expedition`), 화면 제목 "공룡 탐험대"(다른 탭처럼 맨 위). 상점은 세그먼트를 없애고 제목 "상점" + 알 상자·가속 아이템 목록만. [탐험 보내기] 버튼 아이콘도 쇼핑백 → 나침반. 탐험 준비 화면은 탐험 탭 백스택 위에 쌓고(뒤로 가기·출발 → 탐험 탭), 탭 전환 소리는 다른 탭과 같은 ui_tab. 5칸이어도 한 칸이 약 82dp 라 터치 영역 56dp 를 넘는다. `ShopSegment` · 세그먼트 문구는 지웠다. | `navigation/TopLevelDestination.kt`, `DinoNavHost.kt`, `feature/expedition/ExpeditionScreen.kt`, `feature/shop/ShopScreen.kt`, `res/drawable/ic_tab_expedition.xml` |
| D-267 | 화면 구조 | 하단 탭 순서를 [도감] [미니게임] [부화장] [탐험] [상점] 으로 바꿨다(사용자 요청, D-266 의 순서를 대신함). 부화장이 가운데 칸에 오고, 앱을 켜면 처음 보이는 탭·뒤로 가기로 돌아오는 맨 아래 화면은 그대로 부화장이다(순서가 아니라 경로로 정함). | `navigation/TopLevelDestination.kt` |

## 24단계 — 8시간 탐험 전설 알 (사용자 요청, 2026-11-23)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-268 | 탐험 보상 | 8시간 탐험 보상에 1% 확률 전설 알 1개를 더했다(D-152 의 8시간 표를 넓힘, 1·4시간은 그대로). 10% 희귀 알과 따로 뽑으므로 둘 다 받을 수도 있다. 공룡 수 보너스는 그대로 골드에만(알 확률은 공룡 수와 상관없음). 탐험 준비 화면 "받을 선물" 에 "1% 확률로 전설 알 1개" 줄이 자동으로 더해진다(확률 공개, 명세 9절). | `GameConfig.Expedition.REWARD_TABLES` |

## 25단계 — 도트 앱 아이콘 (명세 15절, 2026-11-26)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-269 | 아이콘 그림 | 32×32 격자 하나: 벨로키랍토르 얼굴(3/4 방향, 주둥이는 오른쪽 — 러닝 방향과 같게) + 머리 위 주황 깃털 3가닥 + 턱 아래를 감싼 지그재그 알껍데기. 눈은 테두리 + 흰자 + 큰 눈동자(가운데 흰 반짝이 1칸), 볼터치 2칸씩, 주둥이를 따라 끝이 올라간 입선, 이빨·발톱 없음. 크림색 아래턱을 입선 바로 밑에 두면 작게 볼 때 이빨처럼 보여서, 아래턱은 깃털 색으로 두고 크림색(얼굴 아래 B)은 턱 밑 목에만 썼다. 알 안쪽(깨진 틈으로 보이는 곳)은 그림자색 S 로 칠해 머리가 알 속에서 나온 것처럼 보이게 했다. | `design/icon/icon_face.txt` |
| D-270 | 아이콘 색 | 명세 15-1 "최대 8색 + 공통 색" 대로 공통 색(눈 흰자·눈동자·볼터치)은 빼고 센다 → 7색(O·M·S·B·A·E·G). 알껍데기 외곽선은 따로 만들지 않고 공룡 외곽선(O, 깃털 색 45% 어둡게)을 같이 써서 색을 아끼고 그림을 하나로 묶었다. 알 그림자 G = 알 색(#FFF6E0)을 20% 어둡게(#CCC5B3), 빛은 왼쪽 위 → 알 오른쪽 아래에 초승달 모양. 어둡게 하는 계산은 앱 `DinoPalette.darken`(roundToInt)과 같게 해서 같은 값이 나온다. | `design/icon/icon_face.txt`, `tools/icongen/icongrid.py` |
| D-271 | 테마 아이콘 | 흑백 레이어는 격자에서 자동으로 만든다: 칠한 칸 전부 + 구멍 = 눈 흰자(W)와 "안쪽 외곽선"(상하좌우가 모두 칠한 칸인 O — 눈 테두리·입·콧구멍·알 금·깃털 사이·턱선). 바깥 테두리는 그대로라 실루엣은 컬러 아이콘과 같다. 따로 그린 두 번째 격자를 두지 않아 그림을 고치면 테마 아이콘도 함께 바뀐다. 구멍을 뚫은 뒤 혼자 떨어진 칸이 생기면 build 실패. | `tools/icongen/icongrid.py` (`monochrome_mask`) |
| D-272 | 도구·검사 | `tools/icongen`(Python + Pillow, 버전 고정): `build.py` 가 검사 → 15-3 리소스·`app_icon_face.png`·스토어 512·미리보기를 만든다. 안전 영역 판정은 "칠한 칸의 네 꼭짓점이 모두 지름 66dp(16.5칸) 원 안". 명세 검사(크기·문자·색 수·반투명·안전 영역)에 11-1 도트 규칙(고립 픽셀·바깥 테두리 = O·계산 색 값)과 템플릿 아이콘이 남았는지를 더했다. `--check` 는 저장소의 결과 파일이 격자로 새로 만든 것과 같은지도 본다(텍스트는 바이트, PNG 는 픽셀 비교 — zlib 버전 차이로 실패하지 않게). 미리보기는 글꼴에 따라 달라져 비교하지 않는다. 벡터는 명세대로 칸마다 `M x,y h2 v2 h-2 z` 정사각형을 이어 붙였고 path 가 길어 lint `VectorPath` 는 끈다(런처가 한 번 그려 캐시함). | `tools/icongen/*`, `tests/test_icongen.py` |
| D-273 | 미리보기 | `docs/icon_preview.png`: 런처처럼 108dp 레이어를 아이콘의 1.5배로 그리고 가운데 72dp 를 AOSP 기본 마스크(원·둥근 사각형·스쿼클·물방울)로 잘라 4배로 그린 뒤 줄인다. 크기 48·72·108dp 는 밀도 2배, 48dp 는 1배로 한 번 더(휴대폰에서 보는 크기 느낌). 테마 아이콘은 Material You 기본 파랑 계열 밝은/어두운 색으로 흉내 낸다. 한글 글꼴이 없는 컴퓨터에서는 영어 라벨. | `tools/icongen/preview.py` |
| D-274 | 시작 화면(스플래시) | `androidx.core:core-splashscreen` 1.2.0, `Theme.DinoHatchery.Starting`(MainActivity 테마): 배경 `@color/ic_launcher_background`, 아이콘 `@drawable/ic_launcher_foreground`(108 뷰포트라 288dp 로 보이면 그림이 약 176dp → 시스템 원 마스크 192dp 안). 첫 화면이 그려지면 바로 `Theme.DinoHatchery` 로 넘어가고 데이터 로딩 동안 붙잡아 두지 않는다(시작이 늦어 보이지 않게). 안드로이드 12 미만도 같은 모습. | `res/values/themes.xml`, `AndroidManifest.xml`, `MainActivity.kt` |
| D-275 | 시작 화면 로고 | 0.0 시작 화면 위쪽 로고를 전설 알 그림 대신 아이콘 얼굴로 바꿨다: `AppIconLogo` = 아이콘 배경색 원(지름 200dp) + `app_icon_face.png`(32×32, icongen 이 만듦)를 원 지름 × 64/72 칸 안에서 가장 큰 정수 배율·FilterQuality.None 으로(DinoImage 와 같은 `DinoSpriteLayout.place`). Pixel 6a 에서 14배(448px). 앱 이름 글자가 바로 아래 있어 장식용 그림(접근성 설명 없음). | `core/designsystem/component/AppIconLogo.kt`, `feature/start/StartScreen.kt` |
| D-276 | 리소스 정리 | 템플릿 기본 아이콘 `mipmap-*/ic_launcher*.webp` 10개와 초록 격자 배경 `drawable/ic_launcher_background.xml` 을 지웠다. 배경은 색 리소스 `values/ic_launcher_background.xml` 로 바꿨다(벡터 배경보다 단순, 스플래시와 같은 색). minSdk 26 이라 `mipmap-anydpi-v26` 적응형 아이콘만 있으면 된다. | `res/mipmap-anydpi-v26/`, `res/values/ic_launcher_background.xml` |

## 26단계 — 아이콘 공룡을 티라노사우루스로 (사용자 요청, 2026-11-26)

| # | 영역 | 결정 | 위치 |
|---|---|---|---|
| D-277 | 아이콘 그림 | 사용자 요청으로 명세 15-1 의 벨로키랍토르 대신 티라노사우루스 얼굴로 바꿨다(D-269 의 그림·D-270 의 색을 대신함, 구도·알껍데기·배경·도구는 그대로). 색은 11-3 티라노사우루스 그대로: 비늘 #5E7B4A / 배 #EFE6C8 / 등 띠 #3E5530, 외곽선 #344429·그림자 #4B623B 는 계산 색. 티라노답게 크고 네모난 머리와 깊고 뭉툭한 주둥이, 머리 위 깃털 대신 등 띠 색 줄무늬 3줄(11-3: 몸 전체를 깃털로 덮지 않는다), 그리고 두 손가락 짧은 팔 하나가 턱 밑 크림색 목 앞에서 알 가장자리를 잡게 했다(가장 알아보기 쉬운 특징). 이빨·발톱은 그대로 없음. 색 7개(+공통 색), 칠한 칸 662개, 모두 안전 영역 안. | `design/icon/icon_face.txt` |
| D-278 | 아이콘 눈·볼 | 사용자 요청: 눈을 작게 — 흰자 4×5 → 3×4 (테두리 포함 6×7 → 5×6, 두 눈 사이 3칸). 눈동자는 게임 스프라이트와 같은 모양(아래 오른쪽 2×3, 위 왼쪽 칸을 흰 반짝이로 남김)이라 반짝이 1픽셀 규칙(15-1)도 지킨다. 눈 밑 분홍 볼터치는 뺐다(명세 15-1 의 볼터치 대신, 팔레트의 K 는 공통 색이라 남겨 두고 격자에서만 안 씀). 같은 단계에서 build.py 가 결과 파일을 임시 파일에 쓴 뒤 바꿔 넣고, 그림 보기 프로그램이 미리보기 PNG 를 잡고 있으면 0.3초씩 다시 해 보게 했다(Windows 에서 OSError 22 로 실패하던 문제). | `design/icon/icon_face.txt`, `tools/icongen/build.py` |
| D-279 | 아이콘 배경 | 사용자 요청으로 아이콘 배경을 명세 15-1 의 밝은 하늘색(#A8E0F0) 대신 흰색(#FFFFFF) 단색으로 바꿨다(D-269 의 배경을 대신함). 같은 색 리소스(`ic_launcher_background`)를 쓰는 앱 시작 화면(스플래시) 배경과 시작 화면 로고 원도 함께 흰색이 된다. 알껍데기(#FFF6E0)는 흰 바탕과 색이 가깝지만 외곽선이 있어 48dp·어두운 배경화면에서도 모양이 보인다. 시작 화면 바탕(#FFFBF0)과 로고 원 색이 거의 같아져 원은 잘 안 보이고 그림만 떠 있는 것처럼 보인다. 결과 파일 주석에는 색 이름을 적지 않게 바꿨다. | `design/icon/icon_face.txt`, `tools/icongen/outputs.py` |
| D-280 | 아이콘 크기 | 사용자 요청으로 아이콘 속 공룡을 작게: 그림 격자(32×32)는 그대로 두고 도트 1칸을 명세 15-2 의 2dp 대신 1.75dp 로 줄였다 → 그림 64dp → 56dp, 런처에 보이는 72dp 원의 약 89% → 78%(사방 여백 26dp). 격자를 작게 다시 그리는 방법(1칸 = 2dp 유지)도 있었지만 팔·줄무늬 같은 작은 특징이 사라져 사용자가 칸 크기 줄이기를 골랐다. 벡터 뷰포트를 432×432(1dp = 4단위)로 바꿔 1칸 = 7단위, 좌표는 늘 정수(칸끼리 틈·겹침 없음). xhdpi 3.5px 처럼 1칸이 소수 px 가 되는 밀도가 생기지만 런처가 아이콘을 줄여 그려서 눈으로는 차이가 거의 없다. 같은 foreground 를 쓰는 스플래시도 함께 작아지고, 시작 화면 로고(`AppIconLogo`)는 원 안 그림 비율을 56/72 로 맞췄다. 안전 영역 검사는 1.75dp 기준(반지름 약 18.9칸)으로 바뀌었다. Play 스토어 512 아이콘은 명세대로 12배(384px, 75%)라 이미 런처보다 작아서 그대로 둔다. 미리보기 격자 칸 줄은 흰 배경에서도 보이게 회색으로, 안전 영역 원이 다 보이게 둘레를 넓혔다. | `tools/icongen/icongrid.py`, `outputs.py`, `preview.py`, `AppIconLogo.kt` |
| D-281 | 슬라이딩 능력 | 명세 12-3 변경에 따라 SLIDE_PLUS(슬라이딩 시간 2배 + 슬라이딩 중 무적)를 없애고 둘로 나눴다: 프로토케라톱스 = SAND_SHIELD "모래 보호막"(2초 넘게 계속 숙이면 모래 보호막 1개, 최대 1개), 스피노사우루스 = SLIDE_COIN(숙이는 동안 코인 2배 + 줍는 범위 1.5배). ~~슬라이딩 최소 시간은 이제 모든 공룡이 0.6초.~~ (D-282: 최소 시간 없음) 명세에 없던 결정: ① "다시 생기기까지 15초" 는 모래 보호막이 깨진 순간부터 센다(갖고 있는 동안은 어차피 더 안 생김). ② "계속" 숙인 시간은 실제 시간으로 세고, 일어나면(최소 0.6초가 끝나고 버튼을 뗌) 0부터 다시. 15초를 기다린 뒤에도 그때부터 2초 넘게 숙여야 하는 게 아니라, 이미 2초 넘게 숙이고 있으면 바로 생긴다. ③ 모래 보호막은 HUD 의 보호막 개수(`shields`)에 함께 보이고 같은 테두리·깨짐 연출을 쓰며, 생길 때 shield_on. 보통 보호막(시작 보호막·나뭇잎)보다 먼저 깨진다(다시 생기는 쪽을 먼저 써서 아낀다). ④ SLIDE_COIN 코인 배율은 다른 배율과 더하고(명세), 줍는 범위는 코인 줍는 상자를 가운데 기준으로 가로·세로 1.5배(REACH 의 "위로 늘림" 과 따로). ⑤ 일시정지 중에는 슬라이딩 시간을 받지 않는다. 엔진은 명세 12-6 의 `onSlideHeld(seconds)` 로 받는다. 새 능력 아이콘 2개(모래색 방패 / 코인 + 미끄럼 화살표). | `RunnerAbilityEngine.kt`, `DinoAbility.kt`, `RunnerEngine.kt`, `GameConfig.Ability.Runner`, `abilities.json`, `AbilityIcon.kt` |
| D-282 | 슬라이딩 조작 | 사용자 요청(명세 FN-GAME-001 대로): ① 슬라이딩 버튼에서 손을 떼면 바로 일어난다 — 최소 슬라이딩 시간 0.6초(`SLIDE_DURATION_MILLIS`, D-100)를 없앴다. ② 슬라이딩 중에는 점프할 수 없다 — 숙이는 중에 누른 점프는 버리고 버퍼에도 남기지 않는다(손을 뗀 뒤 저절로 뛰면 아이가 놀란다). 같은 순간 두 버튼을 누르면 숙이는 쪽, 착지 직전에 누른 점프도 슬라이딩 버튼을 누른 채 내려오면 쓰지 않는다. ③ 공중에서 슬라이딩을 누르면 빠르게 내려오고, 착지할 때도 누르고 있으면 바로 숙인다. 착지 전에 떼면 숙이지 않는다. 공중 점프(2단 점프)는 공중이라 슬라이딩이 아니므로 그대로 된다. | `RunnerEngine.kt`, `GameConfig.Runner`, `RunnerEngineTest.kt` |
| D-283 | 시작 화면 소리 | 사용자 요청: 0.0 시작 화면(로그인 화면)에서는 배경 음악을 틀지 않는다(명세 14-2 의 "bgm_main = 시작 화면·…공용" 에서 시작 화면을 뺌). 소리 장면 `SoundScene.START`(곡 = null)를 더했고, 효과음은 다음에 들어갈 부화장과 같은 묶음을 미리 읽는다. 곡이 없는 장면으로 바뀌면 틀던 곡은 0.5초 크로스페이드처럼 줄이며 끝내고 오디오 포커스를 돌려준다(로그아웃해서 시작 화면으로 올 때). 시작 화면에서 메인으로 들어가면 메인 곡이 처음부터 0.5초 동안 올라오며 시작된다. 앱을 켠 첫 프레임(내비게이션 준비 전)도 첫 화면이 시작 화면이면 START 로 정해, 메인 곡이 잠깐 나왔다 끊기지 않게 했다. 디버그 사운드 테스트 화면의 장면 버튼은 곡 이름 대신 "-". | `SoundScene.kt`, `BgmPlayer.kt`, `DinoApp.kt`, `debug/SoundTest.kt` |
| D-284 | 탭 제한 | 사용자 요청: 알 두드리기·운석 부수기의 매크로 방지 탭 제한을 명세 FN-MAIN-001 의 "최근 1초 10회" 에서 "최근 1초 20회" 로 올렸다(D-045·D-134 의 횟수를 대신함). 아이가 빨리 연타하거나 두 손가락으로 칠 때 10회에서 막혀 반응이 끊겼기 때문. 슬라이딩 윈도우·무시한 탭은 창에 넣지 않음·멀티터치는 손가락마다 1회·알과 운석이 제한을 따로 가짐은 그대로. 자동 망치·HELPER 자동 탭은 여전히 제한과 별개. 부화에 필요한 탭 수·운석 단단함(120)·제한 시간(15초)은 바꾸지 않아서, 아주 빠르게 치면 이전보다 일찍 깨거나 부술 수 있다. | `GameConfig.TapLimit`, `TapRateLimiter.kt` |
