"""갈래별 음정 곡선 비교: out/*.npz -> out/compare_NN.png (20초 단위) + 기준 대비 일치율

  python compare.py [기준 tag]   # 기준을 주면 각 갈래가 그 기준과 반음 절반(50 cent) 안에서 맞는 비율을 낸다
"""
import glob
import os
import sys

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np

PAGE_S = 20
NAMES = ["C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"]


def midi(f0):
    with np.errstate(divide="ignore"):
        return np.where(f0 > 0, 69 + 12 * np.log2(f0 / 440.0), np.nan)


def load_one(tag):
    d = np.load(f"out/{tag}.npz")
    return np.arange(len(d["f0"])) * float(d["hop_s"]) + float(d["offset_s"]), midi(d["f0"])


def load():
    tags = [os.path.basename(p)[:-4] for p in sorted(glob.glob("out/*.npz"))]
    return {t: load_one(t) for t in tags if not t.startswith("bench_")}


def agreement(runs, ref):
    tr, mr = runs[ref]
    for tag, (t, m) in runs.items():
        if tag == ref:
            continue
        mi = np.interp(tr, t, np.nan_to_num(m, nan=-1e3))
        mi[mi < 0] = np.nan
        both = ~np.isnan(mr) & ~np.isnan(mi)
        hit = both & (np.abs(mr - mi) < 0.5)
        print(f"{tag:32s} 기준 유성 프레임 중 일치 {hit.sum() / max((~np.isnan(mr)).sum(), 1):6.1%}  "
              f"| 기준이 무성인데 유성 {np.mean(np.isnan(mr) & ~np.isnan(mi)):6.1%}")


def plot(runs):
    end = max(t[-1] for t, _ in runs.values())
    for page, s in enumerate(np.arange(0, end, PAGE_S)):
        fig, ax = plt.subplots(figsize=(16, 7))
        for tag, (t, m) in runs.items():
            sel = (t >= s) & (t < s + PAGE_S)
            ax.plot(t[sel], m[sel], lw=1.2, label=tag)
        ax.set_ylim(45, 84)  # A2~C6: 보컬 음역
        ax.set_yticks(range(45, 85))
        ax.set_yticklabels([f"{NAMES[n % 12]}{n // 12 - 1}" for n in range(45, 85)], fontsize=6)
        ax.grid(axis="y", lw=0.3)
        ax.set_xlim(s, s + PAGE_S)
        ax.set_xlabel("sec")
        ax.legend(loc="upper right", fontsize=8)
        fig.tight_layout()
        fig.savefig(f"out/compare_{page:02d}.png", dpi=90)
        plt.close(fig)


def main():
    runs = load()
    plot(runs)
    if len(sys.argv) > 1:
        agreement(runs, sys.argv[1])


if __name__ == "__main__":
    main()
