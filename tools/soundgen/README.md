# tools/soundgen — 게임 소리 직접 만들기

공룡알 부화장의 효과음·징글·공룡 울음소리를 **코드로 합성·작곡**하는 개발용 도구예요(명세 14절 [14-7]).
외부 사운드 파일·샘플은 쓰지 않아요. 레시피(텍스트)가 원본이고, `app/src/main/res/raw/*.ogg` 는 결과물이에요.
OGG 를 직접 고치지 말고 레시피를 고친 뒤 다시 만들어요. 이 폴더는 앱 APK 에 들어가지 않아요.

- 효과음 62개 · 징글 10개 · 목소리 그룹 6개 · 공룡 울음 30개 · BGM 4곡 = 112개
- 키마다 시드가 고정이라 다시 만들어도 **바이트까지 똑같은 파일**이 나와요(git 에 바뀐 것으로 안 보여요).

---

## 1. 처음 한 번: 설치

아래 명령은 **저장소 맨 위 폴더**(`dino-hatchery`)에서 실행해요. Windows 기준이고, Git Bash 와 PowerShell 둘 다 써요.

### 1-1. Python 3.11 이상 설치

이미 있으면 건너뛰어요. 확인: `py --version` 또는 `python --version`

```
winget install --id Python.Python.3.12 --scope user
```

설치한 뒤 **터미널을 닫았다가 다시 열어요**(PATH 반영).
`python` 을 치면 Microsoft Store 가 열리면, Python 은 `%LOCALAPPDATA%\Programs\Python\Python312\python.exe` 에 있어요.

### 1-2. 가상환경 만들고 라이브러리 설치

PowerShell:
```powershell
& "$env:LOCALAPPDATA\Programs\Python\Python312\python.exe" -m venv tools\soundgen\.venv
tools\soundgen\.venv\Scripts\python.exe -m pip install -r tools\soundgen\requirements.txt
```

Git Bash:
```bash
"$LOCALAPPDATA/Programs/Python/Python312/python.exe" -m venv tools/soundgen/.venv
tools/soundgen/.venv/Scripts/python.exe -m pip install -r tools/soundgen/requirements.txt
```

`requirements.txt` 에 버전이 고정돼 있어요: numpy · scipy · soundfile(OGG Vorbis 저장, libsndfile 포함) · pyloudnorm(소리 크기) · pytest.
`.venv` 폴더는 git 에 올라가지 않아요.

> 아래부터는 `tools/soundgen/.venv/Scripts/python.exe` 를 줄여서 **`PY`** 라고 쓸게요.
> Git Bash 에서는 `PY=tools/soundgen/.venv/Scripts/python.exe` 를 한 번 쳐 두고 `$PY` 로 쓰면 편해요.

---

## 2. 소리 만들기

```
PY tools/soundgen/build.py                  # 전부 만들기 → 검사 → 문서 갱신 (약 20초)
PY tools/soundgen/build.py --only egg_tap   # egg_tap 으로 시작하는 키만 (egg_tap_1~3). 여러 번 쓸 수 있어요
PY tools/soundgen/build.py --check          # 만들지 않고 검사·문서 갱신만 (= PY tools/soundgen/check.py)
```

끝에 이런 줄이 나오면 성공이에요:
```
만들기: 112개 중 0개 새로 씀 (나머지는 내용이 같아 그대로) → app/src/main/res/raw
검사: 통과 112 · 경고 0 · 실패 0
```

- 검사가 하나라도 실패하면 `✗ 키: 이유` 가 나오고 종료 코드가 1 이에요.
- 앱의 `app/src/main/java/com/dinohatchery/core/sound/SoundKey.kt` enum 과 명세 키가 하나라도 다르면
  `✗ 앱 SoundKey 에 없는 키예요: …` 처럼 **실패**해요. 새 소리를 넣을 때는 `catalog.py` · 레시피 · `SoundKey.kt` 세 곳을 함께 고쳐요.
- 같은 실행에서 `app/src/main/assets/voices.json`(공룡별 목소리 그룹·피치, roar 를 못 불러올 때 쓰는 값)도
  `recipes/roars.toml` 로 다시 만들어요. 울음 레시피의 음높이를 고치면 이 파일도 함께 바뀌어요.

### 자동 검사 (check.py)
| 항목 | 기준 |
|---|---|
| 형식 | OGG Vorbis · 44.1kHz · 모노(BGM 은 스테레오) · 효과음 파일 100KB 이하 |
| 길이 | 효과음 0.03~1.5초 · 징글 1~4초(전설 부화 약 4초) · 울음 0.5~1.5초(전설 1.2~1.5초) |
| 크기 | 최고점 -3dBFS 이하 · 평균 크기가 목표(-21dB + 레시피 `level_db`) ±3dB 안 → 소리끼리 크기가 비슷 |
| 귀 보호 | 9kHz 위는 저역 통과로 줄임 · 6kHz 위 에너지가 5% 넘으면 경고, 15% 넘으면 실패 |
| 페이드 | 시작·끝 5ms 페이드(틱 소리 없음) · DC 오프셋 없음 |
| 목록 | 명세 14절 키와 레시피·파일이 하나도 빠지거나 남지 않음 |

