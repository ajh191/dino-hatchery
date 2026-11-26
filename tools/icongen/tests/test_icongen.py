"""tools/icongen 테스트: 실제 원본이 검사를 통과하는지, 검사기가 규칙 위반을 잡는지, 결과가 늘 같은지."""

import re
import xml.etree.ElementTree as ET

import pytest

import build
import icongrid as g
import outputs

ANDROID = "{http://schemas.android.com/apk/res/android}"


@pytest.fixture(scope="module")
def face():
    return g.load()


def _with_grid(face, edit):
    rows = [list(r) for r in face.grid]
    edit(rows)
    return g.IconFace(face.background, face.palette, ["".join(r) for r in rows])


def test_source_passes_all_checks(face):
    assert g.check(face) == []


def test_color_count_excludes_common_colors(face):
    used = g.colors_used(face)
    assert len(used) <= g.MAX_COLORS
    assert all(face.color(c) not in used for c in g.COMMON)


def test_darken_matches_app_rounding():
    # DinoPalette.darken(0xFFB5763E, 0.45) == 0xFF644122, 0.20 → 0xFF915E32 (앱 VelociraptorSprite 와 같은 값)
    assert g.darken(0xFFB5763E, 0.45) == 0xFF644122
    assert g.darken(0xFFB5763E, 0.20) == 0xFF915E32
    # 티라노사우루스 (TyrannosaurusSprite, 지금 아이콘): 외곽선 #344429, 그림자 #4B623B
    assert g.darken(0xFF5E7B4A, 0.45) == 0xFF344429
    assert g.darken(0xFF5E7B4A, 0.20) == 0xFF4B623B


def test_safe_zone_corners():
    # 1칸 = 1.75dp → 안전 영역 반지름 = 66 / 1.75 / 2 ≈ 18.86칸 (D-280)
    assert not g.in_safe_zone(0, 0)
    assert not g.in_safe_zone(31, 31)
    assert g.in_safe_zone(0, 7) and g.in_safe_zone(0, 24)    # 맨 왼쪽 열은 7~24번째 줄까지 원 안
    assert not g.in_safe_zone(0, 6) and not g.in_safe_zone(0, 25)
    assert g.in_safe_zone(7, 0) and not g.in_safe_zone(6, 0)


def test_art_scale_is_whole_units():
    # 108dp 레이어, 뷰포트 432(1dp = 4단위), 1칸 = 7단위 = 1.75dp, 그림 56dp 가 가운데(26dp 띄움)
    assert (g.VIEWPORT, g.PIXEL_UNITS, g.OFFSET_UNITS, g.ART_DP) == (432, 7, 104, 56)


def test_pixel_outside_safe_zone_fails(face):
    bad = _with_grid(face, lambda r: r[0].__setitem__(0, "O"))
    assert any("안전 영역" in p for p in g.check(bad))


def test_unknown_char_fails(face):
    bad = _with_grid(face, lambda r: r[20].__setitem__(10, "Z"))
    assert any("팔레트에 없는 문자" in p for p in g.check(bad))


def test_lonely_pixel_fails(face):
    bad = _with_grid(face, lambda r: r[16].__setitem__(1, "O"))
    assert any("혼자 떨어진" in p for p in g.check(bad))


def test_non_outline_edge_fails(face):
    # 머리 왼쪽 외곽선 한 칸을 메인 색으로 → 바깥 테두리가 외곽선이 아님
    bad = _with_grid(face, lambda r: r[12].__setitem__(4, "M"))
    assert any("외곽선(O)이 아니에요" in p for p in g.check(bad))


def test_wrong_size_fails(face):
    bad = g.IconFace(face.background, face.palette, face.grid[:-1])
    assert any("31줄" in p for p in g.check(bad))


