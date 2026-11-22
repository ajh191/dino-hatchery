"""마무리 처리와 크기 재기.

결정(D-247):
- 크기는 '들리는 부분의 K 가중 평균 크기'로 잰다: K 가중(BS.1770, pyloudnorm 의 필터)을 걸고 10ms 조각으로 나눠
  가장 큰 조각보다 20dB 이상 작은 조각(꼬리·조용한 틈)은 빼고 평균 낸다. 0.4초보다 짧은 효과음도 같은 방법으로 잴 수 있다.
- 모든 효과음·징글·울음소리를 같은 목표 크기(TARGET_LOUDNESS_DB + 레시피의 level_db)로 맞춘 뒤
  최고점이 PEAK_CEILING_DB 를 넘으면 그만큼 줄인다(찌그러뜨리지 않음). OGG 로 바꾸면 최고점이 조금 올라가므로
  검사 기준(-3dBFS)보다 여유를 둔다.
"""

import numpy as np
from pyloudnorm.iirfilter import IIRfilter

from . import env, filters

TARGET_LOUDNESS_DB = -21.0
PEAK_CEILING_DB = -3.8
LOWPASS_HZ = 9000.0  # 귀 보호: 9kHz 위는 줄인다(명세 14-7 자동 검사).
HIGHPASS_HZ = 40.0  # DC·폰 스피커가 못 내는 낮은 웅웅거림 제거
FADE_MS = 5.0


def k_weight(x: np.ndarray, sr: int) -> np.ndarray:
    shelf = IIRfilter(4.0, 1 / np.sqrt(2), 1500.0, sr, "high_shelf")
    hp = IIRfilter(0.0, 0.5, 38.0, sr, "high_pass")
    return hp.apply_filter(shelf.apply_filter(x))


def active_loudness_db(x: np.ndarray, sr: int, gate_db: float = 20.0) -> float:
    """들리는 부분의 K 가중 평균 크기(dB, 0 = 꽉 찬 사인파 기준과 비슷)."""
    y = k_weight(np.asarray(x, dtype=np.float64), sr)
    frame = max(int(sr * 0.01), 1)
    usable = len(y) // frame * frame
    if usable == 0:
        return -120.0
    power = (y[:usable].reshape(-1, frame) ** 2).mean(axis=1)
    if power.max() <= 0:
        return -120.0
    keep = power >= power.max() * 10 ** (-gate_db / 10)
    return float(10 * np.log10(power[keep].mean() + 1e-20))


def peak_db(x: np.ndarray) -> float:
    p = float(np.max(np.abs(x))) if len(x) else 0.0
    return 20 * np.log10(p) if p > 0 else -120.0


BGM_TARGET_LUFS = -16.0  # 명세 14-1 "BGM 약 -16 LUFS"


def lufs(x: np.ndarray, sr: int) -> float:
    """통합 크기(LUFS, BS.1770). 모노·스테레오 모두."""
    import pyloudnorm

    return float(pyloudnorm.Meter(sr).integrated_loudness(np.asarray(x, dtype=np.float64)))


def master_bgm(full: np.ndarray, loop_n: int, passes: int, sr: int) -> np.ndarray:
    """두 바퀴 연주(스테레오) → DC 제거 · 40Hz 고역 · 9kHz 저역 통과(전체에 걸어 필터 상태가 이음새에서도 이어짐)
    → 마지막 바퀴만 잘라 → -16 LUFS → 최고점 제한. 페이드는 넣지 않는다(넣으면 이음새에서 소리가 꺼졌다 켜진다)."""
    y = np.asarray(full, dtype=np.float64)
    y = y - y.mean(axis=0)
    y = np.stack([filters.lowpass(filters.highpass(y[:, c], sr, HIGHPASS_HZ), sr, LOWPASS_HZ, order=4) for c in range(y.shape[1])], axis=1)
    seg = y[loop_n * (passes - 1):loop_n * passes].copy()
    seg *= 10 ** ((BGM_TARGET_LUFS - lufs(seg, sr)) / 20)
    ceiling = 10 ** (PEAK_CEILING_DB / 20)
    peak = np.max(np.abs(seg))
    if peak > ceiling:
        seg *= ceiling / peak
    return seg


def master(x: np.ndarray, sr: int, level_db: float = 0.0) -> np.ndarray:
    """DC 제거 → 40Hz 고역 통과 → 9kHz 저역 통과 → 목표 크기 → 최고점 제한 → 5ms 페이드."""
    y = np.asarray(x, dtype=np.float64)
    y = y - y.mean()
    y = filters.highpass(y, sr, HIGHPASS_HZ, order=2)
    y = filters.lowpass(y, sr, LOWPASS_HZ, order=4)
    y = env.fade(y, sr, FADE_MS)
    gain_db = TARGET_LOUDNESS_DB + level_db - active_loudness_db(y, sr)
    y = y * 10 ** (gain_db / 20)
    ceiling = 10 ** (PEAK_CEILING_DB / 20)
    peak = np.max(np.abs(y))
    if peak > ceiling:
        y = y * (ceiling / peak)
    y = y - y.mean()
    return env.fade(y, sr, FADE_MS)
