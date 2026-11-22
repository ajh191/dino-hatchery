"""소리 만들기 (명세 14-7). 레시피·악보 → OGG (app/src/main/res/raw) → 자동 검사 → 문서 갱신.

  python tools/soundgen/build.py                 # 전부 만들기 (효과음·징글·울음·BGM, 약 20초)
  python tools/soundgen/build.py --only egg_tap  # 키 이름이 egg_tap 으로 시작하는 것만 (여러 번 쓸 수 있음)
  python tools/soundgen/build.py --check         # 만들지 않고 검사·문서 갱신만

검사가 하나라도 실패하면 종료 코드 1.
"""

import argparse
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import numpy as np  # noqa: E402

import catalog  # noqa: E402
import check  # noqa: E402
import oggio  # noqa: E402
import preview  # noqa: E402
import render  # noqa: E402
import soundlist  # noqa: E402
from synth import SR  # noqa: E402

SOUND_MANAGER = render.REPO / "app" / "src" / "main" / "java" / "com" / "dinohatchery" / "core" / "sound" / "SoundManager.kt"
_APP_KEY_RE = re.compile(r'SoundEffect\("([a-z][a-z0-9_]*)"\)|\b[A-Z][A-Z_]*\("(bgm_[a-z0-9_]+)"\)')


def validate_keys(recipes: dict[str, render.Recipe]) -> list[str]:
    """명세 목록 ↔ 레시피 키. 빠지거나 남는 키가 있으면 오류 목록."""
    cat = catalog.by_key()
    errors = [f"레시피가 없어요: {k}" for k, e in cat.items() if not e.planned and k not in recipes]
    errors += [f"명세 목록에 없는 레시피예요: {k}" for k in recipes if k not in cat]
    return errors


def app_key_warnings() -> list[str]:
    """앱 코드(SoundManager.kt)가 쓰는 키 중 명세 목록에 없는 것 (옛 이름). SoundKey 단계 전까지는 경고만."""
    if not SOUND_MANAGER.exists():
        return []
    used = {a or b for a, b in _APP_KEY_RE.findall(SOUND_MANAGER.read_text(encoding="utf-8"))}
    cat = catalog.by_key()
    return [f"앱이 쓰는 '{k}' 는 명세 14절 키가 아니에요 → SoundKey 단계에서 14절 이름으로 바꿔요" for k in sorted(used - set(cat))]


def select(recipes: dict[str, render.Recipe], only: list[str] | None) -> list[render.Recipe]:
    if not only:
        return list(recipes.values())
    picked = [r for k, r in recipes.items() if any(k == o or k.startswith(o) for o in only)]
    if not picked:
        raise SystemExit(f"--only {' '.join(only)} 에 맞는 키가 없어요")
    return picked


def use_utf8_output() -> None:
    """Windows 에서 Git Bash 등으로 출력을 넘기면 한글이 cp949 로 깨진다 → 늘 UTF-8 로 쓴다."""
    for stream in (sys.stdout, sys.stderr):
        if hasattr(stream, "reconfigure"):
            stream.reconfigure(encoding="utf-8")


SEAM_DIR = render.REPO / "docs" / "sound_seams"
SEAM_CLIP_S = 4.0


def seam_clip(pcm: np.ndarray, sr: int = SR, seconds: float = SEAM_CLIP_S) -> np.ndarray:
    """루프 끝 4초 + 처음 4초를 이어 붙인 미리듣기 조각. 반복 재생할 때 들리는 이음새를 브라우저 반복 기능 없이 그대로 들려준다.
    (브라우저의 <audio loop> 는 다시 시작할 때 아주 짧게 끊길 수 있어서, 파일 자체의 이음새는 이 조각으로 확인한다.)"""
    k = int(seconds * sr)
    clip = np.concatenate([pcm[-k:], pcm[:k]], axis=0)
    ramp = np.linspace(0.0, 1.0, int(0.02 * sr))[:, None]
    clip[: len(ramp)] *= ramp
    clip[-len(ramp):] *= ramp[::-1]
    return clip


def write_seam_clip(key: str, pcm: np.ndarray) -> None:
    SEAM_DIR.mkdir(parents=True, exist_ok=True)
    oggio.write(SEAM_DIR / f"{key}_seam.ogg", seam_clip(pcm), quality=oggio.BGM_VORBIS_QUALITY)


def main(argv: list[str] | None = None) -> int:
    use_utf8_output()
    ap = argparse.ArgumentParser(description="공룡알 부화장 사운드 만들기")
    ap.add_argument("--only", action="append", metavar="KEY", help="이 이름(또는 이 이름으로 시작하는 키)만 만들기")
    ap.add_argument("--check", action="store_true", help="만들지 않고 검사·문서 갱신만")
    args = ap.parse_args(argv)

    recipes = render.load_all()
    key_errors = validate_keys(recipes)
    for e in key_errors:
        print(f"  ✗ {e}")
    for w in app_key_warnings():
        print(f"  ! {w}")

    if not args.check and not key_errors:
        check.RAW_DIR.mkdir(parents=True, exist_ok=True)
        targets = select(recipes, args.only)
        written = 0
        for r in targets:
            pcm = render.render(r)
            quality = oggio.BGM_VORBIS_QUALITY if r.kind == "bgm" else oggio.VORBIS_QUALITY
            if oggio.write(check.RAW_DIR / f"{r.key}.ogg", pcm, quality=quality):
                written += 1
            if r.kind == "bgm":
                write_seam_clip(r.key, pcm)
        print(f"만들기: {len(targets)}개 중 {written}개 새로 씀 (나머지는 내용이 같아 그대로) → {check.RAW_DIR.relative_to(render.REPO).as_posix()}")

    results, problems = check.run(check.RAW_DIR, {k: r.level_db for k, r in recipes.items()})
    ok = check.print_report(results, problems + key_errors)
    soundlist.write(results, recipes)
    preview.write(results, recipes)
    print("문서: docs/SOUND_LIST.md · docs/sound_preview.html")
    return 0 if ok and not key_errors else 1


if __name__ == "__main__":
    sys.exit(main())
