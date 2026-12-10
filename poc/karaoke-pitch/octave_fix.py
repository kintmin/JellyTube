"""옥타브 튐 보정: out/<tag>.npz -> out/<tag>_oct.npz

  python octave_fix.py song_rmvpe vocals_scnet_fcpe

1) 이어진 유성 구간 안에서 한 프레임 사이에 ±12반음 가까이 뛰면 그 뒤를 되돌아올 때까지 접는다.
2) 구간 전체가 앞뒤 문맥(±3초)보다 한 옥타브 가까이 높거나 낮으면 구간째 접는다.
"""
import sys

import numpy as np

JUMP_TOL = 2.5  # 반음: 12±2.5 를 옥타브 튐으로 본다
CTX_S = 3.0


def runs(voiced):
    edges = np.flatnonzero(np.diff(np.r_[0, voiced.astype(int), 0]))
    return list(zip(edges[::2], edges[1::2]))


def fix(m, hop_s):
    m = m.copy()
    v = ~np.isnan(m)
    # 1) 구간 안의 급격한 옥타브 점프
    for a, b in runs(v):
        off = 0.0
        for i in range(a + 1, b):
            d = m[i] + off - (m[i - 1])
            if abs(abs(d) - 12) < JUMP_TOL:
                off -= 12 * np.sign(d)
            m[i] += off
    # 2) 문맥과 한 옥타브 어긋난 구간
    ctx = int(CTX_S / hop_s)
    rs = runs(v)
    for _ in range(2):
        for a, b in rs:
            around = np.r_[m[max(a - ctx, 0):a], m[b:b + ctx]]
            around = around[~np.isnan(around)]
            if len(around) < ctx // 4:
                continue
            d = np.median(m[a:b]) - np.median(around)
            if d > 12 - JUMP_TOL:
                m[a:b] -= 12
            elif d < -(12 - JUMP_TOL):
                m[a:b] += 12
    return m


def main():
    for tag in sys.argv[1:]:
        d = dict(np.load(f"out/{tag}.npz"))
        f0 = d["f0"]
        with np.errstate(divide="ignore"):
            m = np.where(f0 > 0, 69 + 12 * np.log2(f0 / 440.0), np.nan)
        m2 = fix(m, float(d["hop_s"]))
        d["f0"] = np.where(np.isnan(m2), 0.0, 440.0 * 2 ** ((m2 - 69) / 12))
        np.savez(f"out/{tag}_oct.npz", **d)
        print(f"{tag}: {np.mean(np.abs(np.nan_to_num(m2 - m)) > 6):.1%} 프레임을 옥타브 보정")


if __name__ == "__main__":
    main()
