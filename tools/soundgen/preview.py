"""docs/sound_preview.html 생성: 모든 소리를 분류별로, 재생 버튼 + 느낌 설명과 함께. 브라우저로 열어 듣는다.

  python tools/soundgen/preview.py     # 지금 res/raw 에 있는 파일로 다시 만들기 (build·check 도 자동으로 만든다)

소리 파일은 상대 경로(../app/src/main/res/raw/키.ogg)로 읽는다 → 저장소 안에서 그대로 열면 된다. 인터넷이 필요 없다.
"""

import html
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import catalog  # noqa: E402
from render import REPO, Recipe  # noqa: E402

OUT = REPO / "docs" / "sound_preview.html"
AUDIO_PREFIX = "../app/src/main/res/raw/"
SEAM_PREFIX = "sound_seams/"

_STYLE = """
:root { --bg:#fffaf0; --card:#ffffff; --ink:#2b2b2b; --muted:#6b6b6b; --line:#eadfcb; --accent:#4f9d69; --warn:#c0792a; --bad:#c2453b; }
@media (prefers-color-scheme: dark) { :root { --bg:#1f1d1a; --card:#2a2723; --ink:#f3eee6; --muted:#b5ad9f; --line:#3d3830; --accent:#7cc493; --warn:#e3a85f; --bad:#ee7d73; } }
* { box-sizing: border-box; }
body { margin:0; background:var(--bg); color:var(--ink); font-family: system-ui, "Apple SD Gothic Neo", "Malgun Gothic", sans-serif; line-height:1.5; }
main { max-width: 960px; margin: 0 auto; padding: 24px 16px 64px; }
h1 { font-size: 1.6rem; margin: 0 0 4px; }
.lead { color: var(--muted); margin: 0 0 20px; }
nav { display:flex; flex-wrap:wrap; gap:8px; margin-bottom: 24px; }
nav a { text-decoration:none; color:var(--ink); border:1px solid var(--line); background:var(--card); border-radius:999px; padding:4px 12px; font-size:.9rem; }
section { margin-top: 28px; }
.sec-head { display:flex; align-items:center; gap:12px; flex-wrap:wrap; }
h2 { font-size: 1.2rem; margin: 0; }
button.all { border:1px solid var(--line); background:var(--card); color:var(--ink); border-radius:10px; padding:6px 12px; cursor:pointer; font-size:.9rem; }
.grid { display:grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap:12px; margin-top:12px; }
.card { background:var(--card); border:1px solid var(--line); border-radius:16px; padding:12px 14px; display:flex; flex-direction:column; gap:6px; }
.card.playing { outline: 3px solid var(--accent); }
.key { font-family: ui-monospace, Consolas, monospace; font-weight:600; font-size:.95rem; word-break: break-all; }
.feel { margin:0; }
.meta { color:var(--muted); font-size:.85rem; margin:0; }
.badge { font-size:.75rem; border-radius:999px; padding:1px 8px; border:1px solid currentColor; margin-left:6px; }
.badge.ok { color: var(--accent); } .badge.warn { color: var(--warn); } .badge.bad { color: var(--bad); }
audio { width:100%; height:36px; }
.missing { color:var(--muted); font-style: italic; margin:0; }
"""

_SCRIPT = """
document.querySelectorAll('button.all').forEach(function (btn) {
  btn.addEventListener('click', function () {
    var list = Array.prototype.slice.call(document.querySelectorAll('#' + btn.dataset.section + ' audio'));
    var i = 0;
    function next() {
      document.querySelectorAll('.card.playing').forEach(function (c) { c.classList.remove('playing'); });
      if (i >= list.length) return;
      var a = list[i++];
      a.closest('.card').classList.add('playing');
      a.currentTime = 0;
      a.onended = function () { setTimeout(next, 350); };
      a.play().catch(next);
    }
    document.querySelectorAll('audio').forEach(function (a) { a.pause(); a.onended = null; });
    next();
  });
});
"""


