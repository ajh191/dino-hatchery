"""레시피·악보 읽기 → 키 하나를 합성해 마무리(master)까지. build.py·테스트가 함께 쓴다.

결정(D-245): 키마다 고정 시드 = zlib.crc32(키) (레시피에 seed 를 쓰면 그 값). 같은 레시피·시드 → 늘 같은 소리.
"""

import json
import tomllib
import zlib
from dataclasses import dataclass, field
from pathlib import Path

import numpy as np

from synth import SR
from synth.master import master, master_bgm
from synth.sequencer import render_loop, render_song
from synth.sfx import render_sfx
from synth.voice import base_pitch, render_voice

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parent.parent
RECIPES = ROOT / "recipes"
SONGS = ROOT / "songs"
DINOSAURS_JSON = REPO / "app" / "src" / "main" / "assets" / "dinosaurs.json"


@dataclass
class Recipe:
    key: str
    kind: str  # sfx | jingle | voice | roar
    data: dict
    source: str  # 레시피 위치 (저장소 기준 경로 + 블록)
    feel: str = ""
    level_db: float = 0.0
    seed: int = 0
    extra: dict = field(default_factory=dict)


def default_seed(key: str) -> int:
    return zlib.crc32(key.encode("utf-8"))


def _rel(p: Path) -> str:
    return p.relative_to(REPO).as_posix()


def load_sfx() -> list[Recipe]:
    path = RECIPES / "sfx.toml"
    data = tomllib.loads(path.read_text(encoding="utf-8"))
    out = []
    for key, r in data.items():
        out.append(Recipe(key, "sfx", r, f"{_rel(path)} [{key}]", r.get("feel", ""), float(r.get("level_db", 0.0)), int(r.get("seed", default_seed(key)))))
    return out


def load_songs() -> list[Recipe]:
    out = []
    for path in sorted(SONGS.glob("*.toml")):
        song = tomllib.loads(path.read_text(encoding="utf-8"))
        key = song.get("key", path.stem)
        if key != path.stem:
            raise ValueError(f"{_rel(path)}: key({key}) 와 파일 이름이 달라요")
        out.append(Recipe(key, "jingle" if key.startswith("jingle_") else "bgm", song, _rel(path), song.get("feel", ""), float(song.get("level_db", 0.0)), int(song.get("seed", default_seed(key)))))
    return out


def species_lengths() -> dict[str, float]:
    data = json.loads(DINOSAURS_JSON.read_text(encoding="utf-8"))
    items = data if isinstance(data, list) else data["dinosaurs"]
    return {d["id"]: float(d["lengthM"]) for d in items}


def resolve_voice(group: dict, species: dict | None, length_m: float) -> dict:
    """그룹 템플릿 + 공룡별 설정 → 합성 값. 음높이 = 몸길이 기본 음높이 × 그룹 배율 × 공룡별 배율."""
    p = {k: v for k, v in group.items() if k not in ("desc", "voice_length", "feel")}
    if species:
        p.update({k: v for k, v in species.items() if k not in ("group", "feel")})
    f0 = base_pitch(length_m) * float(group["pitch_scale"]) * float(p.get("pitch_mul", 1.0))
    p["f0"] = max(f0, float(group.get("min_f0", 90.0)))
    p["length_m"] = length_m
    return p


def load_roars() -> list[Recipe]:
    path = RECIPES / "roars.toml"
    data = tomllib.loads(path.read_text(encoding="utf-8"))
    groups = data["groups"]
    lengths = species_lengths()
    out = []
    for g, tmpl in groups.items():
        key = f"voice_{g}"
        p = resolve_voice(tmpl, None, float(tmpl["voice_length"]))
        out.append(Recipe(key, "voice", p, f"{_rel(path)} [groups.{g}]", tmpl.get("feel", tmpl.get("desc", "")), 0.0, default_seed(key), {"group": g}))
    for sid, sp in data["species"].items():
        key = f"roar_{sid}"
        g = sp["group"]
        if sid not in lengths:
            raise ValueError(f"roars.toml 의 {sid} 가 dinosaurs.json 에 없어요")
        p = resolve_voice(groups[g], sp, lengths[sid])
        out.append(Recipe(key, "roar", p, f"{_rel(path)} [species.{sid}]", sp.get("feel", ""), float(sp.get("level_db", 0.0)), int(sp.get("seed", default_seed(key))), {"group": g}))
    return out


def load_all() -> dict[str, Recipe]:
    recipes: dict[str, Recipe] = {}
    for r in load_sfx() + load_songs() + load_roars():
        if r.key in recipes:
            raise ValueError(f"같은 키가 두 번 있어요: {r.key}")
        recipes[r.key] = r
    return recipes


def synthesize(recipe: Recipe, seed: int | None = None) -> np.ndarray:
    """마무리 전 원래 소리."""
    s = recipe.seed if seed is None else seed
    if recipe.kind == "sfx":
        return render_sfx(recipe.data, s, SR)
    if recipe.kind in ("jingle", "bgm"):
        return render_song(recipe.data, s, SR)
    return render_voice(recipe.data, s, SR)


LOOP_PASSES = 2  # 두 바퀴 연주 → 두 번째 바퀴만 (명세 14-7)


def render(recipe: Recipe, seed: int | None = None) -> np.ndarray:
    """완성된 소리 (float64, -1~1). 효과음·징글·울음은 모노 (n,), BGM 은 스테레오 (n, 2) 한 바퀴."""
    s = recipe.seed if seed is None else seed
    if recipe.kind == "bgm":
        full, loop_n = render_loop(recipe.data, s, SR, passes=LOOP_PASSES)
        return master_bgm(full, loop_n, LOOP_PASSES, SR)
    return master(synthesize(recipe, seed), SR, recipe.level_db)
