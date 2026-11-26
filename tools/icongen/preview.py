"""docs/icon_preview.png 만들기 (명세 15-4 미리보기).

한 장에: 확대한 도트 격자(안전 영역 원 표시) · Play 스토어 512 아이콘 · 테마 아이콘(흑백, 밝은/어두운 테마) ·
아이콘 모양 4가지(원·둥근 사각형·스쿼클·물방울) × 크기(48·72·108dp) × 밝은/어두운 배경화면.

런처 흉내: 적응형 아이콘은 108dp 레이어를 아이콘 크기의 1.5배로 그리고 가운데 72dp 만 모양(마스크)으로 잘라 보여 준다.
마스크 모양은 AOSP 기본 모양 경로(지름 100 좌표)를 그대로 옮겼다. 4배로 크게 그린 뒤 줄여서 런처처럼 가장자리를 부드럽게 한다.
"""

from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

import icongrid as g
import outputs

OUT = "docs/icon_preview.png"

DENSITY = 2.0            # 미리보기 밀도 (xhdpi): 48dp = 96px
SIZES_DP = (48, 72, 108)
SUPERSAMPLE = 4

PAGE_BG = (250, 248, 242)
INK = (40, 40, 48)
SUB_INK = (110, 110, 120)
WALLPAPERS = {"light": (236, 240, 245), "dark": (28, 31, 38)}
# 안드로이드 13 테마 아이콘 흉내 (Material You 기본 파랑 계열): (배경, 모양 색)
THEMED = {"light": ((214, 227, 255), (25, 46, 91)), "dark": ((44, 56, 82), (214, 227, 255))}

LABELS = {
    "ko": {
        "title": "공룡알 부화장 앱 아이콘 미리보기 (design/icon/icon_face.txt → tools/icongen/build.py)",
        "grid": "도트 격자 32×32",
        "grid_note": "빨간 원 = 안전 영역(지름 66dp)",
        "store": "Play 스토어 512×512",
        "themed": "테마 아이콘 (안드로이드 13+, 흑백)",
        "themed_light": "밝은 테마",
        "themed_dark": "어두운 테마",
        "light": "밝은 배경화면",
        "dark": "어두운 배경화면",
        "actual": "48dp·1배",
        "masks": {"circle": "원", "rounded": "둥근 사각형", "squircle": "스쿼클", "teardrop": "물방울"},
        "density": f"밀도 {DENSITY:g}배로 그림",
    },
    "en": {
        "title": "Dino Hatchery app icon preview (design/icon/icon_face.txt -> tools/icongen/build.py)",
        "grid": "Pixel grid 32x32",
        "grid_note": "red circle = 66dp safe zone",
        "store": "Play Store 512x512",
        "themed": "Themed icon (Android 13+, monochrome)",
        "themed_light": "light theme",
        "themed_dark": "dark theme",
        "light": "Light wallpaper",
        "dark": "Dark wallpaper",
        "actual": "48dp@1x",
        "masks": {"circle": "circle", "rounded": "rounded sq.", "squircle": "squircle", "teardrop": "teardrop"},
        "density": f"rendered at {DENSITY:g}x",
    },
}

_FONT_CANDIDATES = (
    "C:/Windows/Fonts/malgun.ttf",
    "/System/Library/Fonts/AppleSDGothicNeo.ttc",
    "/usr/share/fonts/truetype/nanum/NanumGothic.ttf",
    "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
)


def _font(size: int):
    """한글 글꼴이 있으면 (글꼴, 'ko'), 없으면 기본 글꼴과 영어 라벨."""
    for path in _FONT_CANDIDATES:
        if Path(path).exists():
            return ImageFont.truetype(path, size), "ko"
    return ImageFont.load_default(size=size), "en"


# ── 마스크 모양 (AOSP config_icon_mask, 100×100 좌표) ─────────────────────

def _cubic(p0, p1, p2, p3, steps=24):
    for i in range(1, steps + 1):
        t = i / steps
        mt = 1 - t
        yield (
            mt ** 3 * p0[0] + 3 * mt * mt * t * p1[0] + 3 * mt * t * t * p2[0] + t ** 3 * p3[0],
            mt ** 3 * p0[1] + 3 * mt * mt * t * p1[1] + 3 * mt * t * t * p2[1] + t ** 3 * p3[1],
        )


def _arc(cx, cy, r, a0, a1, steps=32):
    """각도(도, 화면 좌표: 0 = 오른쪽, 90 = 아래) a0 → a1."""
    for i in range(1, steps + 1):
        a = math.radians(a0 + (a1 - a0) * i / steps)
        yield cx + r * math.cos(a), cy + r * math.sin(a)


