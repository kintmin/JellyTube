"""음정 모델 후보 비교: 시간·최대 메모리(프로세스 peak working set)·참고 갈래 대비 일치율

  python bench.py               # 후보 전부를 각각 새 프로세스로 돌린다(메모리가 섞이지 않게)
  python bench.py one <model> <src> <threshold|-> <chunk_s>
"""
import os
import subprocess
import sys
import time

import numpy as np

CANDIDATES = [
    # (model, src, threshold, chunk_s)
    ("rmvpe", "audio/song.wav", "0.25", 30),
    ("rmvpe", "audio/song.wav", "0.25", 10),
    ("rmvpe-int8", "audio/song.wav", "0.25", 30),
    ("rmvpe-int8", "audio/song.wav", "0.25", 10),
    ("pesto", "audio/song.wav", "-", 30),
    ("crepe-tiny", "audio/song.wav", "-", 30),
    ("fcpe", "out/vocals_scnet2.wav", "-", 30),
    ("pesto", "out/vocals_scnet2.wav", "-", 30),
    ("crepe-tiny", "out/vocals_scnet2.wav", "-", 30),
]


def one(model, src, th, chunk_s):
    import librosa
    import psutil
    import pitch as P

    P.CHUNK = int(chunk_s) * P.SR
    audio, _ = librosa.load(src, sr=P.SR, mono=True)
    base = psutil.Process().memory_info().rss
    t0 = time.time()
    m = P.pitch_onnx.PitchModel(f"models/{model}.onnx", threshold=None if th == "-" else float(th),
                                threads=os.cpu_count())
    f0, conf = P.estimate(m, audio)
    dt = time.time() - t0
    peak = psutil.Process().memory_info().peak_wset
    tag = f"bench_{os.path.basename(src)[:-4]}_{model}_{chunk_s}"
    np.savez(f"out/{tag}.npz", f0=f0, conf=conf, hop_s=0.01, offset_s=0.005 if model == "fcpe" else 0.0)
    print(f"{tag}|{dt:.1f}|{(peak - base) / 1e6:.0f}")


def score(tag):
    import compare as C
    import notes as N
    import octave_fix as O

    d = dict(np.load(f"out/{tag}.npz"))
    with np.errstate(divide="ignore"):
        m = np.where(d["f0"] > 0, 69 + 12 * np.log2(d["f0"] / 440.0), np.nan)
    d["f0"] = np.where(np.isnan(mm := O.fix(m, 0.01)), 0, 440 * 2 ** ((mm - 69) / 12))
    np.savez(f"out/{tag}_oct.npz", **d)

    tr, mr = C.load_one("vocals_melroformer_rmvpe")
    t, mi = C.load_one(f"{tag}_oct")
    mi = np.interp(tr, t, np.nan_to_num(mi, nan=-1e3))
    mi[mi < 0] = np.nan
    rv = ~np.isnan(mr)
    frame = np.sum(rv & (np.abs(mi - mr) < 0.5)) / rv.sum()
    false_v = np.mean(~rv & ~np.isnan(mi))

    def grid(tg):
        mm, hop, off = N.load(tg)
        g = np.full(30000, -1)
        for s, e, n in N.segment(mm, hop):
            g[int((s + off) / 0.01):int((e + off) / 0.01)] = n
        return g

    ref, g = grid("vocals_melroformer_rmvpe"), grid(f"{tag}_oct")
    note = np.sum((ref >= 0) & (g == ref)) / np.sum(ref >= 0)
    extra = np.sum((g >= 0) & (ref < 0)) / max(np.sum(g >= 0), 1)
    return frame, false_v, note, extra


def main():
    if len(sys.argv) > 1 and sys.argv[1] == "one":
        one(*sys.argv[2:])
        return
    print(f"{'후보':40s} {'시간':>6s} {'메모리':>7s} | {'프레임일치':>6s} {'잘못유성':>6s} | {'음표일치':>6s} {'없는음표':>6s}")
    for model, src, th, ch in CANDIDATES:
        out = subprocess.run([sys.executable, "bench.py", "one", model, src, th, str(ch)],
                             capture_output=True, text=True, encoding="utf-8")
        line = [l for l in out.stdout.splitlines() if l.startswith("bench_")]
        if not line:
            print(model, src, "실패", out.stderr[-500:])
            continue
        tag, dt, mem = line[0].split("|")
        f, fv, n, ex = score(tag)
        print(f"{tag:40s} {dt:>5s}s {mem:>5s}MB | {f:6.1%} {fv:6.1%} | {n:6.1%} {ex:6.1%}")


if __name__ == "__main__":
    main()
