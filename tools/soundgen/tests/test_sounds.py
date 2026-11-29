"""명세 14-7 요구: 같은 시드면 같은 결과 · 모든 키 생성 · 최고점 -3dBFS 이하 · 시작·끝 페이드."""

import io
import json

import numpy as np
import pytest
import soundfile as sf

import build
import catalog
import check
import oggio
import render
from synth import SR
from synth.master import peak_db

ALL_KEYS = [e.key for e in catalog.entries() if not e.planned]


# ─── 모든 키 생성 ───

def test_recipe_keys_match_spec_list(recipes):
    assert build.validate_keys(recipes) == []


def test_app_sound_key_enum_matches_spec_list():
    assert build.validate_app_keys() == []


def test_app_keys_expand_variants():
    text = (
        '    EGG_TAP("egg_tap", SoundKind.SFX, SoundBundle.HATCHERY, variants = 3, pitchJitter = true),\n'
        '    UI_TAP("ui_tap", SoundKind.SFX, SoundBundle.COMMON),\n'
    )
    assert build.app_keys(text) == {"egg_tap_1", "egg_tap_2", "egg_tap_3", "ui_tap"}


def test_voices_json_is_up_to_date():
    assert build.VOICES_JSON.read_text(encoding="utf-8") == build.voices_json(), "build.py 를 다시 돌려 voices.json 을 새로 만들어요"
    voices = json.loads(build.voices_json())["voices"]
    assert set(voices) == set(catalog.SPECIES)
    assert all(0.5 <= v["rate"] <= 2.0 for v in voices.values())
    assert {v["group"] for v in voices.values()} == set(catalog.VOICE_GROUPS)


def test_spec_list_has_every_14_4_variant():
    keys = set(catalog.by_key())
    for base in ("egg_tap", "run_coin", "meteor_hit"):
        assert {f"{base}_1", f"{base}_2", f"{base}_3"} <= keys
    assert len([k for k in keys if k.startswith("jingle_")]) == 10
    assert len([k for k in keys if k.startswith("voice_")]) == 6
    assert len([k for k in keys if k.startswith("roar_")]) == 30


@pytest.mark.parametrize("key", ALL_KEYS)
def test_every_key_renders_within_length(key, rendered, entries):
    y = rendered[key]
    e = entries[key]
    assert np.all(np.isfinite(y))
    assert np.max(np.abs(y)) > 0.05, "소리가 거의 없어요"
    assert e.min_s <= len(y) / SR <= e.max_s
    assert y.ndim == (2 if e.stereo else 1)


# ─── 같은 시드 → 같은 결과 ───

@pytest.mark.parametrize("key", ALL_KEYS)
def test_same_seed_same_sound(key, recipes, rendered):
    assert np.array_equal(render.render(recipes[key]), rendered[key])


def test_different_seed_changes_noise(recipes):
    r = recipes["egg_crack_1"]  # 노이즈 레이어가 있는 소리
    assert not np.array_equal(render.render(r, seed=1), render.render(r, seed=2))


def test_seed_is_fixed_per_key(recipes):
    assert recipes["ui_tap"].seed == render.default_seed("ui_tap")
    assert len({r.seed for r in recipes.values()}) == len(recipes)


@pytest.mark.parametrize("key", ["ui_tap", "egg_hatch", "jingle_hatch_legendary", "roar_tyrannosaurus"])
def test_ogg_bytes_are_identical_for_same_sound(key, rendered):
    assert oggio.encode(rendered[key]) == oggio.encode(rendered[key])


# ─── 최고점 -3dBFS 이하 (OGG 로 바꾼 뒤에도) ───

@pytest.mark.parametrize("key", ALL_KEYS)
def test_peak_below_minus_3_dbfs(key, rendered):
    y = rendered[key]
    assert peak_db(y) <= check.PEAK_LIMIT_DB
    decoded, sr = sf.read(io.BytesIO(oggio.encode(y)))
    assert sr == SR
    assert peak_db(decoded) <= check.PEAK_LIMIT_DB


# ─── 시작·끝 페이드 ───

FADED_KEYS = [e.key for e in catalog.entries() if not e.planned and e.kind != catalog.KIND_BGM]


@pytest.mark.parametrize("key", FADED_KEYS)  # BGM 은 루프라 페이드가 없다 (test_bgm.py 에서 이음새 검사)
def test_starts_and_ends_with_fade(key, rendered):
    y = rendered[key]
    peak = np.max(np.abs(y))
    one_ms = int(SR * 0.001)
    assert abs(y[0]) < 1e-3 and abs(y[-1]) < 1e-3
    assert np.max(np.abs(y[:one_ms])) <= 0.25 * peak
    assert np.max(np.abs(y[-one_ms:])) <= 0.25 * peak


# ─── 검사기 자체가 나쁜 소리를 잡는지 ───

def _write(tmp_path, name, y, sr=SR):
    path = tmp_path / f"{name}.ogg"
    path.write_bytes(oggio.encode(y, sr))
    return path


def test_checker_passes_good_file(tmp_path, rendered, entries):
    path = _write(tmp_path, "ui_tap", rendered["ui_tap"])
    assert check.check_file(entries["ui_tap"], path).errors == []


def test_checker_catches_loud_clicky_harsh_sound(tmp_path, entries):
    t = np.arange(int(0.3 * SR)) / SR
    harsh = 0.99 * np.sign(np.sin(2 * np.pi * 7000 * t))  # 꽉 찬 고음 사각파, 페이드 없음
    r = check.check_file(entries["ui_tap"], _write(tmp_path, "ui_tap", harsh))
    text = " ".join(r.errors)
    assert "최고점" in text and "6kHz" in text and "페이드" in text


def test_checker_catches_wrong_length_and_missing(tmp_path, rendered, entries):
    long = np.tile(rendered["ui_tap"], 60)  # 3초 → 효과음 범위(1.5초) 밖
    r = check.check_file(entries["ui_tap"], _write(tmp_path, "ui_tap", long))
    assert any("길이" in e for e in r.errors)
    assert check.check_file(entries["ui_back"], tmp_path / "ui_back.ogg").errors == ["파일이 없어요"]
