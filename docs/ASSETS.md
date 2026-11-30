# 에셋 목록 (ASSETS)

공룡은 코드로 그린 도트 스프라이트, 아이콘은 직접 그린 벡터이고 사운드는 아직 비어 있다. 아래 이름 규칙대로 파일을 넣기만 하면 코드 수정 없이 반영된다.

## 공룡 이미지 (도트 스프라이트, 명세 11절)

공룡 그림은 64×64 도트 스프라이트다. 지금은 코드 격자(`core/designsystem/dino/sprite/{이름}Sprite.kt`)로 그리고,
도트 디자이너가 다듬은 PNG 스프라이트 시트를 넣으면 코드 수정 없이 그 그림이 먼저 쓰인다(`DinoImage`, `DinoSpriteCache`).
코드 격자로 그린 공룡: 도감 30종 전부(`DinoSprites.all`, 도감 번호 순). 앱의 모든 공룡 그림(도감 그리드·상세, 부화 결과, 미니게임 로비·
캐릭터 선택·러닝 게임, 탐험 파견·탐험대, 상점 확률 공개)이 `DinoImage` 하나로 그린다 — 예전 placeholder `dino_{id}.xml` 은 지웠다(D-207).
다리·꼬리 바탕 일부는 체형별 공유 레이어(`sprite/SharedSpriteLayers.kt`)라, PNG 시트로 바꾸는 공룡은 그 공룡 그림만 바뀐다
(공유 레이어를 고치면 같은 체형 공룡이 함께 바뀐다).

### 스프라이트 시트 규격 (PNG)

```
가로 384 px
┌────────┬────────┬────────┬────────┬────────┬────────┐
│ IDLE_A │ IDLE_B │ RUN_A  │ RUN_B  │  JUMP  │ SLIDE  │  세로 64 px
└────────┴────────┴────────┴────────┴────────┴────────┘
  0~63     64~127  128~191  192~255  256~319  320~383   (x 범위, 칸마다 64×64)
```

| 항목 | 규칙 |
|---|---|
| 크기 | 정확히 가로 384 × 세로 64 px. 다르면 앱이 무시하고 코드 격자를 쓴다(logcat `DinoSpriteCache` 경고) |
| 칸 순서 | 64×64 칸 6개, 왼쪽부터 IDLE_A, IDLE_B, RUN_A, RUN_B, JUMP, SLIDE (`DinoPose.sheetIndex`) |
| 형식 | PNG(무손실). JPEG·손실 WebP 금지(색이 번져 도트가 깨진다). 32비트 RGBA 또는 투명 인덱스 컬러 |
| 배경 | 투명. 실루엣은 같은 그림을 #2B2B2B 한 색으로 칠해서 만들므로 배경이 투명해야 공룡 모양이 된다 |
| 픽셀 | 안티앨리어싱·흐림 없음. 모든 픽셀은 완전 불투명(알파 255) 또는 완전 투명(알파 0). 섞여 들어가도 앱이 알파 128 기준으로 0/255 로 맞춘다 |
| 그리는 규칙 | 오른쪽을 보는 옆모습, 발은 y=59 바닥줄(JUMP 제외), 칸의 약 80%, 1픽셀 외곽선, 8색 이하, 볼터치 없음(D-194) (명세 11-1) |
| 확대 | 앱이 정수 배율 + 최근접(흐림 없음)으로 늘린다. 큰 그림을 따로 만들 필요 없다 |
| 러닝 게임 | RUN_A ↔ RUN_B 로 달리고, 점프 중 JUMP, 숙이면 SLIDE. **히트박스는 그 프레임의 불투명 픽셀 영역 가운데 80%** 라서, 그림을 바꾸면 판정도 그림을 따라 바뀐다(D-212). 바닥줄 아래(y=60~63)·칸 가장자리에 떨어진 점을 찍으면 히트박스가 커지니 주의 |

### PNG 로 교체

1. Aseprite 등으로 위 규격(크기·칸 순서·투명 배경·안티앨리어싱 없음)에 맞춰 그리고 PNG 로 저장한다.
2. `app/src/main/res/drawable-nodpi/dino_{id}.png` 로 넣는다(같은 이름의 다른 drawable 을 두지 않는다). 코드 수정은 없다.
   프로필 얼굴(FN-SYS-006)은 IDLE_A 칸에서 그 공룡의 `profileCrop` 자리를 자른다. 머리 위치가 달라졌으면 스프라이트 파일의 `profileCrop` 을 고치고 디버그 메뉴의 "프로필 얼굴" 격자로 확인한다(D-307).
