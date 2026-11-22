"""자동 검사 (명세 14-7). 하나라도 실패하면 build 도 실패한다.

  python tools/soundgen/check.py        # res/raw 의 모든 소리 검사 + docs/SOUND_LIST.md · docs/sound_preview.html 갱신

검사 항목
  형식    OGG Vorbis · 44.1kHz · 효과음/징글/울음 = 모노, BGM = 스테레오 · BGM 이 아니면 파일 100KB 이하
  길이    catalog.py 에 적힌 범위 (명세 14-1~14-5)
  크기    최고점 -3dBFS 이하 · 효과음/징글/울음: 평균 크기가 목표(TARGET_LOUDNESS_DB + 레시피 level_db) ±3dB 안
          BGM: 통합 크기 -16 LUFS ±1 (명세 14-1)
  귀 보호 6kHz 위 에너지 비율: 5% 넘으면 경고, 15% 넘으면 실패 (날카로운 소리 막기)
  페이드  (BGM 제외) 처음·끝 0.5ms 가 거의 무음 (틱 소리 방지) · DC 오프셋 없음
  루프    (BGM) 끝 → 처음 이음새의 샘플 변화(1·2차 차분)가 이음새 앞뒤 50ms 안에서 가장 큰 변화의 1.5배를 넘지 않는다
          → 이음새가 곡 안의 다른 지점과 똑같이 매끄럽다(튀는 소리 없음). 페이드는 넣지 않는다.
  목록    명세 목록(catalog.py)에 있는데 파일이 없거나, 목록에 없는 .ogg 가 res/raw 에 있으면 실패
"""

import sys
from dataclasses import dataclass, field
from pathlib import Path

import numpy as np
import soundfile as sf

sys.path.insert(0, str(Path(__file__).resolve().parent))

import catalog  # noqa: E402
import oggio  # noqa: E402
from render import REPO  # noqa: E402
from synth import SR  # noqa: E402
from synth.master import BGM_TARGET_LUFS, TARGET_LOUDNESS_DB, active_loudness_db, lufs, peak_db  # noqa: E402

RAW_DIR = REPO / "app" / "src" / "main" / "res" / "raw"
PEAK_LIMIT_DB = -3.0
LOUDNESS_TOLERANCE_DB = 3.0
HF_WARN, HF_FAIL = 0.05, 0.15
EDGE_MS = 0.5
EDGE_MAX = 0.12
DC_MAX = 0.01
LUFS_TOLERANCE = 1.0
SEAM_WINDOW_S = 0.05
SEAM_MAX_RATIO = 1.5


@dataclass
class Result:
    key: str
    entry: catalog.Entry
    exists: bool = False
    duration: float = 0.0
    kbytes: float = 0.0
    peak_db: float = -120.0
    loudness_db: float = -120.0
    hf_ratio: float = 0.0
    lufs: float | None = None  # BGM 만
    kbps: float | None = None  # BGM 만
    seam_ratio: float | None = None  # BGM 만 (1 이하면 이음새가 곡 안 다른 곳보다 매끄럽다)
    errors: list[str] = field(default_factory=list)
    warnings: list[str] = field(default_factory=list)

    @property
    def status(self) -> str:
        if not self.exists and self.entry.planned:
            return "다음 단계"
        if self.errors:
            return "실패"
        return "경고" if self.warnings else "통과"


def high_freq_ratio(y: np.ndarray, sr: int, above: float = 6000.0) -> float:
    spec = np.abs(np.fft.rfft(y)) ** 2
    freqs = np.fft.rfftfreq(len(y), 1 / sr)
    total = spec.sum()
    return float(spec[freqs > above].sum() / total) if total > 0 else 0.0


