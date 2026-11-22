"""필터: 저역/고역 통과, 시간에 따라 움직이는 저역 통과, 공명(모음 포먼트) 필터."""

import numpy as np
from scipy.signal import butter, lfilter, sosfilt


def lowpass(x: np.ndarray, sr: int, cutoff: float, order: int = 2) -> np.ndarray:
    if cutoff >= sr * 0.45:
        return x
    sos = butter(order, cutoff, btype="low", fs=sr, output="sos")
    return sosfilt(sos, x)


def highpass(x: np.ndarray, sr: int, cutoff: float, order: int = 2) -> np.ndarray:
    if cutoff <= 0:
        return x
    sos = butter(order, cutoff, btype="high", fs=sr, output="sos")
    return sosfilt(sos, x)


def lowpass_sweep(x: np.ndarray, sr: int, start: float, end: float, block: int = 128) -> np.ndarray:
    """저역 통과 차단 주파수를 start → end 로 (지수 곡선) 옮긴다. 바람·'슥' 소리에 쓴다.

    블록마다 계수를 바꾸고 필터 상태는 이어 붙인다(2차 Butterworth 한 단).
    """
    n = len(x)
    out = np.zeros(n)
    zi = np.zeros((1, 2))
    nyq_safe = sr * 0.45
    for i in range(0, n, block):
        frac = i / max(n - 1, 1)
        fc = min(start * (end / start) ** frac, nyq_safe)
        sos = butter(2, fc, btype="low", fs=sr, output="sos")
        out[i:i + block], zi = sosfilt(sos, x[i:i + block], zi=zi)
    return out


def resonator(x: np.ndarray, sr: int, freq: float, bandwidth: float) -> np.ndarray:
    """공명 필터(대역 통과, 가운데 이득 0dB). 모음 포먼트 하나."""
    freq = min(freq, sr * 0.45)
    q = max(freq / max(bandwidth, 1.0), 0.3)
    w0 = 2.0 * np.pi * freq / sr
    alpha = np.sin(w0) / (2.0 * q)
    b = np.array([alpha, 0.0, -alpha])
    a = np.array([1.0 + alpha, -2.0 * np.cos(w0), 1.0 - alpha])
    return lfilter(b / a[0], a / a[0], x)


def formant(x: np.ndarray, sr: int, formants: list[tuple[float, float, float]], shift: float = 1.0) -> np.ndarray:
    """(주파수, 대역폭, 이득) 목록의 공명 필터를 나란히 걸어 더한다 → '아·오·우' 같은 모음 느낌."""
    y = np.zeros_like(x)
    for f, bw, gain in formants:
        y += gain * resonator(x, sr, f * shift, bw * shift)
    return y