3. 도감·부화 결과에서 그림·실루엣을, 러닝 게임에서 점프·슬라이딩 판정을 확인한다.

디버그 "도트 미리보기" 화면과 그 안의 시트 PNG 내보내기 버튼은 지웠다(D-218).

### 파일 위치 · 확인

| 항목 | 규칙 |
|---|---|
| 위치 | `app/src/main/res/drawable-nodpi/` (기기 해상도에 따라 늘리지 않게 nodpi) |
| 파일 이름 | `dino_{id}.png` — `{id}` 는 `dinosaurs.json` 의 `id` (영문 소문자) |
| 크기 | 가로 384 × 세로 64 px = 64×64 칸 6개 (위 "스프라이트 시트 규격") |
| 실루엣 | 별도 파일 불필요(위 "배경") |
| 교체 방법 | 위 "PNG 로 교체" 참고. 같은 이름의 다른 drawable(벡터 등)과 함께 두지 않는다 |
| 확인 | 앱의 도감·부화 결과·러닝 게임 화면 |

현재 30종: eoraptor, coelophysis, plateosaurus, herrerasaurus, stegosaurus, archaeopteryx, compsognathus,
kentrosaurus, dilophosaurus, allosaurus, diplodocus, mamenchisaurus, brachiosaurus, velociraptor, iguanodon,
protoceratops, oviraptor, gallimimus, pachycephalosaurus, koreanosaurus, triceratops, ankylosaurus,
parasaurolophus, therizinosaurus, deinonychus, koreaceratops, tyrannosaurus, spinosaurus, giganotosaurus, argentinosaurus

### 카드 테두리 · 리본

그림 파일이 필요 없다. 등급 카드 테두리(각진 도트: 일반 초록 / 희귀 파랑-보라 + 깜빡이는 반짝이 / 전설 금색 + 도는 빛,
`PixelFrame.kt`)와 "우리나라 공룡" 리본(`KoreanRibbon.kt`)은 Compose 로 직접 그린다(D-213, D-214).

## 도감 아이콘

직접 그린 벡터(24dp, 색 포함 → tint 없이 그린다)다. 디자이너 에셋이 생기면 같은 이름으로 바꾸면 된다.

| 파일 | 뜻 | 쓰는 곳 |
|---|---|---|
| `ic_diet_herbivore.xml` | 초식 (잎) | 도감 상세 "먹이" 픽토그램 |
| `ic_diet_carnivore.xml` | 육식 (닭다리) | 〃 |
| `ic_diet_omnivore.xml` | 잡식 (닭다리 + 잎) | 〃 |
| `ic_info_period.xml` | 시대 (모래시계) | 도감 상세 "시대", 미획득 힌트 |
| `ic_info_length.xml` | 몸길이 (자) | 도감 상세 "몸길이" |
| `ic_info_region.xml` | 발견된 곳 (지도 핀) | 도감 상세 "발견된 곳" |
| `ic_info_fact.xml` | 재미있는 이야기·힌트 (전구) | 도감 상세 카드 제목 |
| `ic_sound.xml` | 소리 (스피커, 글자색으로 tint) | "공룡을 눌러 보세요!" 안내 |

## 알

이미지 파일이 필요 없다. `EggImage` 가 Canvas 로 등급별 색(3가지 변형)·무늬·균열 3단계를 직접 그린다.

## 미니게임

공룡 러닝의 장애물(운석·쓰러진 나무·익룡)·코인·하늘·언덕·땅은 Canvas 로 직접 그려서 그림 파일이 필요 없다(`RunnerDrawing.kt`).
운석 부수기의 운석(울퉁불퉁한 돌 + 구덩이 + 균열 3단계 + 부서지는 조각)·밤하늘·별도 Canvas 로 그린다(`MeteorDrawing.kt`).
달리는 공룡은 플레이 공룡의 도트 프레임(RUN_A/RUN_B/JUMP/SLIDE)을 정수 배율로 그린다(도트 27픽셀 = 1m, D-208·D-209·D-219).
장애물을 그림 파일로 바꾸고 싶으면 `RunnerDrawing.kt` 의 해당 함수만 바꾸면 된다.

