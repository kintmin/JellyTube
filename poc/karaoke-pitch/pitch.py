"""음정 추출: 음원 -> out/<tag>.npz (f0) + out/<tag>.check.wav (원곡에 사인파를 겹친 귀 검증용)

  python pitch.py fcpe  audio/song.wav          # B1: 분리 없이
  python pitch.py rmvpe audio/song.wav          # B2
  python pitch.py fcpe  out/vocals_scnet.wav    # A1
"""
import importlib.util
import os
import sys
import time

import librosa
import numpy as np
import soundfile as sf

SR = 16000
HOP = 160
CHUNK = 30 * SR  # 곡 전체를 한 번에 넣으면 RMVPE 메모리가 커진다
CTX = SR  # 조각 경계의 앞뒤 1초는 문맥으로만 쓰고 버린다

spec = importlib.util.spec_from_file_location("pitch_onnx", "models/pitch_onnx.py")
pitch_onnx = importlib.util.module_from_spec(spec)
spec.loader.exec_module(pitch_onnx)


def estimate(model, audio):
    n = len(audio) // HOP + 1
    f0, conf = np.zeros(n), np.zeros(n)
    for s in range(0, len(audio), CHUNK):
        a, b = max(s - CTX, 0), min(s + CHUNK + CTX, len(audio))
        f, _, c = model(audio[a:b])
        lo, hi = (s - a) // HOP, (s - a) // HOP + min(CHUNK, len(audio) - s) // HOP
        k = s // HOP
        m = min(hi - lo, n - k)
        f0[k:k + m], conf[k:k + m] = f[lo:lo + m], c[lo:lo + m]
    return f0, conf


def sine(f0, sr, hop_s):
    t = np.arange(int(len(f0) * hop_s * sr)) / sr
    f = np.interp(t, np.arange(len(f0)) * hop_s, f0)
    amp = np.interp(t, np.arange(len(f0)) * hop_s, (f0 > 0).astype(float))
    return 0.25 * amp * np.sin(2 * np.pi * np.cumsum(f) / sr)


def main():
    kind, src = sys.argv[1], sys.argv[2]
    threshold = float(sys.argv[3]) if len(sys.argv) > 3 else None  # 기본값은 말소리에 맞춘 값이다
    tag = f"{os.path.splitext(os.path.basename(src))[0]}_{kind}" + (f"{sys.argv[3][2:]}" if threshold else "")
    audio, _ = librosa.load(src, sr=SR, mono=True)
    t0 = time.time()
    model = pitch_onnx.PitchModel(f"models/{kind}.onnx", threshold=threshold, threads=os.cpu_count())
    t1 = time.time()
    f0, conf = estimate(model, audio)
    t2 = time.time()
    np.savez(f"out/{tag}.npz", f0=f0, conf=conf, hop_s=HOP / SR, offset_s=0.005 if kind == "fcpe" else 0.0)

    song, sr = librosa.load("audio/song.wav", sr=22050, mono=True)
    tone = sine(f0, sr, HOP / SR)
    n = min(len(song), len(tone))
    sf.write(f"out/{tag}.check.wav", np.stack([song[:n] * 0.6, tone[:n]], 1).sum(1, keepdims=True), sr)

    dur = len(audio) / SR
    print(f"{tag}: load {t1 - t0:.1f}s, pitch {t2 - t1:.1f}s for {dur:.0f}s audio (RTF {(t2 - t1) / dur:.3f}), "
          f"voiced {np.mean(f0 > 0):.0%}")


if __name__ == "__main__":
    main()
