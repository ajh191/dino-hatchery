"""아이콘 격자 읽기 + 검사 (명세 15-2 · 15-4 · 11-1). Pillow 없이 순수 파이썬.

design/icon/icon_face.txt 형식:
  [background]  배경색 한 줄 (#RRGGBB)
  [palette]     `문자 #RRGGBB 이름` 한 줄에 하나
  [grid]        32줄 × 32글자. '.' = 투명
  '#' 로 시작하는 줄은 설명(주석). 단, [background] 칸의 `#RRGGBB` 는 색이에요.
"""

from __future__ import annotations

import math
import re
from dataclasses import dataclass
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
SOURCE = REPO / "design" / "icon" / "icon_face.txt"

SIZE = 32                 # 그림 격자 32×32 (15-2)
ICON_DP = 108             # 적응형 아이콘 레이어 108×108dp
# 도트 1칸 = 1.75dp → 그림 56dp (런처에 보이는 72dp 원의 약 78%).
# 결정(D-280): 사용자 요청으로 공룡을 작게 — 명세 15-2 의 1칸 = 2dp(그림 64dp) 대신. 그림 격자는 그대로 두고 칸 크기만 줄였다.
DP_PER_PIXEL = 1.75
UNITS_PER_DP = 4          # 벡터 뷰포트 단위: 1dp = 4단위 → 도트 1칸 = 7단위, 좌표가 늘 정수
VIEWPORT = ICON_DP * UNITS_PER_DP                     # 432
PIXEL_UNITS = round(DP_PER_PIXEL * UNITS_PER_DP)      # 7
OFFSET_UNITS = (VIEWPORT - SIZE * PIXEL_UNITS) // 2   # 그림을 가운데에: 104단위 (26dp)
ART_DP = SIZE * DP_PER_PIXEL                          # 56dp
assert PIXEL_UNITS == DP_PER_PIXEL * UNITS_PER_DP and (VIEWPORT - SIZE * PIXEL_UNITS) % 2 == 0
SAFE_DIAMETER_DP = 66     # 안전 영역: 가운데 지름 66dp 원
MAX_COLORS = 8            # 공통 색(W·P·K) 빼고 8색 이하 (15-1)

TRANSPARENT = "."
OUTLINE = "O"
EYE_WHITE = "W"
# 모든 공룡 공통 색 (명세 11-1). 값도 고정이라 검사한다.
COMMON = {"W": 0xFFFFFF, "P": 0x2B2B2B, "K": 0xF7A1B5}
# 다른 색에서 계산하는 색 (명세 11-1): 문자 → (바탕 문자, 어둡게 할 비율)
DERIVED = {"O": ("M", 0.45), "S": ("M", 0.20), "G": ("E", 0.20)}

_HEX_RE = re.compile(r"^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")


class IconError(Exception):
    """원본 파일을 읽을 수 없을 때 (형식 오류)."""


@dataclass(frozen=True)
class PaletteEntry:
    char: str
    argb: int          # 0xAARRGGBB
    name: str


@dataclass(frozen=True)
class IconFace:
    background: int                  # 0xAARRGGBB
    palette: dict[str, PaletteEntry]
    grid: list[str]

    def color(self, char: str) -> int:
        return self.palette[char].argb

    def opaque(self, x: int, y: int) -> bool:
        return 0 <= y < len(self.grid) and 0 <= x < len(self.grid[y]) and self.grid[y][x] != TRANSPARENT

    def pixels(self):
        """칠한 칸 (x, y, 문자) 를 위에서 아래, 왼쪽에서 오른쪽 순서로."""
        for y, row in enumerate(self.grid):
            for x, c in enumerate(row):
                if c != TRANSPARENT:
                    yield x, y, c


def parse_hex(text: str) -> int:
    """#RRGGBB → 0xFFRRGGBB, #AARRGGBB → 그대로."""
    m = _HEX_RE.match(text.strip())
    if not m:
        raise IconError(f"색 형식이 아니에요: {text!r} (#RRGGBB)")
    v = int(m.group(1), 16)
    return v if len(m.group(1)) == 8 else 0xFF000000 | v


