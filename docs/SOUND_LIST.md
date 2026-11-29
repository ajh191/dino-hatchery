# 소리 목록 (SOUND_LIST)

> 이 파일은 `tools/soundgen/build.py` 가 자동으로 만든다. 손으로 고치지 말고 레시피(`tools/soundgen/recipes`, `songs`)나
> 검토 기록(`tools/soundgen/review.toml`)을 고친 뒤 `python tools/soundgen/build.py` 를 다시 돌린다.

- 파일: `app/src/main/res/raw/{키}.ogg` (OGG Vorbis 44.1kHz). 만든 소리 112개, 검사 실패 0개.
- 출처: 모든 소리는 **tools/soundgen 자체 제작** (코드로 합성·작곡). 외부 사운드 파일·샘플·사운드 팩은 쓰지 않았다.
- 크기: 최고점(dBFS)과 평균 크기(들리는 부분의 K 가중 평균, dB). 효과음·징글·울음은 모두 같은 목표 크기 ±3dB 로 맞춘다.
- BGM: 스테레오 끊김 없는 루프(두 바퀴 연주 → 두 번째 바퀴만). 크기는 통합 LUFS(-16 ±1), 비트레이트는 가변(평균 kbps).
  검사의 '이음새' 숫자 = 루프 끝 → 처음의 샘플 변화 ÷ 그 앞뒤 50ms 안의 가장 큰 변화 (1.5 넘으면 실패, 작을수록 매끄러움).
  악보 맨 위 주석에 분위기 · 템포 · 조 · 구성 · 화음 진행이 있다. 이음새는 `docs/sound_seams/` 조각(끝 4초 → 처음 4초)으로 들어 본다.
- 검토: 에이전트는 소리를 들을 수 없어서 숫자로만 검사했다. 사람이 `docs/sound_preview.html` 로 듣고 `review.toml` 에 적는다.

