"""엔벨로프: ADSR · 페이드."""

import numpy as np


def adsr(n: int, sr: int, a: float = 0.005, d: float = 0.05, s: float = 0.0, r: float = 0.05) -> np.ndarray:
    """길이 n 샘플 안에 어택 → 디케이 → 서스테인 → 릴리즈를 넣는다(릴리즈는 끝에서 0 으로).

    a·d·r 합이 소리 길이보다 길면 비율대로 줄인다. 어택은 최소 1ms(갑자기 터지는 '틱' 방지).
    """
    if n <= 0:
        return np.zeros(0)
    total = n / sr
    a = max(a, 0.001)
    span = a + d + r
    if span > total:
        k = total / span
        a, d, r = a * k, d * k, r * k
    na, nd, nr = int(a * sr), int(d * sr), int(r * sr)
    ns = max(n - na - nd - nr, 0)
    parts = [
        np.linspace(0.0, 1.0, na, endpoint=False) ** 1.5,  # 살짝 둥근 어택
        1.0 - (1.0 - s) * (1.0 - np.exp(-5.0 * np.linspace(0.0, 1.0, nd))) / (1.0 - np.exp(-5.0)) if nd else np.zeros(0),
        np.full(ns, s),
        s * np.cos(np.linspace(0.0, np.pi / 2, nr)) ** 2 if nr else np.zeros(0),
    ]
    env = np.concatenate(parts)
    if len(env) < n:
        env = np.pad(env, (0, n - len(env)))
    return env[:n]


def fade(x: np.ndarray, sr: int, ms: float = 5.0) -> np.ndarray:
    """시작·끝 ms 동안 선형 페이드 → 파일 앞뒤 '틱' 방지."""
    y = np.array(x, dtype=np.float64, copy=True)
    k = min(int(sr * ms / 1000.0), len(y) // 2)
    if k > 0:
        ramp = np.linspace(0.0, 1.0, k)
        y[:k] *= ramp
        y[-k:] *= ramp[::-1]
    return y
