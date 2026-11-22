"""음높이 곡선: 시작 → 끝 슬라이드, 아르페지오(음 바꾸기), 비브라토(떨림)."""

import numpy as np


def freq_curve(
    n: int,
    sr: int,
    start: float,
    end: float | None = None,
    slide: str = "exp",
    arp: dict | None = None,
    vibrato: dict | None = None,
) -> np.ndarray:
    """샘플 n 개 길이의 주파수 배열(Hz).

    arp     = {steps = [0, 4, 7], rate = 20 (초당 바뀌는 횟수), loop = false}
              loop=false 면 마지막 음에 머문다(짧은 상승 '띠리링'), true 면 되풀이.
    vibrato = {depth = 0.3 (반음), rate = 6 (Hz), delay = 0.0 (초)}
    """
    t = np.arange(n) / sr
    dur = max(n / sr, 1e-9)
    if end is None or end == start:
        f = np.full(n, float(start))
    elif slide == "linear":
        f = start + (end - start) * (t / dur)
    else:
        f = start * (end / start) ** (t / dur)

    if arp:
        steps = np.asarray(arp["steps"], dtype=np.float64)
        idx = np.floor(t * float(arp["rate"])).astype(np.int64)
        idx = idx % len(steps) if arp.get("loop", False) else np.minimum(idx, len(steps) - 1)
        f = f * 2.0 ** (steps[idx] / 12.0)

    if vibrato:
        depth = float(vibrato.get("depth", 0.3))
        rate = float(vibrato.get("rate", 6.0))
        delay = float(vibrato.get("delay", 0.0))
        onset = np.clip((t - delay) / 0.05, 0.0, 1.0)
        f = f * 2.0 ** (depth * onset * np.sin(2.0 * np.pi * rate * t) / 12.0)
    return f