## 공통 UI

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `ui_tap` | 버튼 누르기 | 0.05초 | 최고점 -14.6 dBFS · 평균 -22.0 dB · 4 KB | 짧고 가벼운 '톡'. 살짝 위로 올라가요 | `tools/soundgen/recipes/sfx.toml [ui_tap]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ui_back` | 뒤로 가기·닫기 | 0.07초 | 최고점 -11.5 dBFS · 평균 -21.6 dB · 5 KB | '톡' 하고 살짝 내려가요. 닫히는 느낌 | `tools/soundgen/recipes/sfx.toml [ui_back]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ui_tab` | 하단 탭 바꾸기 | 0.10초 | 최고점 -9.0 dBFS · 평균 -21.3 dB · 5 KB | 두 음이 빠르게 '띵똥', 화면이 바뀌는 느낌 | `tools/soundgen/recipes/sfx.toml [ui_tab]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ui_popup` | 팝업이 열릴 때 | 0.16초 | 최고점 -7.4 dBFS · 평균 -21.1 dB · 5 KB | '뿅' 하고 부드럽게 올라가며 열려요 | `tools/soundgen/recipes/sfx.toml [ui_popup]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ui_toggle` | 설정 스위치 켜고 끄기 | 0.09초 | 최고점 -7.9 dBFS · 평균 -21.5 dB · 5 KB | 작은 '딸깍' 두 번, 두 번째가 조금 높아요 | `tools/soundgen/recipes/sfx.toml [ui_toggle]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ui_soft_error` | 재화 부족 같은 안내 (꾸중처럼 들리지 않게) | 0.30초 | 최고점 -9.9 dBFS · 평균 -20.9 dB · 6 KB | 부드러운 '뿌웅~' 두 음이 살짝 내려가요. 꾸중 같지 않게 동글동글 | `tools/soundgen/recipes/sfx.toml [ui_soft_error]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 재화·보상

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `coin_get` | 골드 받기 (카운트업 동안 짧게 반복 가능) | 0.18초 | 최고점 -8.4 dBFS · 평균 -21.1 dB · 5 KB | 맑은 두 음이 '띵-딩' 올라가요 (장3도) | `tools/soundgen/recipes/sfx.toml [coin_get]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `diamond_get` | 다이아 받기 | 0.45초 | 최고점 -10.2 dBFS · 평균 -21.0 dB · 7 KB | 빠르게 올라가는 '띠리리링' + 반짝이는 떨림 | `tools/soundgen/recipes/sfx.toml [diamond_get]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `reward_claim` | [받기]·[보상 받기] 버튼 | 0.50초 | 최고점 -11.2 dBFS · 평균 -21.0 dB · 8 KB | '짠!' 하고 도-미-솔-도로 올라가 밝게 머물러요 | `tools/soundgen/recipes/sfx.toml [reward_claim]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `purchase_ok` | 상점에서 알·아이템 구매 완료 | 0.38초 | 최고점 -8.3 dBFS · 평균 -21.0 dB · 8 KB | '띠링~' 두 음 + 작은 반짝 마무리. 샀어요! | `tools/soundgen/recipes/sfx.toml [purchase_ok]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 부화장

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `egg_tap_1` | 알 두드리기 (변형 1, 피치 ±5% 랜덤) | 0.06초 | 최고점 -10.5 dBFS · 평균 -21.7 dB · 5 KB | 알을 '톡' 두드려요 (변형 1, 가장 낮게) | `tools/soundgen/recipes/sfx.toml [egg_tap_1]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `egg_tap_2` | 알 두드리기 (변형 2) | 0.06초 | 최고점 -10.7 dBFS · 평균 -21.7 dB · 5 KB | 알을 '톡' 두드려요 (변형 2, 조금 높게) | `tools/soundgen/recipes/sfx.toml [egg_tap_2]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `egg_tap_3` | 알 두드리기 (변형 3) | 0.06초 | 최고점 -10.9 dBFS · 평균 -21.6 dB · 5 KB | 알을 '톡' 두드려요 (변형 3, 가장 높게) | `tools/soundgen/recipes/sfx.toml [egg_tap_3]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `egg_crack_1` | 균열 1단계 진입 (33%) | 0.16초 | 최고점 -10.6 dBFS · 평균 -21.5 dB · 5 KB | 작은 '빠직' + 블립. 금이 하나 갔어요 | `tools/soundgen/recipes/sfx.toml [egg_crack_1]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `egg_crack_2` | 균열 2단계 진입 (66%) | 0.26초 | 최고점 -8.3 dBFS · 평균 -20.1 dB · 6 KB | '빠지직' 두 번 + 블립. 1단계보다 조금 크고 길어요 | `tools/soundgen/recipes/sfx.toml [egg_crack_2]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `egg_hatch` | 알이 깨지는 순간 (다음에 jingle_hatch_* ) | 0.62초 | 최고점 -9.0 dBFS · 평균 -21.0 dB · 9 KB | 부드러운 '퐁!' 다음 위로 올라가는 짧은 '띠리링' | `tools/soundgen/recipes/sfx.toml [egg_hatch]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `egg_place` | 부화대에 알 올리기 | 0.14초 | 최고점 -10.3 dBFS · 평균 -22.0 dB · 5 KB | 알을 살포시 '톡' 내려놓아요 | `tools/soundgen/recipes/sfx.toml [egg_place]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `item_auto_hammer` | 자동 망치 사용 (동작 중에는 작게 반복) | 0.30초 | 최고점 -11.1 dBFS · 평균 -24.2 dB · 6 KB | 가벼운 '톡톡톡'. 반복돼도 거슬리지 않게 작게 | `tools/soundgen/recipes/sfx.toml [item_auto_hammer]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `item_potion` | 부화 물약 사용 | 0.48초 | 최고점 -8.5 dBFS · 평균 -21.0 dB · 7 KB | '보글보글' 거품이 올라와요 | `tools/soundgen/recipes/sfx.toml [item_potion]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `item_hatch_hammer` | 부화 망치 사용 | 0.42초 | 최고점 -6.4 dBFS · 평균 -21.0 dB · 6 KB | 묵직하고 둥근 '쿵!' (고음 없이) | `tools/soundgen/recipes/sfx.toml [item_hatch_hammer]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 도감

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `dex_card_open` | 공룡 상세 열기 | 0.32초 | 최고점 -9.4 dBFS · 평균 -21.0 dB · 6 KB | '스윽' 카드가 넘어가고 '띠링' 반짝 | `tools/soundgen/recipes/sfx.toml [dex_card_open]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 공룡 러닝

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `run_jump` | 점프 | 0.16초 | 최고점 -8.2 dBFS · 평균 -21.1 dB · 6 KB | '뿅' 하고 위로 미끄러져 올라가요 | `tools/soundgen/recipes/sfx.toml [run_jump]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_double_jump` | 2단 점프 | 0.18초 | 최고점 -8.8 dBFS · 평균 -21.2 dB · 6 KB | 점프보다 한 번 더 높게 '뿅뿅' | `tools/soundgen/recipes/sfx.toml [run_double_jump]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_land` | 착지 (아주 작게) | 0.06초 | 최고점 -15.7 dBFS · 평균 -27.4 dB · 4 KB | 아주 작은 '툭' 착지 | `tools/soundgen/recipes/sfx.toml [run_land]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_slide` | 슬라이딩 | 0.26초 | 최고점 -8.7 dBFS · 평균 -21.3 dB · 6 KB | 모래 위를 '스슥' 미끄러져요 | `tools/soundgen/recipes/sfx.toml [run_slide]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_coin_1` | 코인 줍기 (연속 1번째) | 0.12초 | 최고점 -8.1 dBFS · 평균 -21.2 dB · 5 KB | 맑은 '띵-딩' (연속 1번째) | `tools/soundgen/recipes/sfx.toml [run_coin_1]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_coin_2` | 코인 줍기 (연속 2번째, 조금 높게) | 0.12초 | 최고점 -8.0 dBFS · 평균 -21.4 dB · 5 KB | '띵-딩' 조금 더 높게 (연속 2번째) | `tools/soundgen/recipes/sfx.toml [run_coin_2]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_coin_3` | 코인 줍기 (연속 3번째 이후, 더 높게) | 0.12초 | 최고점 -8.2 dBFS · 평균 -21.2 dB · 5 KB | '띵-딩' 가장 높게 (연속 3번째 이후) | `tools/soundgen/recipes/sfx.toml [run_coin_3]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_item` | 나뭇잎·알 같은 보너스 아이템 줍기 | 0.26초 | 최고점 -11.1 dBFS · 평균 -21.1 dB · 6 KB | 빠른 '띠리링' 상승. 좋은 걸 주웠어요 | `tools/soundgen/recipes/sfx.toml [run_item]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_hit` | 장애물에 부딪힘 | 0.24초 | 최고점 -7.6 dBFS · 평균 -21.1 dB · 5 KB | 둥근 '쿵'. 무섭지 않게 고음 없이 | `tools/soundgen/recipes/sfx.toml [run_hit]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `run_break` | 능력으로 장애물을 부숨 | 0.30초 | 최고점 -6.7 dBFS · 평균 -21.3 dB · 6 KB | '와르르' 장애물이 작게 부서져요 | `tools/soundgen/recipes/sfx.toml [run_break]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 운석 부수기

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `meteor_hit_1` | 운석 두드리기 (변형 1) | 0.08초 | 최고점 -10.2 dBFS · 평균 -21.5 dB · 5 KB | 단단한 운석을 '퉁' (변형 1) | `tools/soundgen/recipes/sfx.toml [meteor_hit_1]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `meteor_hit_2` | 운석 두드리기 (변형 2) | 0.08초 | 최고점 -9.7 dBFS · 평균 -21.6 dB · 5 KB | 단단한 운석을 '퉁' (변형 2, 조금 높게) | `tools/soundgen/recipes/sfx.toml [meteor_hit_2]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `meteor_hit_3` | 운석 두드리기 (변형 3) | 0.08초 | 최고점 -9.5 dBFS · 평균 -21.5 dB · 5 KB | 단단한 운석을 '퉁' (변형 3, 가장 높게) | `tools/soundgen/recipes/sfx.toml [meteor_hit_3]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `meteor_crack` | 운석 균열 단계가 바뀔 때 | 0.18초 | 최고점 -10.0 dBFS · 평균 -21.4 dB · 5 KB | '쩌적' 운석에 금이 가요 | `tools/soundgen/recipes/sfx.toml [meteor_crack]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `meteor_break` | 운석이 부서짐 (성공) | 0.75초 | 최고점 -8.7 dBFS · 평균 -21.0 dB · 10 KB | '콰르릉~' 부서지고 반짝 '띠리링'. 신나는 성공 | `tools/soundgen/recipes/sfx.toml [meteor_break]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `timer_tick` | 마지막 3초, 1초마다 | 0.03초 | 최고점 -14.5 dBFS · 평균 -24.2 dB · 4 KB | 작고 부드러운 '똑'. 놀라지 않게 | `tools/soundgen/recipes/sfx.toml [timer_tick]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `helper_tap` | HELPER 보너스로 공룡이 대신 두드림 (meteor_hit 보다 작게) | 0.06초 | 최고점 -13.8 dBFS · 평균 -25.7 dB · 4 KB | 공룡이 대신 '통' (운석 두드리기보다 작게) | `tools/soundgen/recipes/sfx.toml [helper_tap]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `meteor_weak_hit` | WEAK_SPOT 약점 명중 (맑고 경쾌하게) | 0.22초 | 최고점 -6.9 dBFS · 평균 -21.1 dB · 5 KB | 약점 명중! 맑고 경쾌한 '팅-띵' | `tools/soundgen/recipes/sfx.toml [meteor_weak_hit]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `meteor_combo` | COMBO 단계가 오를 때 (10번째·20번째 탭) | 0.30초 | 최고점 -10.7 dBFS · 평균 -21.0 dB · 6 KB | 콤보 단계가 올라요! 빠르게 오르는 세 음 '또로링' | `tools/soundgen/recipes/sfx.toml [meteor_combo]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `meteor_finisher` | FINISHER 마무리 구간 시작 (운석이 반짝일 때) | 0.60초 | 최고점 -10.0 dBFS · 평균 -21.0 dB · 9 KB | 운석이 반짝! 마무리 구간을 알리는 부드러운 반짝이 '샤라랑' | `tools/soundgen/recipes/sfx.toml [meteor_finisher]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 특수 능력

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `ability_ready` | 능력 버튼 쿨타임이 다 참 | 0.32초 | 최고점 -9.4 dBFS · 평균 -21.1 dB · 6 KB | '반짝!' 높은 세 음. 능력을 쓸 수 있어요 | `tools/soundgen/recipes/sfx.toml [ability_ready]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_use` | 능력 사용 (전용 소리가 없을 때) | 0.26초 | 최고점 -10.2 dBFS · 평균 -21.0 dB · 7 KB | '슈웅' 하고 힘차게 올라가요 | `tools/soundgen/recipes/sfx.toml [ability_use]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `shield_on` | 보호막이 생김 | 0.42초 | 최고점 -8.4 dBFS · 평균 -20.9 dB · 8 KB | '우웅~' 보호막이 둥글게 감싸요 | `tools/soundgen/recipes/sfx.toml [shield_on]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `shield_break` | 보호막이 충돌을 막고 사라짐 | 0.36초 | 최고점 -6.4 dBFS · 평균 -21.0 dB · 7 KB | '팅~' 보호막이 막아 주고 사라져요 (유리처럼 날카롭지 않게) | `tools/soundgen/recipes/sfx.toml [shield_break]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `revive` | 부활 (REVIVE) | 0.62초 | 최고점 -9.9 dBFS · 평균 -21.0 dB · 9 KB | '띠리리리링~' 쭉 올라가며 다시 일어나요 | `tools/soundgen/recipes/sfx.toml [revive]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_charge` | 돌진 (CHARGE) | 0.46초 | 최고점 -9.8 dBFS · 평균 -21.0 dB · 8 KB | '부우웅-' 바람을 가르며 돌진 | `tools/soundgen/recipes/sfx.toml [ability_charge]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_roar` | 포효·발구름 (CLEAR_SCREEN) | 0.60초 | 최고점 -10.1 dBFS · 평균 -21.0 dB · 9 KB | '우와앙~' 둥근 포효. 무섭지 않게 끝이 동글 | `tools/soundgen/recipes/sfx.toml [ability_roar]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_dig` | 땅굴 (DIG) | 0.46초 | 최고점 -8.6 dBFS · 평균 -21.1 dB · 7 KB | '파박파박' 흙을 파고 '쏙' 들어가요 | `tools/soundgen/recipes/sfx.toml [ability_dig]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_glide` | 활공 (GLIDE) | 1.00초 | 최고점 -6.6 dBFS · 평균 -21.1 dB · 12 KB | '휘이잉~' 부드러운 바람 소리 | `tools/soundgen/recipes/sfx.toml [ability_glide]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_magnet` | 자석 (MAGNET) | 0.50초 | 최고점 -6.0 dBFS · 평균 -21.0 dB · 9 KB | '우잉우잉' 코인을 끌어당겨요 | `tools/soundgen/recipes/sfx.toml [ability_magnet]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_slow` | 느려짐 (SLOW_TIME) | 0.62초 | 최고점 -8.8 dBFS · 평균 -21.0 dB · 10 KB | '뿌우우웅~' 천천히 내려가요. 시간이 느려져요 | `tools/soundgen/recipes/sfx.toml [ability_slow]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_smash` | 꼬리·엄지로 치기 (SMASH_FRONT) | 0.20초 | 최고점 -9.9 dBFS · 평균 -21.3 dB · 5 KB | '탁!' 꼬리·엄지로 쳐 내요 | `tools/soundgen/recipes/sfx.toml [ability_smash]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `ability_stomp` | 밟기 (STOMP) | 0.30초 | 최고점 -6.8 dBFS · 평균 -21.1 dB · 7 KB | '쿵' 밟고 '뿅' 튕겨 올라가요 | `tools/soundgen/recipes/sfx.toml [ability_stomp]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 퀴즈·미션·탐험

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `quiz_correct` | 오늘의 퀴즈 정답 | 0.55초 | 최고점 -9.1 dBFS · 평균 -21.0 dB · 9 KB | '딩동댕~' 밝게 올라가요 | `tools/soundgen/recipes/sfx.toml [quiz_correct]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `quiz_wrong` | 오늘의 퀴즈 오답 (실망스럽지 않게) | 0.30초 | 최고점 -10.6 dBFS · 평균 -21.0 dB · 6 KB | 짧고 가벼운 '뿅뿅'. 두 음이 살짝 내려가지만 밝은 음색 | `tools/soundgen/recipes/sfx.toml [quiz_wrong]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `mission_done` | 미션이 완료되는 순간 | 0.32초 | 최고점 -9.1 dBFS · 평균 -21.0 dB · 6 KB | '띵~똥' 완료! 다섯 음 뛰어 올라가요 | `tools/soundgen/recipes/sfx.toml [mission_done]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `expedition_go` | 탐험대 출발 | 0.62초 | 최고점 -11.3 dBFS · 평균 -21.0 dB · 9 KB | '빰-빰-빰빠!' 힘차게 출발 | `tools/soundgen/recipes/sfx.toml [expedition_go]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `expedition_back` | 탐험 완료 보상 받기 | 0.72초 | 최고점 -10.0 dBFS · 평균 -21.0 dB · 10 KB | '띠리링~ 띠리링' 보물을 들고 돌아왔어요 | `tools/soundgen/recipes/sfx.toml [expedition_back]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 호감도

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `pet_stroke` | 도감에서 공룡 쓰다듬기 (부드럽고 간지럽게) | 0.50초 | 최고점 -11.1 dBFS · 평균 -20.9 dB · 8 KB | '사르르~ 간질간질' 부드럽게 쓰다듬어요. 바람 같은 손길 + 높아지는 작은 떨림 | `tools/soundgen/recipes/sfx.toml [pet_stroke]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-29 처음 만듦 (16절 호감도) | 통과 |
| `snack_eat` | 간식을 먹음 (냠냠) | 0.36초 | 최고점 -6.7 dBFS · 평균 -21.0 dB · 7 KB | '냠냠' 두 번 맛있게 먹어요. 통통 튀는 작은 블립 두 개 | `tools/soundgen/recipes/sfx.toml [snack_eat]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-29 처음 만듦 (16절 호감도) | 통과 |
| `snack_no` | 식성에 맞지 않는 간식을 안 먹음 (짧고 부드럽게, 혼내는 느낌 없이) | 0.32초 | 최고점 -11.0 dBFS · 평균 -21.0 dB · 7 KB | '응응~' 고개를 살랑 저어요. 짧고 부드럽게, 혼내는 느낌 없이 옆으로 두 번 | `tools/soundgen/recipes/sfx.toml [snack_no]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-29 처음 만듦 (16절 호감도) | 통과 |

## 짧은 음악(징글)

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `jingle_hatch_common` | 일반 공룡 부화 공개 | 1.48초 | 최고점 -11.0 dBFS · 평균 -21.0 dB · 14 KB | 도-미-솔-라 짧게 올라가 '짠!' 하고 도에 머물러요 | `tools/soundgen/songs/jingle_hatch_common.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_hatch_rare` | 희귀 공룡 부화 공개 | 2.35초 | 최고점 -11.0 dBFS · 평균 -21.0 dB · 22 KB | 솔-도-미-솔로 뛰어올라 화음과 함께 '미~' 높게 마무리 | `tools/soundgen/songs/jingle_hatch_rare.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_hatch_legendary` | 전설 공룡 부화 공개 (가장 화려하게, 약 4초) | 3.95초 | 최고점 -10.2 dBFS · 평균 -21.0 dB · 37 KB | '두루루루' 작은 북 굴리기 다음 '빰-빠빠 빰!' 팡파르가 화음과 함께 높이 올라가요 | `tools/soundgen/songs/jingle_hatch_legendary.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_new_dino` | 처음 만난 공룡 [NEW!] | 1.59초 | 최고점 -11.0 dBFS · 평균 -21.0 dB · 15 KB | '미솔미솔' 통통 튀다가 '라-도-라-레!' 반짝 물음표처럼 끝나요 | `tools/soundgen/songs/jingle_new_dino.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_result_good` | 미니게임 결과 (운석 성공·러닝 종료) | 1.95초 | 최고점 -9.8 dBFS · 평균 -21.0 dB · 19 KB | 도-미-솔-미 '잘했어요!' 하고 밝게 도로 끝나요 | `tools/soundgen/songs/jingle_result_good.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_result_try` | 운석 부수기 실패 ("다시 해 볼까?") | 2.35초 | 최고점 -11.3 dBFS · 평균 -21.0 dB · 23 KB | '미레도레~ 도-레?' 가볍게 흔들리다 '다시 해 볼까?' 하고 물어보듯 끝나요 | `tools/soundgen/songs/jingle_result_try.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_milestone` | 러닝 기록 달성 | 1.85초 | 최고점 -12.0 dBFS · 평균 -21.0 dB · 17 KB | '솔라솔라' 신나게 떨다가 '도-레-미!' 높이 뛰어올라요 | `tools/soundgen/songs/jingle_milestone.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_collection` | 도감 컬렉션 보상 달성 | 2.92초 | 최고점 -11.8 dBFS · 평균 -21.0 dB · 26 KB | 도-레-미-솔 차곡차곡 모아서 '라~ 솔라 도!' 하고 완성해요 | `tools/soundgen/songs/jingle_collection.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_all_missions` | 일일 미션 3개 모두 완료 보너스 | 2.75초 | 최고점 -10.8 dBFS · 평균 -21.0 dB · 24 KB | '미솔라도' 빠르게 올라가 '라도레도 미~ 레미 솔!' 신나게 축하해요 | `tools/soundgen/songs/jingle_all_missions.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `jingle_affection_up` | 호감도 하트 단계 상승 (약 2초) | 2.35초 | 최고점 -11.9 dBFS · 평균 -21.0 dB · 22 KB | '미-솔-도 솔-라-도~ 미!' 하트가 하나 더 차오르듯 따뜻하게 올라가요 | `tools/soundgen/songs/jingle_affection_up.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-29 처음 만듦 (16절 호감도) | 통과 |

## 목소리 그룹(울음소리 대신 재생)

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `voice_chirp` | roar 파일을 못 불러올 때 공룡별 피치로 대신 재생 (chirp 그룹) | 0.60초 | 최고점 -15.3 dBFS · 평균 -21.0 dB · 9 KB | 높고 짧은 '삐약' 두 마디 | `tools/soundgen/recipes/roars.toml [groups.chirp]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `voice_raptor` | roar 파일을 못 불러올 때 공룡별 피치로 대신 재생 (raptor 그룹) | 0.70초 | 최고점 -8.9 dBFS · 평균 -21.0 dB · 10 KB | 빠르게 떨리는 가운데 음 '끼루룩' | `tools/soundgen/recipes/roars.toml [groups.raptor]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `voice_big` | roar 파일을 못 불러올 때 공룡별 피치로 대신 재생 (big 그룹) | 1.00초 | 최고점 -9.9 dBFS · 평균 -21.0 dB · 20 KB | 낮고 동그란 '그르릉~' | `tools/soundgen/recipes/roars.toml [groups.big]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `voice_hum` | roar 파일을 못 불러올 때 공룡별 피치로 대신 재생 (hum 그룹) | 1.10초 | 최고점 -12.6 dBFS · 평균 -21.0 dB · 12 KB | 아주 낮고 긴 '우우웅~' | `tools/soundgen/recipes/roars.toml [groups.hum]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `voice_grunt` | roar 파일을 못 불러올 때 공룡별 피치로 대신 재생 (grunt 그룹) | 0.55초 | 최고점 -12.7 dBFS · 평균 -20.9 dB · 8 KB | 짧고 탁한 '흥! 끙!' | `tools/soundgen/recipes/roars.toml [groups.grunt]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `voice_honk` | roar 파일을 못 불러올 때 공룡별 피치로 대신 재생 (honk 그룹) | 0.70초 | 최고점 -9.6 dBFS · 평균 -21.0 dB · 11 KB | 코맹맹이 나팔 '뿌우~ 꽥' | `tools/soundgen/recipes/roars.toml [groups.honk]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 공룡 울음소리

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `roar_eoraptor` | 도감 상세에서 공룡 터치·부화 공개 | 0.60초 | 최고점 -12.4 dBFS · 평균 -21.0 dB · 9 KB | 고개를 갸웃하는 '쀼잇?' 두 마디 | `tools/soundgen/recipes/roars.toml [species.eoraptor]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_coelophysis` | 도감 상세에서 공룡 터치·부화 공개 | 0.60초 | 최고점 -10.5 dBFS · 평균 -21.0 dB · 9 KB | 가늘고 재빠른 '끼릭-끼릭' | `tools/soundgen/recipes/roars.toml [species.coelophysis]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_plateosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.90초 | 최고점 -11.7 dBFS · 평균 -20.9 dB · 10 KB | 느긋한 '음-음~' 두 마디 | `tools/soundgen/recipes/roars.toml [species.plateosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_herrerasaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.70초 | 최고점 -8.8 dBFS · 평균 -21.0 dB · 11 KB | 가슴을 편 '크르르륵' 한 번 | `tools/soundgen/recipes/roars.toml [species.herrerasaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_stegosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.60초 | 최고점 -12.0 dBFS · 평균 -20.9 dB · 9 KB | 수줍은 덩치의 '흐응-흥' | `tools/soundgen/recipes/roars.toml [species.stegosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_archaeopteryx` | 도감 상세에서 공룡 터치·부화 공개 | 0.55초 | 최고점 -15.0 dBFS · 평균 -21.0 dB · 9 KB | 가장 높고 작은 '삐삐삐' 세 번 (날갯짓 연습) | `tools/soundgen/recipes/roars.toml [species.archaeopteryx]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_compsognathus` | 도감 상세에서 공룡 터치·부화 공개 | 0.52초 | 최고점 -12.0 dBFS · 평균 -21.0 dB · 8 KB | 통통 튀는 '삐약!' 끝이 올라가요 | `tools/soundgen/recipes/roars.toml [species.compsognathus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_kentrosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.52초 | 최고점 -13.3 dBFS · 평균 -20.9 dB · 8 KB | 씩씩한 '홍! 홍!' 두 번째가 높아요 | `tools/soundgen/recipes/roars.toml [species.kentrosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_dilophosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.80초 | 최고점 -9.4 dBFS · 평균 -21.0 dB · 11 KB | 볏을 뽐내는 '꾸루-루!' 끝이 올라가요 | `tools/soundgen/recipes/roars.toml [species.dilophosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_allosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.90초 | 최고점 -9.1 dBFS · 평균 -21.0 dB · 17 KB | 듬직한 대장의 '그르-릉' 두 마디 | `tools/soundgen/recipes/roars.toml [species.allosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_diplodocus` | 도감 상세에서 공룡 터치·부화 공개 | 1.20초 | 최고점 -13.5 dBFS · 평균 -21.0 dB · 19 KB | 길게 올라가는 '우우웅~' | `tools/soundgen/recipes/roars.toml [species.diplodocus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_mamenchisaurus` | 도감 상세에서 공룡 터치·부화 공개 | 1.10초 | 최고점 -12.8 dBFS · 평균 -21.0 dB · 11 KB | 높은 잎을 보는 '오-우~' 내려가요 | `tools/soundgen/recipes/roars.toml [species.mamenchisaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_brachiosaurus` | 도감 상세에서 공룡 터치·부화 공개 (전설: 길고 풍성하게) | 1.40초 | 최고점 -9.6 dBFS · 평균 -21.0 dB · 13 KB | 웅장하고 다정한 '오-우웅~' + 5도 화음 (전설) | `tools/soundgen/recipes/roars.toml [species.brachiosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_velociraptor` | 도감 상세에서 공룡 터치·부화 공개 | 0.65초 | 최고점 -13.0 dBFS · 평균 -21.0 dB · 9 KB | 밝고 용감한 '짹-짹!' (주인공) | `tools/soundgen/recipes/roars.toml [species.velociraptor]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_iguanodon` | 도감 상세에서 공룡 터치·부화 공개 | 0.70초 | 최고점 -9.3 dBFS · 평균 -21.0 dB · 12 KB | 친절한 큰형의 '뿌-우' | `tools/soundgen/recipes/roars.toml [species.iguanodon]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_protoceratops` | 도감 상세에서 공룡 터치·부화 공개 | 0.52초 | 최고점 -13.7 dBFS · 평균 -20.9 dB · 8 KB | 수줍은 꼬마의 '흥-힝?' 끝이 올라가요 | `tools/soundgen/recipes/roars.toml [species.protoceratops]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_oviraptor` | 도감 상세에서 공룡 터치·부화 공개 | 0.75초 | 최고점 -13.0 dBFS · 평균 -20.9 dB · 9 KB | 다정한 '구구구' (알을 품는 부모) | `tools/soundgen/recipes/roars.toml [species.oviraptor]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_gallimimus` | 도감 상세에서 공룡 터치·부화 공개 | 0.70초 | 최고점 -11.0 dBFS · 평균 -21.0 dB · 10 KB | 타조처럼 '꾸욱-꾸욱' 달리기 선수 | `tools/soundgen/recipes/roars.toml [species.gallimimus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_pachycephalosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.55초 | 최고점 -13.4 dBFS · 평균 -20.9 dB · 9 KB | 고집쟁이의 '흐흥!' 한 번, 끝이 올라가요 | `tools/soundgen/recipes/roars.toml [species.pachycephalosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_koreanosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.60초 | 최고점 -10.0 dBFS · 평균 -20.9 dB · 9 KB | 부지런한 땅 파기 대장의 '꽥꽥꽥' (우리나라 공룡) | `tools/soundgen/recipes/roars.toml [species.koreanosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_triceratops` | 도감 상세에서 공룡 터치·부화 공개 | 0.65초 | 최고점 -12.7 dBFS · 평균 -20.9 dB · 9 KB | 든든한 친구의 '하-흥!' | `tools/soundgen/recipes/roars.toml [species.triceratops]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_ankylosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.52초 | 최고점 -13.2 dBFS · 평균 -20.9 dB · 8 KB | 느리지만 단단한 낮은 '흐응~' 한 번 | `tools/soundgen/recipes/roars.toml [species.ankylosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_parasaurolophus` | 도감 상세에서 공룡 터치·부화 공개 | 1.30초 | 최고점 -10.1 dBFS · 평균 -21.0 dB · 21 KB | 볏 울림처럼 길고 낮은 나팔 '뿌우우~~' | `tools/soundgen/recipes/roars.toml [species.parasaurolophus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_therizinosaurus` | 도감 상세에서 공룡 터치·부화 공개 | 0.80초 | 최고점 -11.0 dBFS · 평균 -21.0 dB · 11 KB | 순한 초식 공룡의 '뽀-오~' 끝이 올라가요 | `tools/soundgen/recipes/roars.toml [species.therizinosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_deinonychus` | 도감 상세에서 공룡 터치·부화 공개 | 0.75초 | 최고점 -9.2 dBFS · 평균 -21.0 dB · 11 KB | 진지한 형의 '크륵-크륵-크륵' 세 번 | `tools/soundgen/recipes/roars.toml [species.deinonychus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_koreaceratops` | 도감 상세에서 공룡 터치·부화 공개 | 0.60초 | 최고점 -14.1 dBFS · 평균 -20.9 dB · 8 KB | 물놀이 좋아하는 '퐁-퐁-퐁' 물방울처럼 (우리나라 공룡) | `tools/soundgen/recipes/roars.toml [species.koreaceratops]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_tyrannosaurus` | 도감 상세에서 공룡 터치·부화 공개 (전설: 길고 풍성하게) | 1.35초 | 최고점 -8.4 dBFS · 평균 -21.0 dB · 15 KB | 웃는 왕의 '그르르~앙' 길게. 위에 한 옥타브 높은 음이 겹쳐 귀여워요 (전설) | `tools/soundgen/recipes/roars.toml [species.tyrannosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_spinosaurus` | 도감 상세에서 공룡 터치·부화 공개 (전설: 길고 풍성하게) | 1.40초 | 최고점 -7.6 dBFS · 평균 -20.9 dB · 16 KB | 물가 수영 선수의 '부르르-릉' 물방울처럼 떨려요 (전설) | `tools/soundgen/recipes/roars.toml [species.spinosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_giganotosaurus` | 도감 상세에서 공룡 터치·부화 공개 (전설: 길고 풍성하게) | 1.30초 | 최고점 -10.3 dBFS · 평균 -21.0 dB · 14 KB | 남쪽 대륙 거인의 '우르-릉' 내려가는 두 마디 + 5도 화음 (전설) | `tools/soundgen/recipes/roars.toml [species.giganotosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |
| `roar_argentinosaurus` | 도감 상세에서 공룡 터치·부화 공개 (전설: 길고 풍성하게) | 1.50초 | 최고점 -12.9 dBFS · 평균 -21.0 dB · 14 KB | 느긋한 거인의 아주 낮고 긴 '우~~웅' + 옥타브 위 음 (전설) | `tools/soundgen/recipes/roars.toml [species.argentinosaurus]` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 |

## 배경 음악(BGM)

| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |
|---|---|---|---|---|---|---|---|---|---|
| `bgm_main` | 부화장·도감·상점·탐험 공용(시작 화면은 음악 없음) | 76.80초 | 최고점 -5.0 dBFS · -15.9 LUFS · 1,075 KB (115 kbps) | 느긋하고 밝은 다장조. 노래하듯 긴 멜로디와 '쿵짝' 반주, 가운데(B)에서 화음이 넓게 펼쳐져요 | `tools/soundgen/songs/bgm_main.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 (이음새 0.01) |
| `bgm_runner` | 공룡 러닝 | 82.29초 | 최고점 -4.8 dBFS · -15.9 LUFS · 1,254 KB (125 kbps) | 빠르고 경쾌한 사장조. 통통 뛰는 8분음표 베이스 위로 엇박 멜로디가 튀어나와요. 가운데(C)에서 잠깐 숨 고르기 | `tools/soundgen/songs/bgm_runner.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 (이음새 0.09) |
| `bgm_meteor` | 운석 부수기 | 32.00초 | 최고점 -6.8 dBFS · -15.9 LUFS · 499 KB (128 kbps) | 첫 박부터 두다다다 달리는 라장조. 8분음표 멜로디와 펌프질하는 화음으로 짧고 신나게 | `tools/soundgen/songs/bgm_meteor.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 (이음새 0.02) |
| `bgm_quiz` | 오늘의 퀴즈 | 68.57초 | 최고점 -3.8 dBFS · -16.5 LUFS · 1,110 KB (133 kbps) | 조용히 생각하는 바장조. 또르르 흐르는 분산화음 위에 느린 멜로디가 묻듯이 이어져요. 드럼은 거의 없어요 | `tools/soundgen/songs/bgm_quiz.toml` | tools/soundgen 자체 제작 | 듣기 확인 전 | 2026-11-23 처음 만듦 | 통과 (이음새 0.41) |
