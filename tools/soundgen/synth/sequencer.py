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


def _text(v) -> str:
    """악보 값: 문자열 또는 문자열 목록(한 마디씩 나눠 쓴 것)."""
    return ", ".join(v) if isinstance(v, list) else (v or "")


def _channel_notes(song: dict, ch: str) -> str:
    """채널 악보 한 줄. order 가 있으면 패턴을 순서대로 이어 붙이고, 패턴에 없는 채널은 그 길이만큼 쉰다."""
    if "order" in song:
        parts = []
        for name in song["order"]:
            pattern = song["patterns"][name]
            length = max(total_beats(_text(v)) for v in pattern.values())
            text = _text(pattern.get(ch))
            if text:
                parts.append(text)
                rest = length - total_beats(text)
            else:
                rest = length
            if rest > 1e-9:
                parts.append(_rests(rest))
        return ", ".join(parts)
    return _text(song.get("channels", {}).get(ch, {}).get("notes", ""))


def _rests(beats: float) -> str:
    out = []
    for value, b in ((1, 4.0), (2, 2.0), (4, 1.0), (8, 0.5), (16, 0.25), (32, 0.125)):
        while beats >= b - 1e-9:
            out.append(f"R {value}")
            beats -= b
    return ", ".join(out)


def _instrument(song: dict, ch: str) -> dict:
    inst = {**INSTRUMENT_DEFAULTS[ch], **song.get("channels", {}).get(ch, {})}
    inst.pop("notes", None)
    return inst


def _note(ch: str, inst: dict, name: str, chord_size: int, dur: float, sr: int, rng: np.random.Generator) -> np.ndarray:
    """음표(또는 드럼) 하나. dur = 악보상의 길이(초). 음은 gate 만큼 누르고 릴리즈 꼬리가 붙는다."""
    if ch == "noise":
        return _drum(name, int(min(dur, 0.25) * sr), sr, rng)
    e = {**INSTRUMENT_DEFAULTS[ch]["env"], **inst.get("env", {})}
    n = int((dur * float(inst["gate"]) + e["r"]) * sr)
    f = np.full(n, note_freq(name))
    vib = inst.get("vibrato")
    if vib:
        tt = np.arange(n) / sr
        onset = np.clip((tt - float(vib.get("delay", 0.15))) / 0.1, 0, 1)
        f = f * 2.0 ** (float(vib["depth"]) * onset * np.sin(2 * np.pi * float(vib["rate"]) * tt) / 12.0)
    y = osc.oscillator(inst["wave"], f, sr, rng) * env.adsr(n, sr, e["a"], e["d"], e["s"], e["r"])
    return y / max(chord_size, 1) ** 0.5  # 화음은 음 수만큼 조금 줄인다


def render_song(song: dict, seed: int, sr: int, tail: float = 0.35) -> np.ndarray:
    """징글처럼 한 번 연주하고 끝나는 곡 (모노)."""
    rng = np.random.default_rng(seed)
    spb = 60.0 / float(song["bpm"])
    tracks = []
    for ch in CHANNELS:
        text = _channel_notes(song, ch)
        if not text.strip():
            continue
        inst = _instrument(song, ch)
        events = parse_notes(text)
        length = sum(b for _, b in events) * spb + tail
        track = np.zeros(int(length * sr) + 1)
        at = 0.0
        for names, beats in events:
            dur = beats * spb
            i0 = int(at * sr)
            for name in names:
                y = _note(ch, inst, name, len(names), dur, sr, rng)
                n = min(len(y), len(track) - i0)
                track[i0:i0 + n] += y[:n]
            at += dur
        if ch != "noise" and inst.get("lowpass"):
            track = filters.lowpass(track, sr, float(inst["lowpass"]))
        tracks.append(float(inst["volume"]) * track)
    total = max(len(t) for t in tracks)
    return sum(np.pad(t, (0, total - len(t))) for t in tracks)


def pan_gains(pan: float) -> tuple[float, float]:
    """-1(왼쪽) ~ 0(가운데) ~ 1(오른쪽). 같은 힘 법칙, 가운데면 양쪽 1.0."""
    angle = (float(pan) + 1.0) * np.pi / 4.0
    return float(np.sqrt(2) * np.cos(angle)), float(np.sqrt(2) * np.sin(angle))


def loop_beats(song: dict) -> float:
    return max(total_beats(_channel_notes(song, ch)) for ch in CHANNELS)


def render_loop(song: dict, seed: int, sr: int, passes: int = 2, tail: float = 2.0) -> tuple[np.ndarray, int]:
    """반복 곡(BGM)을 passes 바퀴 이어서 연주한 스테레오 배열과 한 바퀴 샘플 수.

    결정(D-251): 끊김 없는 루프 = 두 바퀴를 이어 연주하고 두 번째 바퀴만 잘라 쓴다(명세 14-7) → 첫 바퀴 끝 음의 꼬리가
    두 번째 바퀴 처음에 그대로 겹쳐 있어, 파일 끝 → 처음으로 넘어가는 곳이 실제 연주의 이음새와 똑같다.
    - 한 박 = 정수 샘플(템포를 아주 조금 반올림)이라 바퀴마다 음 시작 위치가 샘플 단위로 똑같다.
    - 노이즈·드럼은 음표마다 (시드, 채널, 음표 번호) 로 난수를 새로 만들어 바퀴마다 같은 소리가 난다.
    - 채널마다 pan 으로 좌우를 살짝 벌린다(멜로디 왼쪽, 화음 오른쪽, 베이스·드럼 가운데).
    """
    spbs = int(round(sr * 60.0 / float(song["bpm"])))  # 한 박 샘플 수
    beats = loop_beats(song)
    if abs(beats - round(beats)) > 1e-9:
        raise ValueError(f"한 바퀴가 박 단위로 떨어지지 않아요 ({beats}박)")
    loop_n = int(round(beats)) * spbs
    total_n = loop_n * passes + int(tail * sr)
    out = np.zeros((total_n, 2))
    for ci, ch in enumerate(CHANNELS):
        text = _channel_notes(song, ch)
        if not text.strip():
            continue
        inst = _instrument(song, ch)
        events = parse_notes(text)
        track = np.zeros(total_n)
        for p in range(passes):
            beat = 0.0
            for ei, (names, b) in enumerate(events):
                i0 = p * loop_n + int(round(beat * spbs))
                rng = np.random.default_rng([seed, ci, ei])
                for name in names:
                    y = _note(ch, inst, name, len(names), b * spbs / sr, sr, rng)
                    n = min(len(y), total_n - i0)
                    track[i0:i0 + n] += y[:n]
                beat += b
        if ch != "noise" and inst.get("lowpass"):
            track = filters.lowpass(track, sr, float(inst["lowpass"]))
        gl, gr = pan_gains(inst.get("pan", 0.0))
        vol = float(inst["volume"])
        out[:, 0] += vol * gl * track
        out[:, 1] += vol * gr * track
    return out, loop_n