def test_translucent_and_wrong_derived_colors_fail(face):
    palette = dict(face.palette)
    palette["E"] = g.PaletteEntry("E", 0x80FFF6E0, "알")
    palette["S"] = g.PaletteEntry("S", 0xFF000000, "그림자")
    problems = g.check(g.IconFace(face.background, palette, face.grid))
    assert any("반투명" in p for p in problems)
    assert any("'S' 는 'M' 색을 20% 어둡게" in p for p in problems)


def test_too_many_colors_fails(face):
    palette = dict(face.palette)
    extra = "QRTUVXY"
    for i, ch in enumerate(extra):
        palette[ch] = g.PaletteEntry(ch, 0xFF101010 + i, "")
    grid = [list(r) for r in face.grid]
    for i, ch in enumerate(extra):          # 알껍데기 안쪽 칸 몇 개를 새 색으로
        grid[27][8 + i] = ch
    problems = g.check(g.IconFace(face.background, palette, ["".join(r) for r in grid]))
    assert any("색이" in p and "8색 이하" in p for p in problems)


def test_parse_rejects_missing_section():
    with pytest.raises(g.IconError):
        g.parse("[palette]\nO #000000\n[grid]\n" + ("." * 32 + "\n") * 32)


def test_foreground_vector_uses_whole_unit_squares_on_the_grid(face):
    xml = outputs.foreground_xml(face)
    root = ET.fromstring(xml.split("-->", 1)[1])
    assert root.get(f"{ANDROID}width") == "108dp"
    assert root.get(f"{ANDROID}viewportWidth") == "432"
    paths = root.findall("path")
    used = {c for row in face.grid for c in row if c != g.TRANSPARENT}
    assert len(paths) == len(used)                       # 색마다 path 1개
    total = 0
    for p in paths:
        data = p.get(f"{ANDROID}pathData")
        squares = re.findall(r"M(\d+),(\d+)h7v7h-7z", data)
        assert "".join(f"M{x},{y}h7v7h-7z" for x, y in squares) == data
        for x, y in squares:
            assert (int(x) - 104) % 7 == 0 and (int(y) - 104) % 7 == 0   # 칸 경계에 딱 맞음
            assert 104 <= int(x) <= 104 + 31 * 7 and 104 <= int(y) <= 104 + 31 * 7
        total += len(squares)
    assert total == sum(1 for _ in face.pixels())


def test_monochrome_has_holes_for_eyes_and_inner_lines(face):
    mask = g.monochrome_mask(face)
    for x, y, c in face.pixels():
        if c == "W":
            assert not mask[y][x]
    filled = sum(map(sum, mask))
    assert 0 < filled < sum(1 for _ in face.pixels())
    # 실루엣 바깥 테두리는 컬러 아이콘과 같다
    for x, y, c in face.pixels():
        edge = not all(face.opaque(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        if edge:
            assert mask[y][x]


def test_store_icon_layout(face):
    img = outputs.store_image(face)
    assert img.size == (512, 512) and img.mode == "RGBA"
    bg = outputs._rgba(face.background)
    assert img.getpixel((0, 0)) == bg and img.getpixel((511, 511)) == bg
    assert img.getpixel((63, 256)) == bg                    # 사방 여백 64px
    # 격자 (x, y) 칸 = 512 그림의 64 + 12x .. 64 + 12x + 11
    for x, y, c in face.pixels():
        assert img.getpixel((64 + 12 * x + 6, 64 + 12 * y + 6)) == outputs._rgba(face.color(c))
    assert img.getchannel("A").getextrema() == (255, 255)   # 완전 불투명
    assert len(outputs.png_bytes(img)) < 1024 * 1024


def test_outputs_are_deterministic(face):
    assert outputs.all_outputs(face) == outputs.all_outputs(g.load())


def test_repository_outputs_match_source(capsys):
    """저장소의 결과 파일이 원본 격자와 같아야 한다 (손으로 고친 결과 파일, 지우지 않은 템플릿 아이콘을 잡는다)."""
    assert build.main(["--check"]) == 0, capsys.readouterr().out
