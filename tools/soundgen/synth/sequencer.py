"""악보(사람이 읽는 텍스트) → 4채널 칩튠 음악.

악보 한 줄 = 쉼표로 나눈 음표들. 음표 = "음이름 길이".
  길이: 1(온음표) 2 4 8 16 32, 뒤에 '.' 은 점음표(1.5배), 't' 는 셋잇단(2/3배)
  음이름: C5, F#4, Bb3 / 쉼표 R / 화음 C5+E5+G5
  드럼(노이즈 채널): K(작은 북 '둥') S(부드러운 '착') H(아주 작은 '츠') T(작은 북 굴리기용 '두') R(쉼)
예: "C5 8, E5 8, G5 4., R 8"

채널 역할(명세 14-7): sq1 = 멜로디(사각파), sq2 = 화음·맞받는 선율(사각파), tri = 베이스(삼각파), noise = 작고 부드러운 드럼.
노래 파일(songs/*.toml)은 채널마다 notes(문자열 또는 문자열 목록)를 쓰거나,
[patterns.이름] 에 채널별 악보를 두고 order = ["A", "A", "B"] 로 순서를 정한다(BGM 용).
"""

import re

import numpy as np

from . import env, filters, osc
from .notes import note_freq

DRUMS = ("K", "S", "H", "T")
CHANNELS = ("sq1", "sq2", "tri", "noise")

INSTRUMENT_DEFAULTS: dict[str, dict] = {
    "sq1": {"wave": "square50", "volume": 0.45, "lowpass": 4200, "env": {"a": 0.004, "d": 0.08, "s": 0.6, "r": 0.06}, "gate": 0.85},
    "sq2": {"wave": "square25", "volume": 0.25, "lowpass": 3800, "env": {"a": 0.004, "d": 0.08, "s": 0.5, "r": 0.06}, "gate": 0.8},
    "tri": {"wave": "triangle", "volume": 0.6, "lowpass": 3000, "env": {"a": 0.003, "d": 0.05, "s": 0.8, "r": 0.04}, "gate": 0.9},
    "noise": {"wave": "noise", "volume": 0.3},
}

_TOKEN_RE = re.compile(r"^\s*([A-Za-z0-9#+]+)\s+(\d+)([.t]?)\s*$")


def parse_notes(text: str) -> list[tuple[list[str], float]]:
    """악보 → [(음이름 목록(쉼표면 빈 목록), 박 수(4분음표 = 1))]."""
    events = []
    for raw in text.split(","):
        if not raw.strip():
            continue
        m = _TOKEN_RE.match(raw)
        if not m:
            raise ValueError(f"음표를 읽을 수 없어요: {raw.strip()!r} (예: 'C5 8', 'R 4', 'C5+E5 2.')")
        pitch, value, mod = m.groups()
        beats = 4.0 / int(value)
        if mod == ".":
            beats *= 1.5
        elif mod == "t":
            beats *= 2.0 / 3.0
        names = [] if pitch.upper() == "R" else pitch.split("+")
        events.append((names, beats))
    return events


def total_beats(text: str) -> float:
    return sum(b for _, b in parse_notes(text))


def _drum(name: str, n: int, sr: int, rng: np.random.Generator) -> np.ndarray:
    t = np.arange(n) / sr
    if name == "K":  # 낮은 '둥' (사인 + 낮은 노이즈, 음높이가 살짝 내려감)
        f = 150.0 * (60.0 / 150.0) ** np.clip(t / 0.12, 0, 1)
        y = 0.9 * osc.sine(f, sr) + 0.25 * filters.lowpass(osc.noise(n, sr, rng), sr, 400.0)
        return y * env.adsr(n, sr, a=0.002, d=0.12, s=0.0, r=0.02)
    if name == "S":  # 부드러운 '착'
        y = filters.lowpass(osc.noise(n, sr, rng), sr, 3000.0) + 0.3 * osc.triangle(np.full(n, 220.0), sr)
        return 0.7 * y * env.adsr(n, sr, a=0.002, d=0.09, s=0.0, r=0.02)
    if name == "H":  # 아주 작은 '츠'
        y = filters.highpass(filters.lowpass(osc.noise(n, sr, rng), sr, 6000.0), sr, 2500.0)
        return 0.35 * y * env.adsr(n, sr, a=0.001, d=0.035, s=0.0, r=0.01)
    if name == "T":  # 북 굴리기용 작은 '두'
        y = filters.lowpass(osc.noise(n, sr, rng, rate=3000.0), sr, 1500.0)
        return 0.6 * y * env.adsr(n, sr, a=0.002, d=0.05, s=0.0, r=0.01)
    raise ValueError(f"모르는 드럼이에요: {name!r} (쓸 수 있는 것: {', '.join(DRUMS)})")


