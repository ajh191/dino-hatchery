"""파형. freq 는 샘플마다의 주파수 배열(Hz)이라 슬라이드·아르페지오·비브라토가 그대로 반영된다.

사각파·톱니파는 polyBLEP 으로 계단 모서리를 다듬어 앨리어싱(쇳소리)을 줄인다 → 칩튠 느낌은 살리고 귀는 편하게.
"""

import numpy as np

WAVES = ("square12", "square25", "square50", "triangle", "sine", "saw", "noise")
_DUTY = {"square12": 0.125, "square25": 0.25, "square50": 0.5}


def phase(freq: np.ndarray, sr: int) -> np.ndarray:
    """0 에서 시작하는 위상(0~1 사이클)."""
    inc = np.asarray(freq, dtype=np.float64) / sr
    ph = np.cumsum(inc) - inc
    return ph % 1.0


def _poly_blep(t: np.ndarray, dt: np.ndarray) -> np.ndarray:
    out = np.zeros_like(t)
    dt = np.maximum(dt, 1e-9)
    lo = t < dt
    x = t[lo] / dt[lo]
    out[lo] = x + x - x * x - 1.0
    hi = t > 1.0 - dt
    x = (t[hi] - 1.0) / dt[hi]
    out[hi] = x * x + x + x + 1.0
    return out


def square(freq: np.ndarray, sr: int, duty: float = 0.5) -> np.ndarray:
    ph = phase(freq, sr)
    dt = np.asarray(freq, dtype=np.float64) / sr
    y = np.where(ph < duty, 1.0, -1.0)
    y += _poly_blep(ph, dt)
    y -= _poly_blep((ph - duty) % 1.0, dt)
    # 듀티가 50% 가 아니면 평균이 0 이 아니다 → 빼서 DC 를 없앤다.
    return y - (2.0 * duty - 1.0)


def saw(freq: np.ndarray, sr: int) -> np.ndarray:
    ph = phase(freq, sr)
    dt = np.asarray(freq, dtype=np.float64) / sr
    return 2.0 * ph - 1.0 - _poly_blep(ph, dt)


def triangle(freq: np.ndarray, sr: int) -> np.ndarray:
    ph = phase(freq, sr)
    return 1.0 - 4.0 * np.abs(ph - 0.5)


def sine(freq: np.ndarray, sr: int) -> np.ndarray:
    return np.sin(2.0 * np.pi * phase(freq, sr))


def noise(n: int, sr: int, rng: np.random.Generator, rate=None) -> np.ndarray:
    """노이즈. rate(Hz, 배열 가능)를 주면 그 빠르기로 값을 바꾸는 옛 게임기식 노이즈(낮을수록 '부글', 높을수록 '쉬')."""
    if rate is None:
        return rng.uniform(-1.0, 1.0, n)
    rate = np.broadcast_to(np.asarray(rate, dtype=np.float64), (n,))
    steps = np.floor(np.cumsum(rate / sr)).astype(np.int64)
    values = rng.uniform(-1.0, 1.0, int(steps[-1]) + 2)
    return values[steps]


def oscillator(wave: str, freq: np.ndarray, sr: int, rng: np.random.Generator) -> np.ndarray:
    """wave 이름으로 파형 하나를 만든다. noise 는 freq 를 '값 바꾸는 빠르기'로 쓴다(0 이하이면 흰 노이즈)."""
    freq = np.asarray(freq, dtype=np.float64)
    if wave in _DUTY:
        return square(freq, sr, _DUTY[wave])
    if wave == "triangle":
        return triangle(freq, sr)
    if wave == "sine":
        return sine(freq, sr)
    if wave == "saw":
        return saw(freq, sr)
    if wave == "noise":
        if np.all(freq <= 0):
            return noise(len(freq), sr, rng)
        return noise(len(freq), sr, rng, rate=freq)
    raise ValueError(f"모르는 파형이에요: {wave!r} (쓸 수 있는 것: {', '.join(WAVES)})")