---

## 3. 들어 보기

1. 탐색기에서 `docs/sound_preview.html` 을 더블클릭해 Chrome·Edge 로 열어요(인터넷 필요 없음).
2. 분류별 카드에 **재생 버튼 + 느낌 설명**이 있어요. **▶ 차례로 모두 듣기** 로 한 분류를 연달아 들을 수 있어요.
3. 앱에서 들어 보려면 Android Studio 에서 앱을 실행해요(파일이 `res/raw` 에 들어가 있어요).

들어 본 결과는 `tools/soundgen/review.toml` 에 적어요 → 다음 build 때 `docs/SOUND_LIST.md` 의 "검토"·"변경 기록" 칸에 들어가요.
```toml
[keys.ui_tap]
status = "들어 봄: 좋아요 (2026-11-24)"
history = ["2026-11-23 처음 만듦", "2026-11-24 더 부드럽게: 어택 2ms→5ms"]
```

---

## 4. 소리 고치기

| 고칠 것 | 파일 |
|---|---|
| 효과음 | `recipes/sfx.toml` (키마다 한 블록, 레이어 1~3개. 항목 설명은 `synth/sfx.py` 맨 위) |
| 울음소리 | `recipes/roars.toml` (목소리 그룹 6개 + 공룡 30종. 항목 설명은 파일 맨 위) |
| 징글 | `songs/jingle_*.toml` (악보. 문법은 `synth/sequencer.py` 맨 위) |

고친 뒤 `PY tools/soundgen/build.py --only <키>` 로 그 소리만 다시 만들어요.

느낌을 말로 들었을 때 바꾸는 법 (명세 14-7):
| 듣고 한 말 | 레시피에서 바꿀 것 |
|---|---|
| 더 부드럽게 | `env.a`(어택) 길게, `lowpass` 낮게, `square*` → `triangle` |
| 더 귀엽게 | `freq` 올리고 `length` 짧게, 끝을 위로(`freq = [낮게, 높게]`) |
| 덜 시끄럽게 | `level_db = -3` |
| 너무 길어요 | `env.r`(릴리즈)·`length` 줄이기 (징글은 음표 길이) |
| 심심해요 | `arp`·`vibrato` 추가 |
| 무서워요 | 울음은 `pitch_mul` 올리고 `tremolo`·`noise` 줄이기, `release` 길게(끝을 둥글게) |

악보 한 줄 예: `"C5 8, E5 8, G5 4., R 8"` — 음이름 + 길이(1 2 4 8 16 32, `.` 점음표, `t` 셋잇단), `R` 쉼표, `C5+E5` 화음,
드럼 채널은 `K`(둥) `S`(착) `H`(츠) `T`(두). 채널: `sq1` 멜로디 · `sq2` 화음 · `tri` 베이스 · `noise` 드럼.
멜로디는 모두 새로 지었어요. 기존 노래·동요·게임 음악을 쓰거나 흉내 내지 않아요.

---

## 5. 테스트

```
cd tools/soundgen
.venv/Scripts/python.exe -m pytest -q
```
같은 시드면 같은 결과 · 모든 키 생성 · 최고점 -3dBFS 이하(OGG 로 바꾼 뒤에도) · 시작·끝 페이드 · 검사기가 나쁜 소리를 잡는지 ·
징글 채널 박자 맞음 · 같은 그룹 공룡 울음이 서로 다름 등을 확인해요.

---

## 폴더 구조

```
tools/soundgen/
├─ build.py        만들기 → 검사 → 문서 (--only, --check)
├─ check.py        자동 검사
├─ preview.py      docs/sound_preview.html 만들기
├─ soundlist.py    docs/SOUND_LIST.md 만들기
├─ catalog.py      명세 14절 키 목록 · 쓰이는 곳 · 허용 길이
├─ render.py       레시피 읽기 · 키 하나 합성 (고정 시드)
├─ oggio.py        OGG 쓰기 (일련번호 고정 → 바이트까지 같은 파일)
├─ review.toml     사람이 들은 결과 · 변경 기록
├─ recipes/        sfx.toml · roars.toml
├─ songs/          징글 10개 · BGM 4곡 악보 (BGM 은 패턴 + 순서)
├─ synth/          파형 · ADSR · 슬라이드 · 아르페지오 · 비브라토 · 노이즈 · 필터 · 공명 필터 · 시퀀서 · 마무리 (순수 함수)
└─ tests/          pytest
```