def parse(text: str) -> IconFace:
    sections: dict[str, list[str]] = {}
    current = None
    for raw in text.splitlines():
        line = raw.rstrip()
        stripped = line.strip()
        if stripped.startswith("[") and stripped.endswith("]"):
            current = stripped[1:-1].strip()
            if current in sections:
                raise IconError(f"[{current}] 칸이 두 번 있어요")
            sections[current] = []
            continue
        if not stripped:
            continue
        if current == "background" and _HEX_RE.match(stripped):
            sections[current].append(stripped)
            continue
        if stripped.startswith("#"):
            continue
        if current is None:
            raise IconError(f"칸([background]/[palette]/[grid]) 밖에 글자가 있어요: {line!r}")
        sections[current].append(line if current == "grid" else stripped)

    for name in ("background", "palette", "grid"):
        if name not in sections:
            raise IconError(f"[{name}] 칸이 없어요")
    if len(sections["background"]) != 1:
        raise IconError("[background] 에는 색 한 줄만 써요 (#RRGGBB)")

    palette: dict[str, PaletteEntry] = {}
    for line in sections["palette"]:
        parts = line.split(None, 2)
        if len(parts) < 2 or len(parts[0]) != 1:
            raise IconError(f"팔레트 줄 형식: `문자 #RRGGBB 이름` — {line!r}")
        char, hex_text = parts[0], parts[1]
        if char == TRANSPARENT:
            raise IconError("'.' 은 투명이라 팔레트에 쓸 수 없어요")
        if char in palette:
            raise IconError(f"팔레트에 '{char}' 가 두 번 있어요")
        palette[char] = PaletteEntry(char, parse_hex(hex_text), parts[2] if len(parts) > 2 else "")

    return IconFace(parse_hex(sections["background"][0]), palette, [r.strip() for r in sections["grid"]])


def load(path: Path = SOURCE) -> IconFace:
    return parse(path.read_text(encoding="utf-8"))


def darken(argb: int, amount: float) -> int:
    """RGB 각 채널 × (1 - amount), 반올림은 앱의 DinoPalette.darken(roundToInt)과 같게 (0.5 는 올림)."""
    def ch(shift: int) -> int:
        return math.floor(((argb >> shift) & 0xFF) * (1 - amount) + 0.5) << shift
    return (argb & 0xFF000000) | ch(16) | ch(8) | ch(0)


def in_safe_zone(x: int, y: int) -> bool:
    """격자 칸 (x, y) 의 네 꼭짓점이 모두 안전 영역 원 안에 있는지. 원 중심 = 격자 가운데 (16, 16)."""
    r = SAFE_DIAMETER_DP / DP_PER_PIXEL / 2          # 66dp ÷ 1.75dp ÷ 2 ≈ 18.9칸
    c = SIZE / 2
    return all((cx - c) ** 2 + (cy - c) ** 2 <= r * r + 1e-9 for cx in (x, x + 1) for cy in (y, y + 1))


def colors_used(face: IconFace) -> set[int]:
    """격자에 쓰인 색 (공통 색 W·P·K 제외, 같은 색은 한 번)."""
    return {face.color(c) for row in face.grid for c in row if c != TRANSPARENT and c not in COMMON and c in face.palette}