def seam_ratio(y: np.ndarray, sr: int, window_s: float = SEAM_WINDOW_S) -> float:
    """루프 이음새(파일 끝 → 처음)의 샘플 변화 ÷ 이음새 앞뒤 window 안의 가장 큰 변화. 1차·2차 차분 중 큰 쪽.

    파일을 반복 재생하면 끝 샘플 다음에 첫 샘플이 온다. 그 사이 값이나 기울기가 갑자기 바뀌면 '틱' 이 들린다.
    곡 안의 다른 지점보다 크게 바뀌지 않으면(비율 ≤ 1.5) 이음새가 들리지 않는다고 본다.
    """
    y = y if y.ndim == 2 else y[:, None]
    w = min(int(sr * window_s), len(y) // 2)
    joined = np.concatenate([y[-w:], y[:w]], axis=0)  # 이음새 = w 번째 샘플 앞
    worst = 0.0
    for order in (1, 2):
        d = np.abs(np.diff(joined, n=order, axis=0)).max(axis=1)
        at_seam = list(range(w - order, w))  # 이음새를 걸친 차분
        others = np.delete(d, at_seam)
        worst = max(worst, float(d[at_seam].max() / max(others.max(), 1e-9)))
    return worst


def check_file(entry: catalog.Entry, path: Path, level_db: float = 0.0) -> Result:
    r = Result(entry.key, entry)
    if not path.exists():
        if not entry.planned:
            r.errors.append("파일이 없어요")
        return r
    r.exists = True
    r.kbytes = path.stat().st_size / 1024
    info = sf.info(str(path))
    if info.format != "OGG" or info.subtype != "VORBIS":
        r.errors.append(f"형식이 OGG Vorbis 가 아니에요 ({info.format}/{info.subtype})")
    if info.samplerate != SR:
        r.errors.append(f"샘플레이트가 {SR} 이 아니에요 ({info.samplerate})")
    want_ch = 2 if entry.stereo else 1
    if info.channels != want_ch:
        r.errors.append(f"채널이 {want_ch}개가 아니에요 ({info.channels})")
    if entry.kind != catalog.KIND_BGM and path.stat().st_size > catalog.SFX_MAX_BYTES:
        r.errors.append(f"파일이 100KB 를 넘어요 ({r.kbytes:.0f}KB)")

    y, sr = oggio.read(path)
    mono = y.mean(axis=1) if y.ndim == 2 else y
    r.duration = len(mono) / sr
    if not entry.min_s <= r.duration <= entry.max_s:
        r.errors.append(f"길이 {r.duration:.2f}초가 범위({entry.min_s}~{entry.max_s}초) 밖이에요")

    r.peak_db = peak_db(y)
    if r.peak_db > PEAK_LIMIT_DB:
        r.errors.append(f"최고점 {r.peak_db:.1f}dBFS 가 {PEAK_LIMIT_DB}dBFS 를 넘어요")
    r.loudness_db = active_loudness_db(mono, sr)
    if entry.kind == catalog.KIND_BGM:
        r.lufs = lufs(y, sr)
        r.kbps = path.stat().st_size * 8 / r.duration / 1000
        if abs(r.lufs - BGM_TARGET_LUFS) > LUFS_TOLERANCE:
            r.errors.append(f"크기 {r.lufs:.1f} LUFS 가 {BGM_TARGET_LUFS:g} ±{LUFS_TOLERANCE:g} 밖이에요")
        r.seam_ratio = seam_ratio(y, sr)
        if r.seam_ratio > SEAM_MAX_RATIO:
            r.errors.append(f"루프 이음새가 튀어요 (곡 안 다른 곳보다 {r.seam_ratio:.1f}배 크게 바뀜)")
    else:
        want = TARGET_LOUDNESS_DB + level_db
        if abs(r.loudness_db - want) > LOUDNESS_TOLERANCE_DB:
            r.errors.append(f"평균 크기 {r.loudness_db:.1f}dB 가 목표 {want:.1f}dB ±{LOUDNESS_TOLERANCE_DB:g} 밖이에요")

    r.hf_ratio = high_freq_ratio(mono, sr)
    if r.hf_ratio > HF_FAIL:
        r.errors.append(f"6kHz 위 소리가 너무 많아요 ({r.hf_ratio:.0%}) → 날카로워요")
    elif r.hf_ratio > HF_WARN:
        r.warnings.append(f"6kHz 위 소리가 조금 많아요 ({r.hf_ratio:.0%})")

    edge = max(int(sr * EDGE_MS / 1000), 1)
    clicky_edges = np.max(np.abs(mono[:edge])) > EDGE_MAX or np.max(np.abs(mono[-edge:])) > EDGE_MAX
    if entry.kind != catalog.KIND_BGM and clicky_edges:
        r.errors.append("시작이나 끝이 페이드 없이 갑자기 시작·끝나요 (틱 소리)")
    if abs(float(np.mean(mono))) > DC_MAX:
        r.errors.append(f"DC 오프셋이 있어요 ({np.mean(mono):.3f})")
    return r


def run(raw_dir: Path = RAW_DIR, level_db: dict[str, float] | None = None) -> tuple[list[Result], list[str]]:
    """모든 목록 키를 검사한다. 돌려주는 값: (키별 결과, 목록에 없는 파일 같은 전체 오류)."""
    level_db = level_db or {}
    results = [check_file(e, raw_dir / f"{e.key}.ogg", level_db.get(e.key, 0.0)) for e in catalog.entries()]
    known = set(catalog.by_key())
    stray = sorted(p.stem for p in raw_dir.glob("*.ogg") if p.stem not in known)
    problems = [f"명세 목록에 없는 소리 파일이 있어요: {s}.ogg" for s in stray]
    return results, problems


def print_report(results: list[Result], problems: list[str]) -> bool:
    ok = not problems and all(not r.errors for r in results)
    for r in results:
        for msg in r.errors:
            print(f"  ✗ {r.key}: {msg}")
        for msg in r.warnings:
            print(f"  ! {r.key}: {msg}")
    for p in problems:
        print(f"  ✗ {p}")
    counts = {s: sum(1 for r in results if r.status == s) for s in ("통과", "경고", "실패", "다음 단계")}
    print(f"검사: 통과 {counts['통과']} · 경고 {counts['경고']} · 실패 {counts['실패'] + len(problems)}" + (f" · 다음 단계 {counts['다음 단계']}" if counts['다음 단계'] else ""))
    return ok


def main() -> int:
    import build  # 문서 갱신은 build 와 같은 코드를 쓴다

    return build.main(["--check"])


if __name__ == "__main__":
    sys.exit(main())
