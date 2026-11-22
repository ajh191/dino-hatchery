"""합성 부품·악보·울음소리 설정 테스트."""

import numpy as np
import pytest

import catalog
from synth import SR, env, osc
from synth.notes import note_freq, note_to_midi
from synth.pitch import freq_curve
from synth.sequencer import parse_notes, total_beats
from synth.voice import base_pitch


def test_note_names():
    assert note_freq("A4") == pytest.approx(440.0)
    assert note_freq("C5") == pytest.approx(523.25, abs=0.01)
    assert note_to_midi("F#4") == note_to_midi("Gb4") == 66
    with pytest.raises(ValueError):
        note_to_midi("H2")


def test_score_parser():
    events = parse_notes("C5 8, E5+G5 4., R 16, A4 8t")
    assert events == [(["C5"], 0.5), (["E5", "G5"], 1.5), ([], 0.25), (["A4"], pytest.approx(1 / 3))]
    with pytest.raises(ValueError):
        parse_notes("C5")


def test_slide_arp_vibrato():
    n = SR // 10
    f = freq_curve(n, SR, 400, 800)
    assert f[0] == pytest.approx(400) and f[-1] == pytest.approx(800, rel=0.01)
    arp = freq_curve(n, SR, 400, arp={"steps": [0, 12], "rate": 20})
    assert arp[0] == pytest.approx(400) and arp[-1] == pytest.approx(800)
    vib = freq_curve(SR, SR, 400, vibrato={"depth": 1.0, "rate": 10})
    assert vib.max() > 400 * 1.04 and vib.min() < 400 / 1.04


def test_adsr_ends_silent_and_never_jumps():
    e = env.adsr(SR // 5, SR, a=0.0, d=0.05, s=0.5, r=0.05)
    assert e[0] == 0.0 and e[-1] < 1e-3
    assert np.max(np.abs(np.diff(e))) < 0.05  # 어택 최소 1ms


def test_square_duty_has_no_dc():
    for duty in (0.125, 0.25, 0.5):
        y = osc.square(np.full(SR, 441.0), SR, duty)
        assert abs(y.mean()) < 0.01


def test_noise_uses_given_rng():
    a = osc.noise(1000, SR, np.random.default_rng(7), rate=4000)
    b = osc.noise(1000, SR, np.random.default_rng(7), rate=4000)
    assert np.array_equal(a, b)


# ─── 징글 ───

def test_jingles_get_longer_with_grade(rendered):
    lengths = [len(rendered[f"jingle_hatch_{g}"]) for g in ("common", "rare", "legendary")]
    assert lengths == sorted(lengths)
    assert len(rendered["jingle_hatch_legendary"]) / SR == pytest.approx(4.0, abs=0.3)


def test_jingle_channels_line_up(recipes):
    for key, r in recipes.items():
        if r.kind != "jingle":
            continue
        beats = {ch: total_beats(v["notes"]) for ch, v in r.data["channels"].items()}
        assert len(set(beats.values())) == 1, f"{key}: 채널 길이가 달라요 {beats}"


# ─── 울음소리 ───

def test_smaller_dinosaur_has_higher_base_pitch():
    assert base_pitch(0.5) > base_pitch(2) > base_pitch(10) > base_pitch(30)


def test_every_species_has_one_group_and_groups_cover_spec(recipes):
    roars = {k: r for k, r in recipes.items() if r.kind == "roar"}
    assert {k.removeprefix("roar_") for k in roars} == set(catalog.SPECIES)
    assert {r.extra["group"] for r in roars.values()} == set(catalog.VOICE_GROUPS)


def test_same_group_dinosaurs_sound_different(recipes):
    seen: dict[tuple, str] = {}
    for key, r in recipes.items():
        if r.kind != "roar":
            continue
        p = r.data
        sig = (r.extra["group"], round(p["f0"]), p["syllables"], tuple(p["vowels"]), round(p["duration"], 2), tuple(p.get("steps", [])), p["shape"])
        assert sig not in seen, f"{key} 와 {seen.get(sig)} 가 같은 소리예요"
        seen[sig] = key
    by_group: dict[str, set] = {}
    for r in recipes.values():
        if r.kind == "roar":
            by_group.setdefault(r.extra["group"], set()).add(round(r.data["f0"]))
    for g, pitches in by_group.items():
        assert len(pitches) >= 2, f"{g} 그룹 공룡들이 모두 같은 음높이예요"


def test_legendary_roars_are_longer_and_layered(recipes):
    for sid in catalog.LEGENDARY:
        p = recipes[f"roar_{sid}"].data
        assert 1.2 <= p["duration"] <= 1.5
        assert p.get("layer"), f"{sid}: 전설은 음 두 겹"