def check(face: IconFace) -> list[str]:
    """명세 15-4 검사 (+ 11-1 도트 규칙 중 자동으로 볼 수 있는 것). 문제 문장 목록 (없으면 빈 목록)."""
    problems: list[str] = []
    grid = face.grid
    if len(grid) != SIZE:
        problems.append(f"격자가 {len(grid)}줄이에요 ({SIZE}줄이어야 해요)")
    for y, row in enumerate(grid):
        if len(row) != SIZE:
            problems.append(f"{y}번째 줄이 {len(row)}글자예요 ({SIZE}글자여야 해요)")
    if problems:
        return problems

    # 팔레트 색: 반투명 금지, 공통 색 값, 계산 색 규칙
    if (face.background >> 24) != 0xFF:
        problems.append(f"배경색이 반투명이에요: #{face.background:08X}")
    for e in face.palette.values():
        if (e.argb >> 24) != 0xFF:
            problems.append(f"'{e.char}' 색이 반투명이에요: #{e.argb:08X}")
    for char, rgb in COMMON.items():
        if char in face.palette and face.color(char) != 0xFF000000 | rgb:
            problems.append(f"공통 색 '{char}' 는 #{rgb:06X} 이어야 해요 (지금 #{face.color(char) & 0xFFFFFF:06X})")
    for char, (base, amount) in DERIVED.items():
        if char in face.palette and base in face.palette:
            want = darken(face.color(base), amount)
            if face.color(char) != want:
                problems.append(
                    f"'{char}' 는 '{base}' 색을 {round(amount * 100)}% 어둡게 한 #{want & 0xFFFFFF:06X} 이어야 해요 "
                    f"(지금 #{face.color(char) & 0xFFFFFF:06X})"
                )
    if OUTLINE not in face.palette:
        problems.append("외곽선 문자 'O' 가 팔레트에 없어요")

    unknown = sorted({c for row in grid for c in row if c != TRANSPARENT and c not in face.palette})
    if unknown:
        problems.append("팔레트에 없는 문자가 있어요: " + ", ".join(unknown))

    n = len(colors_used(face))
    if n > MAX_COLORS:
        problems.append(f"색이 {n}개예요 (공통 색 빼고 {MAX_COLORS}색 이하)")

    outside, lonely, edge = [], [], []
    for x, y, c in face.pixels():
        if not in_safe_zone(x, y):
            outside.append((x, y))
        if not any(face.opaque(x + dx, y + dy) for dx in (-1, 0, 1) for dy in (-1, 0, 1) if dx or dy):
            lonely.append((x, y))
        on_edge = not all(face.opaque(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if on_edge and c != OUTLINE:
            edge.append((x, y, c))
    if outside:
        problems.append(f"안전 영역(지름 {SAFE_DIAMETER_DP}dp 원) 밖에 칠한 칸이 있어요: " + _fmt(outside))
    if lonely:
        problems.append("혼자 떨어진 픽셀이 있어요: " + _fmt(lonely))
    if edge:
        problems.append("바깥 테두리인데 외곽선(O)이 아니에요: " + ", ".join(f"({x}, {y}) '{c}'" for x, y, c in edge[:12]))

    mono = monochrome_mask(face)
    mono_lonely = [
        (x, y) for y in range(SIZE) for x in range(SIZE)
        if mono[y][x] and not any(
            0 <= x + dx < SIZE and 0 <= y + dy < SIZE and mono[y + dy][x + dx]
            for dx in (-1, 0, 1) for dy in (-1, 0, 1) if dx or dy
        )
    ]
    if mono_lonely:
        problems.append("흑백 테마 아이콘에 혼자 떨어진 픽셀이 생겨요: " + _fmt(mono_lonely))
    return problems


def monochrome_mask(face: IconFace) -> list[list[bool]]:
    """흑백 테마 아이콘 모양: 칠한 칸 전부, 단 눈 흰자(W)와 안쪽 외곽선은 구멍.

    안쪽 외곽선 = 상하좌우가 모두 칠한 칸인 'O' (눈 테두리·입·콧구멍·알 금·손가락 사이 선).
    바깥 테두리 'O' 는 그대로 칠해서 실루엣 모양은 컬러 아이콘과 같다.
    """
    mask = [[False] * SIZE for _ in range(SIZE)]
    for x, y, c in face.pixels():
        if c == EYE_WHITE:
            continue
        if c == OUTLINE and all(face.opaque(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            continue
        mask[y][x] = True
    return mask


def _fmt(cells: list[tuple[int, int]], limit: int = 12) -> str:
    text = ", ".join(f"({x}, {y})" for x, y in cells[:limit])
    return text + (f" 외 {len(cells) - limit}칸" if len(cells) > limit else "")
