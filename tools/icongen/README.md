# tools/icongen — 앱 아이콘 만들기

공룡알 부화장 앱 아이콘(티라노사우루스가 깨진 알껍데기 위로 얼굴을 내밀고 짧은 팔로 알을 잡은 도트 그림)을 **32×32 도트 격자 하나**로 그리고,
안드로이드 리소스·Play 스토어 아이콘·미리보기를 모두 이 격자에서 만드는 개발용 도구예요(명세 15절).
원본은 `design/icon/icon_face.txt` 이고, 만들어진 파일은 결과물이에요. 결과 파일을 직접 고치지 말고 **격자를 고친 뒤 다시 만들어요.**
이 폴더는 앱 APK 에 들어가지 않아요.

---

## 1. 처음 한 번: 설치

아래 명령은 **저장소 맨 위 폴더**(`dino-hatchery`)에서 실행해요. Python 3.11 이상이 필요해요
(설치 방법은 `tools/soundgen/README.md` 1-1 과 같아요).

PowerShell:
```powershell
& "$env:LOCALAPPDATA\Programs\Python\Python312\python.exe" -m venv tools\icongen\.venv
tools\icongen\.venv\Scripts\python.exe -m pip install -r tools\icongen\requirements.txt
```

Git Bash:
```bash
"$LOCALAPPDATA/Programs/Python/Python312/python.exe" -m venv tools/icongen/.venv
tools/icongen/.venv/Scripts/python.exe -m pip install -r tools/icongen/requirements.txt
```

`requirements.txt` 에 버전이 고정돼 있어요: Pillow · pytest. `.venv` 폴더는 git 에 올라가지 않아요.

> 아래부터는 `tools/icongen/.venv/Scripts/python.exe` 를 줄여서 **`PY`** 라고 쓸게요.

---

## 2. 아이콘 만들기

```
PY tools/icongen/build.py           # 검사 → 만들기 (내용이 같은 파일은 그대로 둬요)
PY tools/icongen/build.py --check   # 만들지 않고 검사만 + 결과 파일이 격자와 같은지
```

성공하면 이렇게 나와요:
```
검사: 통과 — 32×32, 칠한 칸 662개 모두 안전 영역 안, 색 7개(+공통 색)
만들기: 8개 중 0개 새로 씀 (나머지는 내용이 같아 그대로)
```
검사가 하나라도 실패하면 `✗ 이유` 가 나오고 **아무 파일도 쓰지 않고** 종료 코드 1 이에요.
`--check` 는 결과 파일을 손으로 고쳤거나, 격자를 고치고 build 를 안 돌렸을 때도 실패해요.

### 만들어지는 파일