def _mask_polygon(kind: str) -> list[tuple[float, float]]:
    if kind == "circle":
        return [(50, 0)] + list(_arc(50, 50, 50, -90, 270, 96))
    if kind == "squircle":
        # M50,0 C10,0 0,10 0,50 C0,90 10,100 50,100 C90,100 100,90 100,50 C100,10 90,0 50,0 Z
        pts = [(50, 0)]
        pts += _cubic((50, 0), (10, 0), (0, 10), (0, 50))
        pts += _cubic((0, 50), (0, 90), (10, 100), (50, 100))
        pts += _cubic((50, 100), (90, 100), (100, 90), (100, 50))
        pts += _cubic((100, 50), (100, 10), (90, 0), (50, 0))
        return pts
    if kind == "rounded":
        # 모서리 반지름 8 (AOSP "rounded square")
        r = 8
        pts = [(r, 0), (100 - r, 0)]
        pts += _arc(100 - r, r, r, -90, 0)
        pts.append((100, 100 - r))
        pts += _arc(100 - r, 100 - r, r, 0, 90)
        pts.append((r, 100))
        pts += _arc(r, 100 - r, r, 90, 180)
        pts.append((0, r))
        pts += _arc(r, r, r, 180, 270)
        return pts
    if kind == "teardrop":
        # M50,0 A50,50 0 0 1 100,50 L100,85 A15,15 0 0 1 85,100 L50,100 A50,50 0 0 1 50,0 z
        pts = [(50, 0)]
        pts += _arc(50, 50, 50, -90, 0)
        pts.append((100, 85))
        pts += _arc(85, 85, 15, 0, 90)
        pts.append((50, 100))
        pts += _arc(50, 50, 50, 90, 270, 64)
        return pts
    raise ValueError(kind)


MASKS = ("circle", "rounded", "squircle", "teardrop")


def _mask(kind: str, size: int) -> Image.Image:
    m = Image.new("L", (size, size), 0)
    s = size / 100
    ImageDraw.Draw(m).polygon([(x * s, y * s) for x, y in _mask_polygon(kind)], fill=255)
    return m


# ── 아이콘 그리기 ──────────────────────────────────────────────────────

def _place_art(canvas: Image.Image, art: Image.Image) -> Image.Image:
    """108dp 레이어를 벡터 뷰포트와 같은 432×432 이미지로: 32×32 그림을 7배(1칸 = 1.75dp) 최근접 확대해 가운데에."""
    big = art.resize((g.SIZE * g.PIXEL_UNITS,) * 2, Image.Resampling.NEAREST)
    canvas.alpha_composite(big, (g.OFFSET_UNITS, g.OFFSET_UNITS))
    return canvas


def _layer_canvas(face: g.IconFace) -> Image.Image:
    """108dp 레이어 (배경색 + 가운데 그림)."""
    canvas = Image.new("RGBA", (g.VIEWPORT, g.VIEWPORT), outputs._rgba(face.background))
    return _place_art(canvas, outputs.face_image(face))


def _mono_canvas(face: g.IconFace, bg, fg) -> Image.Image:
    art = Image.new("RGBA", (g.SIZE, g.SIZE), (0, 0, 0, 0))
    mask = g.monochrome_mask(face)
    for y in range(g.SIZE):
        for x in range(g.SIZE):
            if mask[y][x]:
                art.putpixel((x, y), fg + (255,))
    return _place_art(Image.new("RGBA", (g.VIEWPORT, g.VIEWPORT), bg + (255,)), art)


def render_icon(layer: Image.Image, kind: str, px: int) -> Image.Image:
    """런처처럼: 레이어를 아이콘의 1.5배로 키워 가운데를 마스크로 자른 뒤 px 크기로 줄인다 (RGBA)."""
    big = px * SUPERSAMPLE
    full = round(big * 108 / 72)
    scaled = layer.resize((full, full), Image.Resampling.NEAREST)
    off = (full - big) // 2
    visible = scaled.crop((off, off, off + big, off + big))
    out = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    out.paste(visible, (0, 0), _mask(kind, big))
    return out.resize((px, px), Image.Resampling.LANCZOS)


