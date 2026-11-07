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

## 알

이미지 파일이 필요 없다. `EggImage` 가 Canvas 로 등급별 색(3가지 변형)·무늬·균열 3단계를 직접 그린다.

## 사운드

| 키 | 파일 | 쓰는 곳 | 비고 |
|---|---|---|---|
| tap | `res/raw/tap.ogg` | 알 탭 | 아주 짧게(100ms 이하). 초당 10번까지 겹쳐 재생된다 |
| crack | `res/raw/crack.ogg` | 균열 단계가 바뀔 때, 부화 탭 | |
| hatch | `res/raw/hatch.ogg` | 부화 결과 | |
| coin | `res/raw/coin.ogg` | 러너 코인 수집 (다음 단계) | |
| jump | `res/raw/jump.ogg` | 러너 점프 (다음 단계) | |
| fail | `res/raw/fail.ogg` | 미니게임 실패 (다음 단계) | |
| roar_{id} | `res/raw/roar_{id}.ogg` | 도감 상세에서 공룡 터치 (다음 단계) | `{id}` 는 공룡 id |
| bgm_main | `res/raw/bgm_main.ogg` | 메인 BGM (다음 단계) | 반복 재생 |
| bgm_game | `res/raw/bgm_game.ogg` | 미니게임 BGM (다음 단계) | 반복 재생 |

- 형식: OGG(Vorbis) 권장, 효과음 44.1kHz 모노, 1초 이내.
- 파일이 없으면 SoundManager 가 조용히 무시한다(앱이 멈추지 않음).
- 파일 이름은 소문자·숫자·밑줄만 쓸 수 있다(Android 리소스 규칙).