| 파일 | 내용 |
|---|---|
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | 적응형 아이콘 앞 레이어. 벡터(108×108dp, 뷰포트 432×432), 색마다 path 1개, 픽셀 1칸 = 7단위(1.75dp) 정사각형(좌표는 늘 정수) |
| `app/src/main/res/drawable/ic_launcher_monochrome.xml` | 안드로이드 13+ 테마 아이콘. 얼굴+알 실루엣 한 색, 눈 흰자·안쪽 선(눈 테두리·입·콧구멍·알 금·손가락 사이)은 구멍 |
| `app/src/main/res/values/ic_launcher_background.xml` | 배경색 `ic_launcher_background` (#FFFFFF 흰색). 앱 시작 화면(스플래시) 배경·시작 화면 로고 원도 이 색 |
| `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml` | `<adaptive-icon>`: background · foreground · monochrome |
| `app/src/main/res/drawable-nodpi/app_icon_face.png` | 32×32 얼굴 그림. 시작 화면(0.0) 로고(`AppIconLogo`)가 정수 배율로 크게 그려요 |
| `docs/store/icon_512.png` | Play 스토어 512×512 (32비트 PNG). 그림 12배(384×384) + 사방 여백 64px, 배경색 꽉 채움, 모서리·그림자 없음 |
| `docs/icon_preview.png` | 미리보기 한 장 (아래 3) |

108dp 적응형 아이콘에 32×32 그림을 도트 1칸 = 1.75dp 로 가운데에 놓아요(그림 56dp, 사방 26dp 띄움 →
런처에 보이는 72dp 원의 약 78%). 벡터 뷰포트는 432×432(1dp = 4단위)라 1칸 = 7단위, 좌표가 늘 정수예요.
명세 15-2 는 1칸 = 2dp(그림 64dp)였는데, 공룡을 작게 보이게 하려고 칸 크기만 줄였어요(D-280).
1칸이 xhdpi 3.5px 처럼 소수가 되는 밀도도 있지만, 런처가 어차피 아이콘을 줄여 그려서 눈으로는 차이가 거의 없어요.
크기를 바꾸려면 `icongrid.py` 의 `DP_PER_PIXEL` 하나만 고치면 돼요(× 4 가 정수여야 해요).

---

## 3. 미리보기 보기

`docs/icon_preview.png` 를 열어요. 한 장에 이런 게 있어요.
- 확대한 도트 격자 + 빨간 원(안전 영역, 가운데 지름 66dp)
- Play 스토어 512 아이콘 (실제 크기)
- 테마 아이콘(흑백) — 밝은 테마 · 어두운 테마, 48·72·108dp
- 아이콘 모양 4가지(원 · 둥근 사각형 · 스쿼클 · 물방울) × 크기(48 · 72 · 108dp, 밀도 2배로 그림) × 밝은/어두운 배경화면,
  그리고 맨 오른쪽에 48dp 를 1배로 그린 것(휴대폰에서 보이는 크기와 비슷한 느낌)

가장 중요한 기준: **48dp 에서도 "공룡 얼굴 + 알" 로 바로 보이는지** (명세 15-1).

---

## 4. 그림 고치기 (`design/icon/icon_face.txt`)

```
[background]
#FFFFFF                      ← 배경색

[palette]
O #644122  외곽선 …          ← 문자 색 이름
…

[grid]
.............OO.................   ← 32줄 × 32글자, '.' = 투명
…
```

| 문자 | 색 | 쓰임 |
|---|---|---|
| `O` | #344429 | 외곽선 (메인 색을 45% 어둡게) — 공룡과 알껍데기가 같이 씀 |
| `M` | #5E7B4A | 비늘 (티라노사우루스 메인 색, 명세 11-3) |
| `S` | #4B623B | 그림자 (메인 색을 20% 어둡게) — 알 안쪽 그늘 |
| `B` | #EFE6C8 | 배 색 (턱 밑 목) |
| `A` | #3E5530 | 등 띠 색 (머리 위 줄무늬) |
| `E` | #FFF6E0 | 알껍데기 |
| `G` | #CCC5B3 | 알껍데기 그림자 (알 색을 20% 어둡게) |
| `W` `P` `K` | #FFFFFF #2B2B2B #F7A1B5 | 공통 색: 눈 흰자·반짝이 · 눈동자 · 볼터치 |

고친 뒤 `PY tools/icongen/build.py` → `docs/icon_preview.png` 확인 → 앱을 다시 설치해서 홈 화면에서 확인해요.

### 자동 검사 (하나라도 실패하면 build 실패)
| 항목 | 기준 |
|---|---|
| 크기 | 32줄 × 32글자 |
| 문자 | `[palette]` 에 있는 문자와 `.` 만 |
| 색 수 | 공통 색(W·P·K) 빼고 8색 이하 |
| 반투명 | 팔레트·배경색 모두 완전 불투명 (`#AARRGGBB` 로 반투명을 쓰면 실패) |
| 계산 색 | `O` = M 을 45% 어둡게, `S` = M 을 20% 어둡게, `G` = E 를 20% 어둡게. 공통 색 값 고정 (명세 11-1) |
| 안전 영역 | 칠한 칸의 네 꼭짓점이 모두 가운데 지름 66dp 원 안 → 원·둥근 사각형·물방울 어떤 모양에서도 안 잘림 |
| 도트 규칙 | 혼자 떨어진 픽셀 없음, 바깥 테두리는 외곽선(O)만 (명세 11-1) |
| 테마 아이콘 | 구멍을 뚫은 뒤에도 혼자 떨어진 픽셀이 없음 |
| 템플릿 아이콘 | `mipmap-*/ic_launcher*.webp`·`.png`, `drawable/ic_launcher_background.xml` 이 남아 있으면 실패 |

계단 모양이 고른지, 베개 명암이 없는지 같은 "눈으로 보는" 규칙은 미리보기를 보고 사람이 확인해요.

---

## 5. 테스트

```
cd tools/icongen
.venv/Scripts/python.exe -m pytest -q
```
원본이 모든 검사를 통과하는지 · 검사기가 안전 영역 밖·모르는 문자·고립 픽셀·테두리·색 수·반투명·계산 색 위반을 잡는지 ·
벡터가 칸 경계에 맞는 7단위 정사각형인지 · 스토어 아이콘 배치 · 같은 격자 → 같은 결과 · 저장소 결과 파일이 격자와 같은지 확인해요.

---

## 폴더 구조

```
tools/icongen/
├─ build.py        검사 → 만들기 (--check)
├─ icongrid.py     격자 읽기 · 검사 · 테마 아이콘 구멍 규칙 (Pillow 없이 순수 파이썬)
├─ outputs.py      벡터·색·적응형 아이콘 XML, 얼굴 PNG, 스토어 512 PNG
├─ preview.py      docs/icon_preview.png (런처 마스크 흉내)
├─ requirements.txt
└─ tests/
```