def _grid_view(face: g.IconFace, cell: int) -> Image.Image:
    """확대한 격자 + 칸 줄 + 안전 영역 원. 원이 격자보다 크면 그만큼 둘레를 넓혀 원이 다 보이게 한다."""
    r = g.SAFE_DIAMETER_DP / g.DP_PER_PIXEL / 2 * cell
    grid = g.SIZE * cell
    pad = max(0, math.ceil(r - grid / 2)) + 2
    size = grid + pad * 2
    img = Image.new("RGBA", (size, size), outputs._rgba(face.background))
    img.alpha_composite(outputs.face_image(face).resize((grid, grid), Image.Resampling.NEAREST), (pad, pad))
    d = ImageDraw.Draw(img)
    for i in range(g.SIZE + 1):
        line = (120, 120, 130, 60)    # 흰 배경에서도 보이는 옅은 회색 칸 줄
        d.line([(pad + i * cell, pad), (pad + i * cell, pad + grid)], fill=line)
        d.line([(pad, pad + i * cell), (pad + grid, pad + i * cell)], fill=line)
    c = size / 2
    d.ellipse([c - r, c - r, c + r, c + r], outline=(230, 40, 40, 255), width=2)
    return img


def build(face: g.IconFace) -> Image.Image:
    font, lang = _font(20)
    small, _ = _font(16)
    title_font, _ = _font(26)
    L = LABELS[lang]

    margin, gap = 32, 24
    sizes_px = [round(s * DENSITY) for s in SIZES_DP]
    actual_px = SIZES_DP[0]          # 1배
    label_w = 130
    panel_w = label_w + sum(sizes_px) + actual_px + gap * 4
    width = margin * 2 + panel_w * 2 + gap * 2

    grid_cell = 10
    grid_img = _grid_view(face, grid_cell)
    store = outputs.store_image(face)
    top_h = max(grid_img.height, store.height) + 64
    row_h = sizes_px[-1] + gap
    panel_h = 40 + 28 + row_h * len(MASKS)
    height = margin * 2 + 46 + top_h + gap + panel_h

    page = Image.new("RGBA", (width, height), PAGE_BG + (255,))
    d = ImageDraw.Draw(page)
    d.text((margin, margin), L["title"], font=title_font, fill=INK)
    y0 = margin + 46

    # 1) 확대 격자
    x = margin
    d.text((x, y0), L["grid"], font=font, fill=INK)
    d.text((x, y0 + 28), L["grid_note"], font=small, fill=SUB_INK)
    page.alpha_composite(grid_img, (x, y0 + 56))
    x += grid_img.width + gap * 2

    # 2) 스토어 512 (실제 크기)
    d.text((x, y0), L["store"], font=font, fill=INK)
    page.alpha_composite(store, (x, y0 + 56))
    x += store.width + gap * 2

    # 3) 테마 아이콘 (원 모양, 48·72·108dp) — 밝은/어두운 테마
    d.text((x, y0), L["themed"], font=font, fill=INK)
    ty = y0 + 40
    for theme in ("light", "dark"):
        bg, fg = THEMED[theme]
        box_h = sizes_px[-1] + 40
        box_w = width - margin - x
        d.rounded_rectangle([x, ty, x + box_w, ty + box_h], radius=16, fill=WALLPAPERS[theme] + (255,))
        d.text((x + 12, ty + 8), L[f"themed_{theme}"], font=small,
               fill=(INK if theme == "light" else (230, 232, 238)))
        ix = x + 12
        layer = _mono_canvas(face, bg, fg)
        for px in sizes_px:
            icon = render_icon(layer, "circle", px)
            page.alpha_composite(icon, (ix, ty + 32 + (sizes_px[-1] - px)))
            ix += px + 16
        ty += box_h + 16

    # 4) 모양 × 크기 × 배경화면
    py = y0 + top_h + gap
    for i, wall in enumerate(("light", "dark")):
        px0 = margin + i * (panel_w + gap * 2)
        text = INK if wall == "light" else (230, 232, 238)
        sub = SUB_INK if wall == "light" else (160, 165, 175)
        d.rounded_rectangle([px0, py, px0 + panel_w, py + panel_h], radius=20, fill=WALLPAPERS[wall] + (255,))
        d.text((px0 + 16, py + 10), f"{L[wall]} · {L['density']}", font=font, fill=text)
        cx = px0 + label_w
        for s, spx in zip(SIZES_DP, sizes_px):
            d.text((cx, py + 44), f"{s}dp", font=small, fill=sub)
            cx += spx + gap
        d.text((cx, py + 44), L["actual"], font=small, fill=sub)
        layer = _layer_canvas(face)
        ry = py + 72
        for kind in MASKS:
            d.text((px0 + 16, ry + sizes_px[-1] // 2 - 10), L["masks"][kind], font=font, fill=text)
            cx = px0 + label_w
            for spx in sizes_px + [actual_px]:
                icon = render_icon(layer, kind, spx)
                page.alpha_composite(icon, (cx, ry + (sizes_px[-1] - spx) // 2))
                cx += spx + gap
            ry += row_h
    return page.convert("RGB")


def preview_png(face: g.IconFace) -> bytes:
    return outputs.png_bytes(build(face))