| 파일 | 뜻 | 쓰는 곳 |
|---|---|---|
| `ic_game_runner.xml` | 공룡 발자국 (색 포함) | 로비 "공룡 러닝" 카드 |
| `ic_game_meteor.xml` | 불꼬리 운석 (색 포함) | 로비 "운석 부수기" 카드 |
| `ic_item_hatch_hammer.xml` | 부화 망치 (색 포함) | 결과 팝업 보너스, 가속 도구 슬롯·상점 안내 |
| `ic_pause.xml` | 일시정지 (tint) | 러너 상단 버튼 |
| `ic_control_jump.xml` | 위 화살표 (tint) | 러너 [점프] 버튼, 시작 안내 |
| `ic_control_slide.xml` | 아래 화살표 (tint) | 러너 [슬라이딩] 버튼, 시작 안내 |
| `ic_check.xml` | 굵은 체크 (tint) | 캐릭터 선택 "골랐어요" 뱃지, [다 골랐어요] 버튼 |

### 러닝 능력 (명세 12절)

그림 파일이 필요 없다. 능력 아이콘(21종 + 보호막·부활 개수·나뭇잎·알)은 공룡처럼 12×12 코드 격자로 그린 도트다
(`core/designsystem/ability/AbilityIcon.kt`, D-224). 능력 연출(보호막 테두리·돌진 속도선·포효 고리·땅굴 흙·활공 날개·물방울)과
부서져 날아가는 장애물, 경고 느낌표도 Canvas 도트로 그린다(`RunnerAbilityDrawing.kt`). 그림을 바꾸려면 격자 문자열만 고치면 된다.
공룡별 능력 배정은 `app/src/main/assets/abilities.json`(명세 12-5 표), 기본 수치는 `GameConfig.Ability` 에 있다.

## 앱 아이콘 (명세 15절)

그림 파일을 직접 넣지 않는다. 원본은 32×32 도트 격자 `design/icon/icon_face.txt`(티라노사우루스가 깨진 알껍데기 위로 얼굴을 내밀고 짧은 팔로 알을 잡은 모습)이고,
`python tools/icongen/build.py` 가 아래 파일을 모두 만든다(D-269~D-280). 결과 파일을 고치지 말고 격자를 고쳐 다시 만든다.
실행 방법·검사 항목은 `tools/icongen/README.md`.

| 파일 | 규격 | 쓰는 곳 |
|---|---|---|
| `res/mipmap-anydpi-v26/ic_launcher.xml` · `ic_launcher_round.xml` | 적응형 아이콘 (background · foreground · monochrome) | 홈 화면·앱 서랍 (`android:icon` · `android:roundIcon`) |
| `res/drawable/ic_launcher_foreground.xml` | 벡터 108×108dp(뷰포트 432), 1칸 = 1.75dp, 그림 56dp 가 가운데 지름 66dp 안전 영역 안 | 아이콘 앞 레이어, 앱 시작 화면(스플래시) 아이콘 |
| `res/drawable/ic_launcher_monochrome.xml` | 같은 크기 한 색 실루엣, 눈·입·알 금은 구멍 | 안드로이드 13+ 테마 아이콘 |
| `res/values/ic_launcher_background.xml` | 색 `#FFFFFF` (흰색) | 아이콘 배경, 스플래시 배경, 시작 화면 로고 원 |
| `res/drawable-nodpi/app_icon_face.png` | 32×32 PNG (투명 배경) | 시작 화면(0.0) 로고 `AppIconLogo` — 정수 배율 · FilterQuality.None |
| `docs/store/icon_512.png` | 512×512 32비트 PNG, 그림 12배 + 사방 여백 64px | Play 스토어 등록 |
| `docs/icon_preview.png` | 모양 4가지 × 48·72·108dp × 밝은/어두운 배경, 테마 아이콘, 스토어 아이콘 | 확인용 |

## 가속 아이템 · 설정 · 알림

