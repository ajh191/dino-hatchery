"""울음소리 합성: 소리 원천(사각파·톱니파·사인파 + 약간의 노이즈) → 모음 공명 필터 → 음높이 곡선.

실제 공룡 소리는 알려져 있지 않으므로 모두 상상 소리다. 거친 찌그러짐·비명 같은 고음은 쓰지 않고, 끝은 늘 부드럽게 사라진다.
"""

import numpy as np

from . import env, filters, osc

# 모음 포먼트 (주파수 Hz, 대역폭 Hz, 이득). 아이 목소리 쪽 값. shift 로 몸 크기에 맞게 옮긴다.
VOWELS: dict[str, list[tuple[float, float, float]]] = {
    "a": [(850, 110, 1.0), (1220, 120, 0.55), (2810, 170, 0.12)],
    "o": [(500, 90, 1.0), (850, 100, 0.45), (2700, 160, 0.06)],
    "u": [(350, 70, 1.0), (750, 90, 0.30), (2500, 170, 0.04)],
    "e": [(450, 80, 1.0), (1900, 120, 0.40), (2700, 160, 0.14)],
    "i": [(300, 70, 1.0), (2200, 120, 0.30), (3000, 170, 0.10)],
}

SHAPES = ("arch", "rise", "fall", "wobble", "flat")


def base_pitch(length_m: float, k: float = 420.0, exponent: float = -0.35) -> float:
    """몸길이 → 기본 음높이(Hz). 작을수록 높다. 0.5m ≈ 535Hz, 2m ≈ 330Hz, 10m ≈ 187Hz, 30m ≈ 128Hz."""
    return k * max(length_m, 0.1) ** exponent


def _contour(shape: str, t: np.ndarray, amount: float) -> np.ndarray:
    if shape == "arch":
        return amount * np.sin(np.pi * t)
    if shape == "rise":
        return amount * t
    if shape == "fall":
        return amount * (1.0 - t)
    if shape == "wobble":
        return amount * 0.5 * np.sin(2.0 * np.pi * 2.0 * t)
    if shape == "flat":
        return np.zeros_like(t)
    raise ValueError(f"모르는 음높이 모양이에요: {shape!r} (쓸 수 있는 것: {', '.join(SHAPES)})")


def _syllable(p: dict, f0: float, step: float, vowel: str, n: int, sr: int, rng: np.random.Generator, last: bool) -> np.ndarray:
    t_sec = np.arange(n) / sr
    t = t_sec / max(n / sr, 1e-9)
    semis = step + _contour(p["shape"], t, float(p["contour"]))
    f = f0 * 2.0 ** (semis / 12.0)
    vib = p.get("vibrato") or {}
    if vib.get("depth"):
        f = f * 2.0 ** (float(vib["depth"]) * np.sin(2 * np.pi * float(vib["rate"]) * t_sec) / 12.0)

    src = np.zeros(n)
    for wave, weight in p["source"].items():
        if weight:
            src += float(weight) * osc.oscillator(wave, f, sr, rng)
    if p.get("noise"):
        src += float(p["noise"]) * filters.lowpass(osc.noise(n, sr, rng), sr, 2500.0)

    y = filters.formant(src, sr, VOWELS[vowel], shift=float(p["formant_shift"]))
    y += 0.12 * src  # 배음을 조금 남겨 폰 스피커에서도 들리게
    y = filters.lowpass(y, sr, float(p.get("lowpass", 5000.0)))

    trem = p.get("tremolo") or {}
    if trem.get("depth"):
        y *= 1.0 - float(trem["depth"]) * 0.5 * (1.0 - np.cos(2 * np.pi * float(trem["rate"]) * t_sec))

    release = float(p["release"]) * (1.8 if last else 1.0)  # 마지막 음절은 더 천천히 사라진다
    return y * env.adsr(n, sr, a=float(p["attack"]), d=0.0, s=1.0, r=release)


def _voice_line(p: dict, f0: float, sr: int, rng: np.random.Generator) -> np.ndarray:
    syl = int(p["syllables"])
    gap = float(p["gap"])
    dur = float(p["duration"])
    syl_n = int((dur - gap * (syl - 1)) / syl * sr)
    gap_n = int(gap * sr)
    steps = p.get("steps") or [0]
    vowels = p["vowels"]
    parts = []
    for i in range(syl):
        parts.append(_syllable(p, f0, float(steps[i % len(steps)]), vowels[i % len(vowels)], syl_n, sr, rng, i == syl - 1))
        if i < syl - 1:
            parts.append(np.zeros(gap_n))
    return np.concatenate(parts)


def render_voice(p: dict, seed: int, sr: int) -> np.ndarray:
    """p 는 그룹 템플릿과 공룡별 설정을 합친 값(roars.toml → render.resolve_voice)."""
    rng = np.random.default_rng(seed)
    f0 = float(p["f0"])
    y = _voice_line(p, f0, sr, rng)
    layer = p.get("layer")
    if layer:
        # 전설 공룡: 음 두 겹(풍성하게). 살짝 어긋난 높이로 겹쳐 합창처럼.
        f2 = f0 * 2.0 ** (float(layer["interval"]) / 12.0) * 1.003
        y2 = _voice_line(p, f2, sr, rng)
        m = min(len(y), len(y2))
        y = y[:m] + float(layer.get("level", 0.5)) * y2[:m]
    return y
