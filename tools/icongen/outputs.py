"""격자 → 안드로이드 리소스·스토어 아이콘 (명세 15-2 · 15-3). 결과는 {저장소 기준 경로: 내용(bytes)}.

내용이 매번 똑같이 나와야 한다(같은 격자 → 바이트까지 같은 파일). build --check 가 이걸로 "결과 파일을 손으로 고쳤는지"를 본다.
"""

from __future__ import annotations

import io

from PIL import Image

import icongrid as g

RES = "app/src/main/res"
FOREGROUND = f"{RES}/drawable/ic_launcher_foreground.xml"
MONOCHROME = f"{RES}/drawable/ic_launcher_monochrome.xml"
BACKGROUND = f"{RES}/values/ic_launcher_background.xml"
LAUNCHER = f"{RES}/mipmap-anydpi-v26/ic_launcher.xml"
LAUNCHER_ROUND = f"{RES}/mipmap-anydpi-v26/ic_launcher_round.xml"
FACE_PNG = f"{RES}/drawable-nodpi/app_icon_face.png"
STORE_PNG = "docs/store/icon_512.png"

STORE_SIZE = 512
STORE_SCALE = 12                                   # 32 × 12 = 384
STORE_MARGIN = (STORE_SIZE - g.SIZE * STORE_SCALE) // 2   # 64

_HEADER = (
    "<!-- 자동 생성 파일: tools/icongen/build.py 가 design/icon/icon_face.txt 로 만들었어요.\n"
    "     직접 고치지 말고 격자를 고친 뒤 build.py 를 다시 실행해요 (명세 15-4). -->\n"
)


def _rgb(argb: int) -> str:
    return f"#{argb & 0xFFFFFF:06X}"


def _squares(cells) -> str:
    """격자 칸들 → 정사각형 이어 붙이기. 432 뷰포트(1dp = 4단위)에서 칸 (x, y) 의 왼쪽 위 = (104 + 7x, 104 + 7y), 한 변 7단위(1.75dp).
    좌표가 늘 정수라 칸끼리 틈이나 겹침이 없다."""
    u = g.PIXEL_UNITS
    parts = []
    for x, y in cells:
        px = g.OFFSET_UNITS + x * u
        py = g.OFFSET_UNITS + y * u
        parts.append(f"M{px},{py}h{u}v{u}h-{u}z")
    return "".join(parts)


def _vector(paths: list[tuple[str, str, str]]) -> str:
    """paths = [(설명, 색, pathData)]. 108×108dp, 뷰포트 432×432 (1dp = 4단위)."""
    size = g.ICON_DP
    viewport = g.VIEWPORT
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        _HEADER.rstrip("\n"),
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    xmlns:tools="http://schemas.android.com/tools"',
        f'    android:width="{size}dp"',
        f'    android:height="{size}dp"',
        f'    android:viewportWidth="{viewport}"',
        f'    android:viewportHeight="{viewport}">',
    ]
    for label, color, data in paths:
        lines += [
            f"    <!-- {label} -->",
            "    <path",
            f'        android:fillColor="{color}"',
            f'        android:pathData="{data}"',
            '        tools:ignore="VectorPath" />',
        ]
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def foreground_xml(face: g.IconFace) -> str:
    """색마다 path 1개 (팔레트 순서). 격자에 안 쓰인 색은 넣지 않는다."""
    paths = []
    for entry in face.palette.values():
        cells = [(x, y) for x, y, c in face.pixels() if c == entry.char]
        if cells:
            label = f"{entry.char} {entry.name}".strip().replace("--", "—")
            paths.append((label, _rgb(entry.argb), _squares(cells)))
    return _vector(paths)


def monochrome_xml(face: g.IconFace) -> str:
    """안드로이드 13 테마 아이콘: 한 색 실루엣 (시스템이 테마 색으로 칠한다). 눈·입·알 금은 구멍."""
    mask = g.monochrome_mask(face)
    cells = [(x, y) for y in range(g.SIZE) for x in range(g.SIZE) if mask[y][x]]
    return _vector([("얼굴 + 알 실루엣 (눈 흰자·안쪽 선은 구멍)", "#FFFFFF", _squares(cells))])


def background_xml(face: g.IconFace) -> str:
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        + _HEADER
        + "<resources>\n"
        + "    <!-- 앱 아이콘·시작 화면(스플래시) ·시작 화면 로고 원 배경: 단색 (icon_face.txt 의 [background]) -->\n"
        + f'    <color name="ic_launcher_background">{_rgb(face.background)}</color>\n'
        + "</resources>\n"
    )


def adaptive_icon_xml() -> str:
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        + _HEADER
        + '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        + '    <background android:drawable="@color/ic_launcher_background" />\n'
        + '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
        + '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
        + "</adaptive-icon>\n"
    )


def face_image(face: g.IconFace) -> Image.Image:
    """32×32 RGBA, 투명 배경. 모든 픽셀이 완전 불투명 또는 완전 투명."""
    img = Image.new("RGBA", (g.SIZE, g.SIZE), (0, 0, 0, 0))
    for x, y, c in face.pixels():
        img.putpixel((x, y), _rgba(face.color(c)))
    return img


def store_image(face: g.IconFace) -> Image.Image:
    """Play 스토어 512×512: 배경색을 꽉 채우고, 그림을 12배 최근접 확대(384×384)해 가운데(사방 64px)에."""
    img = Image.new("RGBA", (STORE_SIZE, STORE_SIZE), _rgba(face.background))
    art = face_image(face).resize((g.SIZE * STORE_SCALE,) * 2, Image.Resampling.NEAREST)
    img.alpha_composite(art, (STORE_MARGIN, STORE_MARGIN))
    return img


def _rgba(argb: int) -> tuple[int, int, int, int]:
    return (argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >> 24) & 0xFF


def png_bytes(img: Image.Image) -> bytes:
    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def all_outputs(face: g.IconFace) -> dict[str, bytes]:
    """15-3 리소스 전부 + 시작 화면용 얼굴 PNG + 스토어 아이콘. (미리보기 PNG 는 preview.py)"""
    launcher = adaptive_icon_xml().encode("utf-8")
    return {
        FOREGROUND: foreground_xml(face).encode("utf-8"),
        MONOCHROME: monochrome_xml(face).encode("utf-8"),
        BACKGROUND: background_xml(face).encode("utf-8"),
        LAUNCHER: launcher,
        LAUNCHER_ROUND: launcher,
        FACE_PNG: png_bytes(face_image(face)),
        STORE_PNG: png_bytes(store_image(face)),
    }
