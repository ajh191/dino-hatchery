"""앱 아이콘 만들기 (명세 15-4). design/icon/icon_face.txt → 안드로이드 리소스 · 스토어 아이콘 · 미리보기.

  python tools/icongen/build.py           # 검사 → 만들기 (내용이 같은 파일은 그대로 둠)
  python tools/icongen/build.py --check   # 만들지 않고 검사만 + 결과 파일이 격자와 맞는지(손으로 고치지 않았는지)

검사가 하나라도 실패하면 아무것도 쓰지 않고 종료 코드 1.
"""

from __future__ import annotations

import argparse
import io
import os
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from PIL import Image  # noqa: E402

import icongrid as g  # noqa: E402
import outputs  # noqa: E402
import preview  # noqa: E402

# 프로젝트 템플릿이 만든 옛 아이콘. 남아 있으면 실패 (15-3: 적응형 아이콘만 쓴다).
LEFTOVER_GLOBS = (
    "app/src/main/res/mipmap-*/ic_launcher*.webp",
    "app/src/main/res/mipmap-*/ic_launcher*.png",
    "app/src/main/res/drawable/ic_launcher_background.xml",
)


def same_content(path: Path, data: bytes) -> bool:
    """텍스트는 줄바꿈을 맞춘 바이트로, PNG 는 픽셀로 비교.

    git core.autocrlf 로 꺼낸 파일은 CRLF 일 수 있고, zlib 버전이 다르면 PNG 압축 바이트만 다를 수 있다 → 둘 다 같은 파일로 본다.
    """
    if not path.exists():
        return False
    old = path.read_bytes()
    if path.suffix != ".png":
        return old.replace(b"\r\n", b"\n") == data.replace(b"\r\n", b"\n")
    try:
        a = Image.open(io.BytesIO(old))
        b = Image.open(io.BytesIO(data))
        return a.size == b.size and a.mode == b.mode and a.tobytes() == b.tobytes()
    except OSError:
        return False


def write_file(path: Path, data: bytes, attempts: int = 10) -> None:
    """임시 파일에 쓴 뒤 바꿔 넣는다. Windows 에서 미리보기 PNG 를 그림 보기 프로그램이 잠깐 잡고 있으면
    쓰기가 실패하므로(OSError) 잠깐 기다렸다가 다시 해 본다."""
    tmp = path.with_name(path.name + ".tmp")
    tmp.write_bytes(data)
    for i in range(attempts):
        try:
            os.replace(tmp, path)
            return
        except OSError:
            if i == attempts - 1:
                tmp.unlink(missing_ok=True)
                raise
            time.sleep(0.3)


def leftovers(repo: Path) -> list[str]:
    found = sorted({p.relative_to(repo).as_posix() for pattern in LEFTOVER_GLOBS for p in repo.glob(pattern)})
    return [f"템플릿 기본 아이콘이 남아 있어요 (지워요): {p}" for p in found]


def main(argv: list[str] | None = None, repo: Path = g.REPO) -> int:
    for stream in (sys.stdout, sys.stderr):   # Windows 콘솔(cp949)에서도 한글·기호가 깨지지 않게
        if hasattr(stream, "reconfigure"):
            stream.reconfigure(encoding="utf-8")
    ap =argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--check", action="store_true", help="만들지 않고 검사만")
    ap.add_argument("--source", type=Path, default=g.SOURCE, help="원본 격자 파일 (기본: design/icon/icon_face.txt)")
    args = ap.parse_args(argv)

    try:
        face = g.load(args.source)
    except (OSError, g.IconError) as e:
        print(f"✗ 원본을 읽을 수 없어요: {e}")
        return 1

    grid_problems = g.check(face)
    problems = grid_problems + leftovers(repo)
    files = {} if grid_problems else outputs.all_outputs(face)
    if args.check:
        problems += [f"결과 파일이 격자와 달라요 (build.py 로 다시 만들어요): {rel}"
                     for rel, data in files.items() if not same_content(repo / rel, data)]
    for p in problems:
        print(f"✗ {p}")
    if problems:
        print(f"검사: 실패 {len(problems)}")
        return 1

    colors = len(g.colors_used(face))
    opaque = sum(1 for _ in face.pixels())
    print(f"검사: 통과 — {g.SIZE}×{g.SIZE}, 칠한 칸 {opaque}개 모두 안전 영역 안, 색 {colors}개(+공통 색)")
    if args.check:
        print(f"결과 파일 {len(files)}개가 격자와 같아요")
        return 0

    files[preview.OUT] = preview.preview_png(face)
    written = 0
    for rel, data in files.items():
        path = repo / rel
        if same_content(path, data):
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        write_file(path, data)
        written += 1
        print(f"  씀: {rel}")
    print(f"만들기: {len(files)}개 중 {written}개 새로 씀 (나머지는 내용이 같아 그대로)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
