"""OGG Vorbis 쓰기·읽기.

결정(D-245): libsndfile 은 OGG 스트림 일련번호를 실행할 때마다 무작위로 정한다 → 같은 소리도 파일 바이트가 달라져
git 에 매번 바뀐 것으로 보인다. 쓴 뒤 모든 페이지의 일련번호를 고정 값으로 바꾸고 CRC 를 다시 계산해서,
같은 레시피면 바이트까지 똑같은 파일이 나오게 한다.
"""

import io
import struct
from pathlib import Path

import numpy as np
import soundfile as sf

from synth import SR

FIXED_SERIAL = 0x44494E4F  # "DINO"
VORBIS_QUALITY = 0.45  # soundfile compression_level (0 = 가장 좋은 음질, 1 = 가장 작게)

_CRC_TABLE = []
for _i in range(256):
    _r = _i << 24
    for _ in range(8):
        _r = ((_r << 1) ^ 0x04C11DB7) if _r & 0x80000000 else (_r << 1)
    _CRC_TABLE.append(_r & 0xFFFFFFFF)


def _ogg_crc(data: bytes) -> int:
    crc = 0
    table = _CRC_TABLE
    for b in data:
        crc = ((crc << 8) & 0xFFFFFFFF) ^ table[((crc >> 24) & 0xFF) ^ b]
    return crc


def stabilize(data: bytes, serial: int = FIXED_SERIAL) -> bytes:
    out = bytearray()
    pos = 0
    while pos < len(data):
        if data[pos:pos + 4] != b"OggS":
            raise ValueError(f"OGG 페이지가 아니에요 (위치 {pos})")
        nseg = data[pos + 26]
        body = sum(data[pos + 27:pos + 27 + nseg])
        end = pos + 27 + nseg + body
        page = bytearray(data[pos:end])
        page[14:18] = struct.pack("<I", serial)
        page[22:26] = b"\0\0\0\0"
        page[22:26] = struct.pack("<I", _ogg_crc(bytes(page)))
        out += page
        pos = end
    return bytes(out)


def encode(pcm: np.ndarray, sr: int = SR) -> bytes:
    buf = io.BytesIO()
    sf.write(buf, np.asarray(pcm, dtype=np.float32), sr, format="OGG", subtype="VORBIS", compression_level=VORBIS_QUALITY)
    return stabilize(buf.getvalue())


def write(path: Path, pcm: np.ndarray, sr: int = SR) -> bool:
    """파일을 쓴다. 내용이 같으면 건드리지 않고 False."""
    data = encode(pcm, sr)
    if path.exists() and path.read_bytes() == data:
        return False
    path.write_bytes(data)
    return True


def read(path: Path) -> tuple[np.ndarray, int]:
    return sf.read(str(path), dtype="float64", always_2d=False)
