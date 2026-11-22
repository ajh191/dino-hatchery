"""BGM 4곡 (명세 14-2, 14-7 '징글·BGM 작곡'): 패턴 + 순서 · 두 바퀴 루프 · 스테레오 · 길이 · -16 LUFS · 이음새."""

import io

import numpy as np
import pytest
import soundfile as sf

import build
import catalog
import check
import oggio
from synth import SR
from synth.sequencer import CHANNELS, _text, loop_beats, pan_gains, render_loop, total_beats

BGM = ["bgm_main", "bgm_runner", "bgm_meteor", "bgm_quiz"]


@pytest.mark.parametrize("key", BGM)
def test_score_is_patterns_plus_order_in_whole_bars(key, recipes):
    song = recipes[key].data
    assert song["order"] and set(song["order"]) <= set(song["patterns"])
    for name, pattern in song["patterns"].items():
        lengths = {ch: total_beats(_text(v)) for ch, v in pattern.items()}
        assert set(pattern) <= set(CHANNELS)
        assert len(set(lengths.values())) == 1, f"{key} {name}: 채널 박 수가 달라요 {lengths}"
        assert next(iter(lengths.values())) % 4 == 0, f"{key} {name}: 4/4 마디로 떨어지지 않아요"
    assert {"sq1", "sq2", "tri"} <= {ch for p in song["patterns"].values() for ch in p}


@pytest.mark.parametrize("key", BGM)
def test_loop_length_in_spec_range(key, rendered, entries):
    e = entries[key]
    seconds = len(rendered[key]) / SR
    assert e.min_s <= seconds <= e.max_s
    assert (e.min_s, e.max_s) == ((25.0, 40.0) if key == "bgm_meteor" else (60.0, 120.0))


@pytest.mark.parametrize("key", BGM)
def test_second_pass_is_an_exact_steady_loop(key, recipes):
    """두 번째 바퀴 = 세 번째 바퀴 → 잘라 낸 두 번째 바퀴를 반복하면 실제로 계속 연주한 것과 똑같다(이음새가 없다)."""
    r = recipes[key]
    full, n = render_loop(r.data, r.seed, SR, passes=3)
    assert n == int(round(loop_beats(r.data))) * int(round(SR * 60 / r.data["bpm"]))
    np.testing.assert_allclose(full[n:2 * n], full[2 * n:3 * n], atol=1e-12)
    # 첫 바퀴는 앞 바퀴 꼬리가 없어서 끝 음이 길게 남는 곡(main·quiz)에서는 처음이 다르다 → 그래서 버리고 두 번째 바퀴를 쓴다.


@pytest.mark.parametrize("key", BGM)
def test_stereo_melody_and_harmony_spread(key, recipes, rendered):
    y = rendered[key]
    assert y.shape[1] == 2
    assert not np.allclose(y[:, 0], y[:, 1])
    ch = recipes[key].data["channels"]
    assert ch["sq1"]["pan"] < 0 < ch["sq2"]["pan"]  # 멜로디 왼쪽, 화음 오른쪽
    assert abs(ch["sq1"]["pan"]) <= 0.4 and abs(ch["sq2"]["pan"]) <= 0.4  # '살짝'
    corr = np.corrcoef(y[:, 0], y[:, 1])[0, 1]
    assert corr > 0.6, "좌우가 너무 따로 놀아요"


def test_pan_law():
    assert pan_gains(0.0) == pytest.approx((1.0, 1.0))
    left, right = pan_gains(-0.3)
    assert left > 1.0 > right


@pytest.mark.parametrize("key", BGM)
def test_encoded_file_hits_minus_16_lufs_and_seamless(key, rendered):
    data = oggio.encode(rendered[key], quality=oggio.BGM_VORBIS_QUALITY)
    y, sr = sf.read(io.BytesIO(data))
    from synth.master import lufs, peak_db

    assert abs(lufs(y, sr) - (-16.0)) <= 1.0
    assert peak_db(y) <= check.PEAK_LIMIT_DB
    assert check.seam_ratio(y, sr) <= check.SEAM_MAX_RATIO


def test_seam_check_catches_a_bad_loop(rendered):
    y = rendered["bgm_main"]
    assert check.seam_ratio(y, SR) <= check.SEAM_MAX_RATIO
    cut = y[: len(y) - int(0.137 * SR)]  # 한 바퀴를 엉뚱한 곳에서 자르면 끝 → 처음이 튄다
    assert check.seam_ratio(cut, SR) > check.SEAM_MAX_RATIO


def test_moods_are_clearly_different(recipes, rendered):
    songs = {k: recipes[k].data for k in BGM}
    assert len({s["bpm"] for s in songs.values()}) == 4
    assert len({s["key_signature"] for s in songs.values()}) == 4
    # 러닝·운석은 빠르고 퀴즈는 느리며, 퀴즈는 드럼이 거의 없다.
    assert songs["bgm_meteor"]["bpm"] > songs["bgm_runner"]["bpm"] > songs["bgm_main"]["bpm"] > songs["bgm_quiz"]["bpm"]
    assert songs["bgm_quiz"]["channels"]["noise"]["volume"] < 0.5 * songs["bgm_main"]["channels"]["noise"]["volume"]


def test_meteor_starts_right_away(rendered):
    """운석 부수기는 도입부 없이 첫 박부터 신나게: 처음 0.2초 안에 곡 평균만큼 소리가 난다."""
    y = rendered["bgm_meteor"].mean(axis=1)
    first = np.sqrt(np.mean(y[: int(0.2 * SR)] ** 2))
    assert first >= 0.5 * np.sqrt(np.mean(y**2))


def test_seam_clip_is_end_then_start(rendered):
    y = rendered["bgm_quiz"]
    clip = build.seam_clip(y)
    k = int(build.SEAM_CLIP_S * SR)
    assert len(clip) == 2 * k
    mid = slice(k - 100, k + 100)
    np.testing.assert_allclose(clip[mid], np.concatenate([y[-100:], y[:100]]))


def test_catalog_has_four_bgm_and_none_planned():
    bgm = [e for e in catalog.entries() if e.kind == catalog.KIND_BGM]
    assert [e.key for e in bgm] == BGM
    assert all(not e.planned and e.stereo for e in bgm)
