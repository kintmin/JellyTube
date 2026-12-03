#!/usr/bin/env python3
"""
IPADIC 원본을 받아 앱이 읽는 형태소 사전(`ipadic.bin.gzip`)을 만든다.

    python3 scripts/build-ipadic-dictionary.py

IPADIC 은 2007년 이후 바뀌지 않아 결과는 늘 같다. 다시 돌릴 일은 포맷을 바꿀 때뿐이다.
포맷을 바꾸면 이를 읽는 `JapaneseMorphemeAnalyzer` 도 같이 바꾼다 — 그쪽 테스트가 이 파일을 읽는다.
"""

import csv
import gzip
import io
import struct
import sys
import urllib.request
from pathlib import Path

# taku910/mecab 의 mecab-ipadic. 배포물에 고지가 붙어야 해서 그 COPYING 을 사전 옆에 같이 싣는다(ipadic-COPYING.txt).
IPADIC_COMMIT = "61b90ba6e669dc2d7d533d4a80d206f3b31d52b1"
IPADIC_BASE = f"https://raw.githubusercontent.com/taku910/mecab/{IPADIC_COMMIT}/mecab-ipadic"
LEXICON_FILES = [
    "Adj", "Adnominal", "Adverb", "Auxil", "Conjunction", "Filler", "Interjection",
    "Noun", "Noun.adjv", "Noun.adverbal", "Noun.demonst", "Noun.nai", "Noun.name",
    "Noun.number", "Noun.org", "Noun.others", "Noun.place", "Noun.proper", "Noun.verbal",
    "Others", "Postp-col", "Postp", "Prefix", "Suffix", "Symbol", "Verb",
]
OUTPUT = Path(__file__).resolve().parent.parent / "shared/data/src/commonMain/composeResources/files/ipadic.bin.gzip"
MAGIC = b"JTIPADIC"
VERSION = 1
FLAG_ATTACH = 1


def fetch(name):
    with urllib.request.urlopen(f"{IPADIC_BASE}/{name}", timeout=120) as response:
        return response.read().decode("euc_jp")


def attaches_to_previous(pos1, pos2):
    """읽는 법을 띄어 쓸 때 앞 단어에 붙여 쓰는 품사."""
    return (
        pos1 == "助動詞"
        or (pos1 == "助詞" and pos2 in ("接続助詞", "終助詞"))
        or (pos1 in ("動詞", "形容詞") and pos2 in ("非自立", "接尾"))
        or (pos1 == "名詞" and pos2 == "接尾")
    )


def utf16_key(text):
    # 앱은 UTF-16 코드 단위로 비교한다.
    return text.encode("utf-16-be")


def u16_chars(text):
    return text.encode("utf-16-le")


def build():
    out = io.BytesIO()
    w = out.write
    w(MAGIC)
    w(struct.pack("<I", VERSION))

    # 문자 범주(char.def)와 미등록어(unk.def)
    categories = []  # (name, invoke, group, length)
    ranges = []  # (start, end, name)
    for raw in fetch("char.def").splitlines():
        line = raw.split("#", 1)[0].strip()
        if not line:
            continue
        parts = line.split()
        if parts[0].startswith("0x"):
            start, _, end = parts[0].partition("..")
            ranges.append((int(start, 16), int(end or start, 16), parts[1]))
        else:
            categories.append((parts[0], int(parts[1]), int(parts[2]), int(parts[3])))
    assert categories[0][0] == "DEFAULT", "앱은 0번 범주를 DEFAULT 로 읽는다"
    index_of = {name: i for i, (name, *_) in enumerate(categories)}

    unknown = {name: [] for name, *_ in categories}
    for row in csv.reader(io.StringIO(fetch("unk.def"))):
        unknown[row[0]].append((int(row[1]), int(row[3])))

    w(struct.pack("<H", len(categories)))
    for name, invoke, group, length in categories:
        w(struct.pack("<BBBH", invoke, group, length, len(unknown[name])))
        for word_id, cost in unknown[name]:
            w(struct.pack("<Hh", word_id, cost))
    # 뒤에 온 줄이 앞의 범위를 덮는다. 앱은 뒤에서부터 찾는다.
    w(struct.pack("<I", len(ranges)))
    for start, end, name in ranges:
        w(struct.pack("<IIB", start, end, index_of[name]))

    # 연결 비용(matrix.def): [앞 단어의 right id][뒤 단어의 left id]
    matrix_lines = fetch("matrix.def").splitlines()
    rows, cols = map(int, matrix_lines[0].split())
    matrix = [0] * (rows * cols)
    for line in matrix_lines[1:]:
        if line:
            right, left, cost = map(int, line.split())
            matrix[right * cols + left] = cost
    w(struct.pack("<HH", rows, cols))
    w(struct.pack(f"<{rows * cols}h", *matrix))

    # 어휘. IPADIC 은 left id 와 right id 가 늘 같아 하나만 싣는다.
    entries = {}
    for name in LEXICON_FILES:
        for row in csv.reader(io.StringIO(fetch(f"{name}.csv"))):
            surface, left_id, right_id, cost = row[0], int(row[1]), int(row[2]), int(row[3])
            assert left_id == right_id
            reading = row[11] if len(row) > 11 and row[11] != "*" else surface
            flags = FLAG_ATTACH if attaches_to_previous(row[4], row[5]) else 0
            entries.setdefault(surface, []).append((left_id, cost, flags, reading))

    surfaces = sorted(entries, key=utf16_key)
    surface_chars = bytearray()
    surface_offsets = [0]
    entry_starts = [0]
    ids, costs, flags, reading_offsets, reading_chars = [], [], [], [0], bytearray()
    for surface in surfaces:
        surface_chars += u16_chars(surface)
        surface_offsets.append(len(surface_chars) // 2)
        for word_id, cost, flag, reading in sorted(entries[surface]):
            ids.append(word_id)
            costs.append(cost)
            flags.append(flag)
            reading_chars += u16_chars(reading)
            reading_offsets.append(len(reading_chars) // 2)
        entry_starts.append(len(ids))

    w(struct.pack("<IB", len(surfaces), max(map(len, surfaces))))
    w(struct.pack("<I", len(surface_chars) // 2))
    w(surface_chars)
    w(struct.pack(f"<{len(surface_offsets)}I", *surface_offsets))
    w(struct.pack(f"<{len(entry_starts)}I", *entry_starts))
    w(struct.pack("<I", len(ids)))
    w(struct.pack(f"<{len(ids)}H", *ids))
    w(struct.pack(f"<{len(costs)}h", *costs))
    w(bytes(flags))
    w(struct.pack(f"<{len(reading_offsets)}I", *reading_offsets))
    w(struct.pack("<I", len(reading_chars) // 2))
    w(reading_chars)
    return out.getvalue()


def main():
    data = build()
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    # mtime 을 0 으로 두어 다시 만들어도 같은 바이트가 나오게 한다.
    with open(OUTPUT, "wb") as f, gzip.GzipFile(fileobj=f, mode="wb", compresslevel=9, mtime=0, filename="") as gz:
        gz.write(data)
    print(f"{OUTPUT}: {len(data)} bytes -> {OUTPUT.stat().st_size} bytes", file=sys.stderr)


if __name__ == "__main__":
    main()