def render_html(results, recipes: dict[str, Recipe]) -> str:
    by_cat = {}
    for r in results:
        by_cat.setdefault(r.entry.category, []).append(r)
    made = sum(1 for r in results if r.exists)
    parts = [
        "<!doctype html>",
        '<html lang="ko"><head><meta charset="utf-8">',
        '<meta name="viewport" content="width=device-width, initial-scale=1">',
        "<title>소리 미리듣기</title>",
        f"<style>{_STYLE}</style></head><body><main>",
        "<h1>공룡알 부화장 · 소리 미리듣기</h1>",
        f'<p class="lead">tools/soundgen 으로 직접 합성한 소리 {made}개. 들어 보고 느낌을 tools/soundgen/review.toml 에 적어 주세요. '
        "(이 페이지는 build.py 가 자동으로 만들어요)</p>",
        '<p class="lead">배경 음악은 반복 재생돼요. 브라우저가 다시 시작할 때 아주 짧게 끊길 수 있는데, 그건 파일이 아니라 브라우저 때문이에요. '
        "파일 자체의 이음새는 각 곡 아래 '이음새 듣기' 조각으로 확인해 주세요.</p>",
        "<nav>",
    ]
    parts += [f'<a href="#{c}">{html.escape(label)}</a>' for c, label in catalog.CATEGORIES if by_cat.get(c)]
    parts.append("</nav>")
    for cat_id, label in catalog.CATEGORIES:
        rows = by_cat.get(cat_id, [])
        if not rows:
            continue
        playable = any(r.exists for r in rows)
        parts.append(f'<section id="{cat_id}"><div class="sec-head"><h2>{html.escape(label)}</h2>')
        if playable:
            parts.append(f'<button class="all" data-section="{cat_id}">▶ 차례로 모두 듣기</button>')
        parts.append('</div><div class="grid">')
        for r in rows:
            rec = recipes.get(r.key)
            badge = {"통과": ("ok", "검사 통과"), "경고": ("warn", "경고"), "실패": ("bad", "검사 실패")}.get(r.status)
            badge_html = f'<span class="badge {badge[0]}">{badge[1]}</span>' if badge else ""
            parts.append(f'<div class="card"><div class="key">{html.escape(r.key)}{badge_html}</div>')
            if rec and rec.feel:
                parts.append(f'<p class="feel">{html.escape(rec.feel)}</p>')
            parts.append(f'<p class="meta">{html.escape(r.entry.usage)}' + (f" · {r.duration:.2f}초" if r.exists else "") + "</p>")
            if r.exists and r.entry.kind == catalog.KIND_BGM:
                parts.append(f'<p class="meta">{r.lufs:.1f} LUFS · {r.kbps:.0f} kbps · 반복 재생</p>')
                parts.append(f'<audio controls loop preload="none" src="{AUDIO_PREFIX}{r.key}.ogg"></audio>')
                parts.append('<p class="meta">이음새 듣기 (끝 4초 → 처음 4초를 이어 붙인 조각)</p>')
                parts.append(f'<audio controls preload="none" src="{SEAM_PREFIX}{r.key}_seam.ogg"></audio>')
            elif r.exists:
                parts.append(f'<audio controls preload="none" src="{AUDIO_PREFIX}{r.key}.ogg"></audio>')
            else:
                parts.append('<p class="missing">아직 안 만들었어요 (다음 단계)</p>')
            parts.append("</div>")
        parts.append("</div></section>")
    parts.append(f"</main><script>{_SCRIPT}</script></body></html>")
    return "\n".join(parts)


def write(results, recipes: dict[str, Recipe], out: Path = OUT) -> None:
    out.write_text(render_html(results, recipes), encoding="utf-8", newline="\n")


if __name__ == "__main__":
    import build
    import check
    import render

    build.use_utf8_output()
    recipes = render.load_all()
    results, _ = check.run(check.RAW_DIR, {k: r.level_db for k, r in recipes.items()})
    write(results, recipes)
    print(f"만듦: {OUT.relative_to(REPO).as_posix()}")