직접 그린 벡터(24dp)다. 색 포함 아이콘은 tint 없이, "tint" 표시는 Compose 에서 글자색/포인트색으로 칠한다.

| 파일 | 뜻 | 쓰는 곳 |
|---|---|---|
| `ic_item_auto_hammer.xml` | 하늘색 망치 + 노란 번개 (색 포함) | 가속 도구 슬롯, 상점 카드, 팝업, 작동 중 알 위에서 휘두르는 망치 |
| `ic_item_potion.xml` | 분홍 물약 유리병 (색 포함) | 가속 도구 슬롯, 상점 카드, 팝업 |
| `ic_music.xml` | 음표 (tint) | 설정 "배경 음악" |
| `ic_sound.xml` | 스피커 (tint) | 설정 "효과음" (도감 안내와 같이 씀) |
| `ic_vibration.xml` | 휴대폰 + 떨림 선 (tint) | 설정 "진동" |
| `ic_bell.xml` | 종 (tint) | 설정 "알림" |
| `ic_notification.xml` | 금 간 알 (흰색 한 가지) | 상태 표시줄 알림 작은 아이콘. 시스템이 한 색으로 칠하므로 **모양만** 보인다 → 교체할 때도 투명 배경 + 흰색 실루엣 |

- 자동 망치 휘두르기 연출은 `ic_item_auto_hammer` 를 좌우로 뒤집어 손잡이 끝 (4.5, 19.5) 을 축으로 돌린다(`TappableEgg.kt`).
  그림을 바꿀 때 손잡이 끝 위치가 달라지면 `HammerPivot` 도 함께 바꾼다.

## 호감도 (명세 16절)

직접 그린 벡터(24dp, 색 포함 → tint 없이)다.

| 파일 | 뜻 | 쓰는 곳 |
|---|---|---|
| `ic_heart.xml` | 분홍 하트 + 흰 반짝임 | 하트 게이지(채운 칸), 도감 카드 하트 표시, [쓰다듬기], 떠오르는 하트, 결과 한 줄 |
| `ic_heart_empty.xml` | 연분홍 빈 하트 | 하트 게이지(아직 안 채운 칸) |
| `ic_lock.xml` | 노란 자물쇠 | 아직 안 열린 재미있는 이야기 |
| `ic_snack_leaf.xml` | 초록 나뭇잎 | 간식 나뭇잎 (상점·간식 고르기·안 먹음 팝업) |
| `ic_snack_meat.xml` | 뼈 달린 고기 | 간식 고기 |
| `ic_snack_fruit.xml` | 빨간 열매 두 알 + 잎 | 간식 열매, [간식 주기] |

## 도감 보상 · 탐험

직접 그린 벡터(24dp)다. 색 포함 아이콘은 tint 없이, "tint" 표시는 Compose 에서 칠한다.

| 파일 | 뜻 | 쓰는 곳 |
|---|---|---|
| `ic_gift.xml` | 선물 상자 (tint) | 도감 [도감 보상] 버튼, 컬렉션 카드, [보상 받기] 버튼 |
| `ic_gift_color.xml` | 주황 상자 + 초록 리본 (색 포함) | "선물을 받았어요!" 팝업 |
| `ic_clock.xml` | 시계 (tint, 탐험지 색) | 탐험 카드 "3시간 12분 남았어요" |
| `ic_expedition_volcano.xml` | 용암이 흐르는 화산 (색 포함) | 탐험지 "화산 지대" 카드·준비 화면·돌아온 팝업 |
| `ic_expedition_forest.xml` | 큰 나무 두 그루 (색 포함) | 탐험지 "고대 숲" |
| `ic_expedition_cliff.xml` | 절벽 + 파도 (색 포함) | 탐험지 "해안 절벽" |

- 탐험지 그림·색·이름은 `ExpeditionDestinations` 표 한 곳에 있다. 탐험지를 더하면 GameConfig id, strings.xml `expedition_{id}`·`expedition_{id}_desc`, 이 표를 함께 더한다(빠지면 단위 테스트가 실패한다).
- 탐험 완료 알림은 부화 알림과 같은 작은 아이콘(`ic_notification`)을 쓴다.

## 시작 화면 · 계정 (FN-SYS-003·004)

직접 그린 벡터(24dp, 모두 tint).

