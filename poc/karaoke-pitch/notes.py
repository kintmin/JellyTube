"""음정 곡선 -> 음표: out/<tag>.npz -> out/<tag>.mid, out/<tag>.notes.wav, out/notes_NN.png(갈래를 위아래로)

  python notes.py vocals_melroformer_rmvpe vocals_scnet2_fcpe_oct song_rmvpe25_oct

비브라토가 반음 경계에 걸려도 쪼개지지 않게, 지금 음에서 HYST 반음 넘게 MIN_CHANGE_S 동안 벗어나야
다음 음으로 넘어간다.
"""
import sys

import librosa
import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
import mido
import numpy as np
import soundfile as sf

HYST = 0.7
MIN_CHANGE_S = 0.08
MIN_NOTE_S = 0.12
GAP_FILL_S = 0.05  # 이보다 짧은 무성 틈은 같은 음이면 잇는다
PAGE_S = 20
NAMES = ["C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"]


def load(tag):
    d = np.load(f"out/{tag}.npz")
    f0, hop = d["f0"], float(d["hop_s"])
    with np.errstate(divide="ignore"):
        m = np.where(f0 > 0, 69 + 12 * np.log2(f0 / 440.0), np.nan)
    m[(m < 33) | (m > 86)] = np.nan  # A1~D6 밖은 목소리가 아니다
    return m, hop, float(d["offset_s"])


def segment(m, hop):
    """[(start_s, end_s, midi)]"""
    change = max(1, int(MIN_CHANGE_S / hop))
    notes, cur, start, away = [], None, 0, 0
    for i, v in enumerate(np.r_[m, np.nan]):
        if np.isnan(v):
            if cur is not None:
                notes.append([start, i, cur])
            cur, away = None, 0
            continue
        if cur is None:
            cur, start, away = int(round(v)), i, 0
        elif abs(v - cur) > HYST:
            away += 1
            if away >= change:
                cut = i - away + 1
                notes.append([start, cut, cur])
                seg = m[cut:i + 1]
                cur, start, away = int(round(np.nanmedian(seg))), cut, 0
        else:
            away = 0
    merged = []
    for s, e, n in notes:
        if merged and merged[-1][2] == n and (s - merged[-1][1]) * hop <= GAP_FILL_S:
            merged[-1][1] = e
        else:
            merged.append([s, e, n])
    return [(s * hop, e * hop, n) for s, e, n in merged if (e - s) * hop >= MIN_NOTE_S]


def write_midi(notes, path):
    mid = mido.MidiFile(ticks_per_beat=480)  # 120bpm: 1초 = 960 tick
    tr = mido.MidiTrack()
    mid.tracks.append(tr)
    ev = sorted([(s, "note_on", n) for s, e, n in notes] + [(e, "note_off", n) for s, e, n in notes],
                key=lambda x: (x[0], x[1] == "note_on"))
    last = 0
    for t, kind, n in ev:
        tick = int(round(t * 960))
        tr.append(mido.Message(kind, note=n, velocity=90 if kind == "note_on" else 0, time=tick - last))
        last = tick
    mid.save(path)


def render(notes, song, sr):
    out = np.zeros(len(song))
    for s, e, n in notes:
        a, b = int(s * sr), min(int(e * sr), len(out))
        if b <= a:
            continue
        t = np.arange(b - a) / sr
        f = 440 * 2 ** ((n - 69) / 12)
        tone = sum(np.sin(2 * np.pi * f * k * t) / k for k in (1, 2, 3))  # 사인보다 듣기 쉬운 배음
        env = np.minimum(1, np.minimum(t / 0.01, (t[::-1] + 1 / sr) / 0.02))
        out[a:b] += 0.18 * tone * env
    return np.stack([song * 0.6 + out * 0.4, song * 0.3 + out], 1)  # 오른쪽에 음표를 크게


def plot(all_notes, curves, end):
    for page, s in enumerate(np.arange(0, end, PAGE_S)):
        fig, axes = plt.subplots(len(all_notes), 1, figsize=(16, 3.2 * len(all_notes)), sharex=True)
        for ax, (tag, notes) in zip(np.atleast_1d(axes), all_notes.items()):
            t, m = curves[tag]
            sel = (t >= s) & (t < s + PAGE_S)
            ax.plot(t[sel], m[sel], color="0.75", lw=0.8)
            shown = [x for x in notes if x[1] > s and x[0] < s + PAGE_S]
            for a, b, n in shown:
                ax.add_patch(plt.Rectangle((a, n - 0.4), b - a, 0.8, color="tab:blue", alpha=0.8))
                ax.text(a, n + 0.5, f"{NAMES[n % 12]}{n // 12 - 1}", fontsize=6)
            lo = min([n for _, _, n in shown], default=60) - 3
            hi = max([n for _, _, n in shown], default=72) + 3
            ax.set_ylim(lo, hi)
            ax.set_yticks(range(lo, hi + 1))
            ax.set_yticklabels([f"{NAMES[n % 12]}{n // 12 - 1}" for n in range(lo, hi + 1)], fontsize=6)
            ax.grid(axis="y", lw=0.3)
            ax.set_title(f"{tag}  ({len(shown)} notes)", fontsize=9, loc="left")
        ax.set_xlim(s, s + PAGE_S)
        ax.set_xlabel("sec")
        fig.tight_layout()
        fig.savefig(f"out/notes_{page:02d}.png", dpi=90)
        plt.close(fig)


def main():
    song, sr = librosa.load("audio/song.wav", sr=22050, mono=True)
    all_notes, curves = {}, {}
    for tag in sys.argv[1:]:
        m, hop, off = load(tag)
        notes = [(s + off, e + off, n) for s, e, n in segment(m, hop)]
        all_notes[tag], curves[tag] = notes, (np.arange(len(m)) * hop + off, m)
        write_midi(notes, f"out/{tag}.mid")
        sf.write(f"out/{tag}.notes.wav", render(notes, song, sr).astype(np.float32), sr)
        print(f"{tag}: {len(notes)} notes, 평균 길이 {np.mean([e - s for s, e, _ in notes]):.2f}s")
    plot(all_notes, curves, len(song) / sr)


if __name__ == "__main__":
    main()
