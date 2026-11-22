"""효과음 레시피 합성 (sfxr 계열). 레시피 하나 = 레이어 1~3개를 섞은 것.

레이어 항목 (recipes/sfx.toml):
  wave     = "square12" | "square25" | "square50" | "triangle" | "sine" | "saw" | "noise"
  freq     = 시작 Hz 또는 [시작, 끝] (noise 는 값 바꾸는 빠르기, 0 이면 흰 노이즈)
  slide    = "exp"(기본) | "linear"
  arp      = {steps = [0, 4, 7], rate = 20, loop = false}
  vibrato  = {depth = 0.3, rate = 6, delay = 0}
  env      = {a = 0.005, d = 0.05, s = 0.0, r = 0.05}
  lowpass  = Hz 또는 [시작, 끝] (움직이는 저역 통과) / highpass = Hz
  volume   = 0~1 (기본 0.7)
  start    = 시작 시각(초, 기본 0)
  length   = 이 레이어 길이(초, 기본: 레시피 length - start)
  repeat   = {count = 3, interval = 0.06, pitch_step = 0, jitter = 0, volume_step = 0}
             같은 소리를 여러 번(보글보글·톡톡). jitter 는 반음 단위 무작위 흔들림(고정 시드).
"""

import numpy as np

from . import env, filters, osc
from .pitch import freq_curve

DEFAULT_ENV = {"a": 0.005, "d": 0.05, "s": 0.0, "r": 0.05}


def _render_once(layer: dict, n: int, sr: int, rng: np.random.Generator, pitch_shift: float) -> np.ndarray:
    freq = layer.get("freq", 440.0)
    start_f, end_f = (freq[0], freq[1]) if isinstance(freq, list) else (freq, None)
    mul = 2.0 ** (pitch_shift / 12.0)
    start_f = start_f * mul
    end_f = end_f * mul if end_f is not None else None
    wave = layer.get("wave", "square50")
    if wave == "noise" and start_f <= 0:
        f = np.zeros(n)
    else:
        f = freq_curve(n, sr, start_f, end_f, layer.get("slide", "exp"), layer.get("arp"), layer.get("vibrato"))
    y = osc.oscillator(wave, f, sr, rng)
    lp = layer.get("lowpass")
    if isinstance(lp, list):
        y = filters.lowpass_sweep(y, sr, lp[0], lp[1])
    elif lp:
        y = filters.lowpass(y, sr, lp)
    if layer.get("highpass"):
        y = filters.highpass(y, sr, layer["highpass"])
    e = {**DEFAULT_ENV, **layer.get("env", {})}
    return y * env.adsr(n, sr, e["a"], e["d"], e["s"], e["r"])


def render_layer(layer: dict, total: float, sr: int, rng: np.random.Generator) -> np.ndarray:
    """레이어 하나를 레시피 전체 길이(total 초) 배열에 놓아 돌려준다."""
    out = np.zeros(int(total * sr))
    start = float(layer.get("start", 0.0))
    rep = layer.get("repeat", {"count": 1, "interval": 0.0})
    count = int(rep.get("count", 1))
    interval = float(rep.get("interval", 0.0))
    default_len = (interval if count > 1 else total - start)
    length = float(layer.get("length", default_len))
    volume = float(layer.get("volume", 0.7))
    for i in range(count):
        shift = i * float(rep.get("pitch_step", 0.0))
        jitter = float(rep.get("jitter", 0.0))
        if jitter:
            shift += rng.uniform(-jitter, jitter)
        gain = volume * 10 ** (i * float(rep.get("volume_step", 0.0)) / 20)
        at = int((start + i * interval) * sr)
        n = min(int(length * sr), len(out) - at)
        if n <= 0:
            break
        out[at:at + n] += gain * _render_once(layer, n, sr, rng, shift)
    return out


def render_sfx(recipe: dict, seed: int, sr: int) -> np.ndarray:
    rng = np.random.default_rng(seed)
    total = float(recipe["length"])
    layers = recipe.get("layers", [])
    if not 1 <= len(layers) <= 3:
        raise ValueError(f"레이어는 1~3개여야 해요 (지금 {len(layers)}개)")
    return sum(render_layer(layer, total, sr, rng) for layer in layers)
