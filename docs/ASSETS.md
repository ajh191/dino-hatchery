# 에셋 목록 (ASSETS)

지금은 모든 이미지·사운드가 placeholder 이거나 비어 있다. 아래 이름 규칙대로 파일을 넣기만 하면 코드 수정 없이 반영된다.

## 공룡 이미지

| 항목 | 규칙 |
|---|---|
| 위치 | `app/src/main/res/drawable/` (또는 `drawable-nodpi/`) |
| 파일 이름 | `dino_{id}.webp` (권장) / `.png` — `{id}` 는 `dinosaurs.json` 의 `id` (영문 소문자) |
| 권장 해상도 | 512 × 512 px, 정사각형, 투명 배경 |
| 실루엣 | 별도 파일 불필요. 미획득 공룡은 같은 그림에 검은색 ColorFilter 를 씌운다 → 배경이 투명해야 실루엣이 공룡 모양이 된다 |
| 교체 방법 | 같은 이름의 placeholder `dino_{id}.xml` 을 지우고 그림 파일을 넣는다 (같은 이름의 xml 과 png 가 함께 있으면 빌드 오류) |

현재 30종: eoraptor, coelophysis, plateosaurus, herrerasaurus, stegosaurus, archaeopteryx, compsognathus,
kentrosaurus, dilophosaurus, allosaurus, diplodocus, mamenchisaurus, brachiosaurus, velociraptor, iguanodon,
protoceratops, oviraptor, gallimimus, pachycephalosaurus, koreanosaurus, triceratops, ankylosaurus,
parasaurolophus, therizinosaurus, deinonychus, koreaceratops, tyrannosaurus, spinosaurus, giganotosaurus, argentinosaurus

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
달리는 공룡은 도감 그림(`dino_{id}`)을 그대로 쓴다. 그림으로 바꾸고 싶으면 `RunnerDrawing.kt` 의 해당 함수만 바꾸면 된다.

| 파일 | 뜻 | 쓰는 곳 |
|---|---|---|
| `ic_game_runner.xml` | 공룡 발자국 (색 포함) | 로비 "공룡 러닝" 카드 |
| `ic_game_meteor.xml` | 불꼬리 운석 (색 포함) | 로비 "운석 부수기" 카드 |
| `ic_item_hatch_hammer.xml` | 부화 망치 (색 포함) | 결과 팝업 보너스 (나중에 가속 아이템 슬롯에도) |
| `ic_pause.xml` | 일시정지 (tint) | 러너 상단 버튼 |
| `ic_control_jump.xml` | 위 화살표 (tint) | 러너 [점프] 버튼, 시작 안내 |
| `ic_control_slide.xml` | 아래 화살표 (tint) | 러너 [슬라이딩] 버튼, 시작 안내 |

## 사운드

| 키 | 파일 | 쓰는 곳 | 비고 |
|---|---|---|---|
| tap | `res/raw/tap.ogg` | 알 탭 | 아주 짧게(100ms 이하). 초당 10번까지 겹쳐 재생된다 |
| crack | `res/raw/crack.ogg` | 균열 단계가 바뀔 때, 부화 탭 | |
| hatch | `res/raw/hatch.ogg` | 부화 결과 | |
| coin | `res/raw/coin.ogg` | 공룡 러닝 코인 먹기 | 아주 짧게. 코인 줄을 먹으면 빠르게 이어서 난다 |
| jump | `res/raw/jump.ogg` | 공룡 러닝 점프 | |
| fail | `res/raw/fail.ogg` | 공룡 러닝 부딪힘(게임 끝) | 무섭지 않은 "뿅" 같은 소리 권장(아동 대상) |
| roar_{id} | `res/raw/roar_{id}.ogg` | 도감 상세에서 보유한 공룡 그림 터치 | `{id}` 는 공룡 id. 공룡이 튀는 0.9초 동안은 다시 재생하지 않으므로 1초 안팎 권장 |
| bgm_main | `res/raw/bgm_main.ogg` | 메인 BGM (다음 단계) | 반복 재생 |
| bgm_game | `res/raw/bgm_game.ogg` | 미니게임 BGM (다음 단계) | 반복 재생 |

- 형식: OGG(Vorbis) 권장, 효과음 44.1kHz 모노, 1초 이내.
- 파일이 없으면 SoundManager 가 조용히 무시한다(앱이 멈추지 않음).
- 파일 이름은 소문자·숫자·밑줄만 쓸 수 있다(Android 리소스 규칙).
