"""음이름 ↔ 주파수. 예: "C5", "F#4", "Bb3". A4 = 440Hz."""

import re

_NOTE_INDEX = {"C": 0, "D": 2, "E": 4, "F": 5, "G": 7, "A": 9, "B": 11}
_NOTE_RE = re.compile(r"^([A-Ga-g])([#b]?)(-?\d)$")


def note_to_midi(name: str) -> int:
    m = _NOTE_RE.match(name.strip())
    if not m:
        raise ValueError(f"음이름을 읽을 수 없어요: {name!r} (예: C5, F#4, Bb3)")
    letter, accidental, octave = m.groups()
    semitone = _NOTE_INDEX[letter.upper()] + {"#": 1, "b": -1, "": 0}[accidental]
    return 12 * (int(octave) + 1) + semitone


def midi_to_freq(midi: float) -> float:
    return 440.0 * 2.0 ** ((midi - 69) / 12.0)


def note_freq(name: str) -> float:
    return midi_to_freq(note_to_midi(name))


def semitones(ratio_semis: float) -> float:
    """반음 수 → 주파수 배율."""
    return 2.0 ** (ratio_semis / 12.0)