def _channel_notes(song: dict, ch: str) -> str:
    """채널 악보 한 줄. order 가 있으면 패턴을 순서대로 이어 붙이고, 패턴에 없는 채널은 그 길이만큼 쉰다."""
    if "order" in song:
        parts = []
        for name in song["order"]:
            pattern = song["patterns"][name]
            length = max(total_beats(v) for v in pattern.values())
            text = pattern.get(ch)
            if text:
                parts.append(text)
                rest = length - total_beats(text)
            else:
                rest = length
            if rest > 1e-9:
                parts.append(_rests(rest))
        return ", ".join(parts)
    notes = song.get("channels", {}).get(ch, {}).get("notes", "")
    return ", ".join(notes) if isinstance(notes, list) else notes


def _rests(beats: float) -> str:
    out = []
    for value, b in ((1, 4.0), (2, 2.0), (4, 1.0), (8, 0.5), (16, 0.25), (32, 0.125)):
        while beats >= b - 1e-9:
            out.append(f"R {value}")
            beats -= b
    return ", ".join(out)


def render_song(song: dict, seed: int, sr: int, tail: float = 0.35) -> np.ndarray:
    rng = np.random.default_rng(seed)
    spb = 60.0 / float(song["bpm"])
    tracks = []
    for ch in CHANNELS:
        text = _channel_notes(song, ch)
        if not text.strip():
            continue
        inst = {**INSTRUMENT_DEFAULTS[ch], **song.get("channels", {}).get(ch, {})}
        inst.pop("notes", None)
        events = parse_notes(text)
        length = sum(b for _, b in events) * spb + tail
        track = np.zeros(int(length * sr) + 1)
        at = 0.0
        for names, beats in events:
            dur = beats * spb
            i0 = int(at * sr)
            for name in names:
                if ch == "noise":
                    n = int(min(dur, 0.25) * sr)
                    y = _drum(name, n, sr, rng)
                else:
                    e = {**INSTRUMENT_DEFAULTS[ch]["env"], **inst.get("env", {})}
                    n = int((dur * float(inst["gate"]) + e["r"]) * sr)
                    f = np.full(n, note_freq(name))
                    vib = inst.get("vibrato")
                    if vib:
                        tt = np.arange(n) / sr
                        onset = np.clip((tt - float(vib.get("delay", 0.15))) / 0.1, 0, 1)
                        f = f * 2.0 ** (float(vib["depth"]) * onset * np.sin(2 * np.pi * float(vib["rate"]) * tt) / 12.0)
                    y = osc.oscillator(inst["wave"], f, sr, rng) * env.adsr(n, sr, e["a"], e["d"], e["s"], e["r"])
                    y /= max(len(names), 1) ** 0.5  # 화음은 음 수만큼 조금 줄인다
                n = min(len(y), len(track) - i0)
                track[i0:i0 + n] += y[:n]
            at += dur
        if ch != "noise" and inst.get("lowpass"):
            track = filters.lowpass(track, sr, float(inst["lowpass"]))
        tracks.append(float(inst["volume"]) * track)
    total = max(len(t) for t in tracks)
    return sum(np.pad(t, (0, total - len(t))) for t in tracks)