| 파일 | 뜻 | 쓰는 곳 |
|---|---|---|
| `ic_account.xml` | 얼굴 + 어깨 | 시작 화면 [Google로 로그인], 설정 계정 카드 제목, [Google 계정 연결하기] |
| `ic_cloud.xml` | 구름 + 위 화살표 | 기록 고르기 "계정 기록" 카드, [지금 저장하기] |
| `ic_device.xml` | 휴대폰 | 기록 고르기 "이 기기 기록" 카드 |
| `ic_logout.xml` | 문 + 나가는 화살표 | [로그아웃] |

- **출시 전 교체 필요**: [Google로 로그인] 버튼은 Google 의 Sign in with Google 브랜드 가이드(공식 "G" 로고, 버튼 모양·문구)를 따라야 한다.
  지금은 공식 로고 대신 `ic_account` 를 쓴다(D-175). 공식 에셋을 받아 `GoogleSignInButton`(`StartScreen.kt`)의 아이콘만 바꾸면 된다.

## 사운드

> **20단계부터 소리는 `tools/soundgen` 으로 직접 합성한다(명세 14-7).** 명세 14절 키 전체 목록·길이·크기·느낌·검토 상태는
> 자동으로 만들어지는 [`docs/SOUND_LIST.md`](SOUND_LIST.md) 가 기준이고, 듣기는 [`docs/sound_preview.html`](sound_preview.html) 로 한다.
> 22단계부터 앱은 **`core/sound/SoundKey.kt` enum 하나**로 모든 소리를 부른다(파일 이름 문자열을 코드에 쓰지 않음).
> SoundKey ↔ `res/raw` 파일 이름은 단위 테스트(`SoundKeyResourceTest`)와 `tools/soundgen/build.py` 가 함께 검사한다(빠지거나 남으면 실패).

| 구분 | 키(파일) | 연결 방식 |
|---|---|---|
| 공통 UI | ui_tap · ui_back · ui_tab · ui_popup · ui_toggle · ui_soft_error | 디자인 시스템 컴포넌트(큰 버튼, 팝업, 뒤로 가기 바, 하단 탭, 설정 스위치)가 `LocalUiSound` 로 직접 낸다 |
| 그 밖의 효과음·징글·울음 | 명세 14-3·14-4·14-5 전부 | 기능 코드는 `GameEventBus` 로 이벤트만 보내고 `SoundEffectsListener` 가 키를 고른다 |
| 골드·다이아 받기 | coin_get · diamond_get | 리스너가 지갑이 늘어난 것을 보고 낸다(보상이 어디서 왔든 같은 소리) |
| BGM | bgm_main · bgm_runner · bgm_meteor · bgm_quiz | 화면 → `SoundScene`(MAIN·QUIZ·RUNNER·METEOR) → `BgmPlayer` 0.5초 크로스페이드 |
| 목소리 그룹 | voice_chirp · raptor · big · hum · grunt · honk | roar_{id} 를 불러오지 못하면 `assets/voices.json` 의 공룡별 피치로 대신 낸다 |

- 변형 파일: `egg_tap_1~3`·`meteor_hit_1~3` 은 번갈아 + 피치 ±5%, `run_coin_1~3` 은 연속으로 주운 순서(3번째부터 피치가 조금씩 오름).
- `assets/voices.json` 은 `tools/soundgen/build.py` 가 `recipes/roars.toml` 로 만든다(손으로 고치지 않음).
- 형식·길이·크기 규칙은 명세 14-1 / 자동 검사(`tools/soundgen/check.py`)를 따른다.
- 배경 음악은 설정의 BGM ON/OFF·음량을 즉시 따르고, 앱이 화면 밖으로 가면 멈췄다가 돌아오면 같은 자리에서 이어서 튼다.
- 파일이 없으면 SoundManager 가 조용히 넘어간다(디버그 빌드에서만 logcat `SoundManager`/`BgmPlayer` 로그). 앱은 멈추지 않는다.
- 디버그 빌드: 설정 맨 아래 [사운드 테스트] 에서 모든 키·공룡 30종 울음·BGM 전환을 들어 볼 수 있고, 빠진 파일 목록도 보인다.
- 파일 이름은 소문자·숫자·밑줄만 쓸 수 있다(Android 리소스 규칙).
