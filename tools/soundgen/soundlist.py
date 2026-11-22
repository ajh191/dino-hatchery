"""docs/SOUND_LIST.md 자동 생성 (build·check 가 부른다). 손으로 고치지 말고 레시피·review.toml 을 고친 뒤 다시 만든다."""

import tomllib
from pathlib import Path

import catalog
from check import Result
from render import REPO, ROOT, Recipe

OUT = REPO / "docs" / "SOUND_LIST.md"
REVIEW = ROOT / "review.toml"
ORIGIN = "tools/soundgen 자체 제작"


def load_review() -> tuple[dict, dict]:
    data = tomllib.loads(REVIEW.read_text(encoding="utf-8"))
    return data.get("defaults", {}), data.get("keys", {})


def _cell(text: str) -> str:
    return str(text).replace("|", "\\|").replace("\n", " ")


def _size(r: Result) -> str:
    if not r.exists:
        return "-"
    if r.lufs is not None:
        return f"최고점 {r.peak_db:.1f} dBFS · {r.lufs:.1f} LUFS · {r.kbytes:,.0f} KB ({r.kbps:.0f} kbps)"
    return f"최고점 {r.peak_db:.1f} dBFS · 평균 {r.loudness_db:.1f} dB · {r.kbytes:.0f} KB"


def _check(r: Result) -> str:
    if r.status == "통과":
        return "통과" + (f" (이음새 {r.seam_ratio:.2f})" if r.seam_ratio is not None else "")
    if r.status == "다음 단계":
        return "-"
    return f"{r.status}: " + "; ".join(r.errors + r.warnings)


def render_markdown(results: list[Result], recipes: dict[str, Recipe]) -> str:
    defaults, reviews = load_review()
    by_cat: dict[str, list[Result]] = {}
    for r in results:
        by_cat.setdefault(r.entry.category, []).append(r)
    made = sum(1 for r in results if r.exists)
    failed = sum(1 for r in results if r.status == "실패")
    lines = [
        "# 소리 목록 (SOUND_LIST)",
        "",
        "> 이 파일은 `tools/soundgen/build.py` 가 자동으로 만든다. 손으로 고치지 말고 레시피(`tools/soundgen/recipes`, `songs`)나",
        "> 검토 기록(`tools/soundgen/review.toml`)을 고친 뒤 `python tools/soundgen/build.py` 를 다시 돌린다.",
        "",
        f"- 파일: `app/src/main/res/raw/{{키}}.ogg` (OGG Vorbis 44.1kHz). 만든 소리 {made}개, 검사 실패 {failed}개.",
        f"- 출처: 모든 소리는 **{ORIGIN}** (코드로 합성·작곡). 외부 사운드 파일·샘플·사운드 팩은 쓰지 않았다.",
        "- 크기: 최고점(dBFS)과 평균 크기(들리는 부분의 K 가중 평균, dB). 효과음·징글·울음은 모두 같은 목표 크기 ±3dB 로 맞춘다.",
        "- BGM: 스테레오 끊김 없는 루프(두 바퀴 연주 → 두 번째 바퀴만). 크기는 통합 LUFS(-16 ±1), 비트레이트는 가변(평균 kbps).",
        "  검사의 '이음새' 숫자 = 루프 끝 → 처음의 샘플 변화 ÷ 그 앞뒤 50ms 안의 가장 큰 변화 (1.5 넘으면 실패, 작을수록 매끄러움).",
        "  악보 맨 위 주석에 분위기 · 템포 · 조 · 구성 · 화음 진행이 있다. 이음새는 `docs/sound_seams/` 조각(끝 4초 → 처음 4초)으로 들어 본다.",
        "- 검토: 에이전트는 소리를 들을 수 없어서 숫자로만 검사했다. 사람이 `docs/sound_preview.html` 로 듣고 `review.toml` 에 적는다.",
        "",
    ]
    for cat_id, label in catalog.CATEGORIES:
        rows = by_cat.get(cat_id, [])
        if not rows:
            continue
        lines += [f"## {label}", "", "| 키 | 쓰이는 곳 | 길이 | 크기 | 느낌 | 레시피 | 출처 | 검토 | 변경 기록 | 검사 |", "|---|---|---|---|---|---|---|---|---|---|"]
        for r in rows:
            rec = recipes.get(r.key)
            rv = reviews.get(r.key, {})
            if r.entry.planned and not r.exists:
                status, history = defaults.get("planned_status", "다음 단계"), []
            else:
                status = rv.get("status", defaults.get("status", ""))
                history = rv.get("history", defaults.get("history", []))
            lines.append(
                "| `{key}` | {usage} | {dur} | {size} | {feel} | {src} | {origin} | {status} | {hist} | {chk} |".format(
                    key=r.key,
                    usage=_cell(r.entry.usage),
                    dur=f"{r.duration:.2f}초" if r.exists else f"{r.entry.min_s:g}~{r.entry.max_s:g}초 예정",
                    size=_size(r),
                    feel=_cell(rec.feel if rec else ""),
                    src=f"`{rec.source}`" if rec else "-",
                    origin=ORIGIN if r.exists else "-",
                    status=_cell(status),
                    hist=_cell("<br>".join(history)) if history else "-",
                    chk=_cell(_check(r)),
                )
            )
        lines.append("")
    return "\n".join(lines)


def write(results: list[Result], recipes: dict[str, Recipe], out: Path = OUT) -> None:
    out.write_text(render_markdown(results, recipes), encoding="utf-8", newline="\n")
