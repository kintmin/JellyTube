"""보컬 분리: audio/song.wav -> out/vocals_<model>.wav

  python separate.py scnet          # int8, 12.9MB — 기기 후보
  python separate.py melroformer    # fp16 464MB — 품질 상한 참고용(무겁다)

분할·페이드·정규화는 Music-Source-Separation-Training 의 demix() 를 따른다
(audiojs/neural-separate README 'Algorithm' 의 'complex' 와 mel-roformer 모델 카드).
"""
import sys
import time

import librosa
import numpy as np
import onnxruntime as ort
import soundfile as sf

SR = 44100

MODELS = {
    # 입력 [1,4,2049,476]: STFT n4096 hop1024, 창 없음, 1/sqrt(n) 정규화. 출력 16채널 중 vocals 는 마지막 4채널.
    "scnet": dict(path="models/scnet.int8.onnx", n_fft=4096, hop=1024, window="rect", normalized=True,
                  chunk=485100, step=485100 // 4, frames=476, out=slice(12, 16), standardize=True),
    # 같은 구간을 4번이 아니라 2번 겹쳐 처리한다 — 시간 절반
    "scnet2": dict(path="models/scnet.int8.onnx", n_fft=4096, hop=1024, window="rect", normalized=True,
                   chunk=485100, step=485100 // 2, frames=476, out=slice(12, 16), standardize=True),
    # 입력 [1,4,1025,801]: STFT n2048 hop441, Hann, 정규화 없음. 출력이 곧 vocals.
    "melroformer": dict(path="models/mel-roformer.fp16.onnx", n_fft=2048, hop=441, window="hann", normalized=False,
                        chunk=352800, step=352800 // 2, frames=801, out=slice(0, 4), standardize=False),
}


def _window(kind, n):
    return np.ones(n) if kind == "rect" else np.hanning(n + 1)[:-1]  # periodic Hann (torch.hann_window)


def stft(x, n_fft, hop, win, normalized):
    pad = np.pad(x, (n_fft // 2, n_fft // 2), mode="reflect")
    n = 1 + (len(pad) - n_fft) // hop
    idx = np.arange(n_fft)[None, :] + hop * np.arange(n)[:, None]
    spec = np.fft.rfft(pad[idx] * win, axis=1).T  # [F, T]
    return spec / np.sqrt(n_fft) if normalized else spec


def istft(spec, n_fft, hop, win, normalized, length):
    frames = np.fft.irfft(spec.T * (np.sqrt(n_fft) if normalized else 1), n=n_fft, axis=1) * win
    total = n_fft + hop * (frames.shape[0] - 1)
    out, env = np.zeros(total), np.zeros(total)
    for i, f in enumerate(frames):
        out[i * hop:i * hop + n_fft] += f
        env[i * hop:i * hop + n_fft] += win ** 2
    out /= np.maximum(env, 1e-8)
    return out[n_fft // 2:n_fft // 2 + length]


def run_segment(sess, seg, m):
    win = _window(m["window"], m["n_fft"])
    specs = [stft(seg[c], m["n_fft"], m["hop"], win, m["normalized"]) for c in range(2)]
    t = specs[0].shape[1]
    x = np.zeros((1, 4, specs[0].shape[0], m["frames"]), np.float32)
    for c in range(2):
        x[0, 2 * c, :, :t] = specs[c].real
        x[0, 2 * c + 1, :, :t] = specs[c].imag
    y = sess.run(None, {sess.get_inputs()[0].name: x})[0][0, m["out"], :, :t]
    return np.stack([istft(y[2 * c] + 1j * y[2 * c + 1], m["n_fft"], m["hop"], win, m["normalized"], seg.shape[1])
                     for c in range(2)])


def demix(mix, sess, m):
    chunk, step = m["chunk"], m["step"]
    fade = chunk // 10
    mean = std = None
    if m["standardize"]:
        mono = mix.mean(0)
        mean, std = mono.mean(), mono.std()
        mix = (mix - mean) / std
    border = chunk - step
    length = mix.shape[1]
    if length > 2 * border:
        mix = np.pad(mix, ((0, 0), (border, border)), mode="reflect")
    total = mix.shape[1]
    out, cnt = np.zeros_like(mix), np.zeros(total)
    starts = list(range(0, max(total - chunk, 0) + 1, step))
    if starts[-1] + chunk < total:
        starts.append(starts[-1] + step)
    for k, s in enumerate(starts):
        seg = mix[:, s:s + chunk]
        n = seg.shape[1]
        if n < chunk:
            seg = np.pad(seg, ((0, 0), (0, chunk - n)), mode="reflect" if n > chunk // 2 else "constant")
        w = np.ones(chunk)
        if k > 0:
            w[:fade] = np.linspace(0, 1, fade)
        if k < len(starts) - 1:
            w[-fade:] = np.linspace(1, 0, fade)
        y = run_segment(sess, seg, m)[:, :n] * w[:n]
        out[:, s:s + n] += y
        cnt[s:s + n] += w[:n]
        print(f"  segment {k + 1}/{len(starts)}", end="\r", flush=True)
    print()
    out /= np.maximum(cnt, 1e-8)
    if length > 2 * border:
        out = out[:, border:border + length]
    return out * std if m["standardize"] else out  # 평균(DC)은 어느 stem 에도 되돌리지 않는다


def main():
    name = sys.argv[1]
    m = MODELS[name]
    mix, _ = librosa.load("audio/song.wav", sr=SR, mono=False)
    o = ort.SessionOptions()
    o.intra_op_num_threads = 0
    t0 = time.time()
    sess = ort.InferenceSession(m["path"], o, providers=["CPUExecutionProvider"])
    t1 = time.time()
    vocals = demix(mix.astype(np.float64), sess, m)
    t2 = time.time()
    sf.write(f"out/vocals_{name}.wav", vocals.T.astype(np.float32), SR)
    dur = mix.shape[1] / SR
    print(f"{name}: load {t1 - t0:.1f}s, separate {t2 - t1:.1f}s for {dur:.0f}s audio (RTF {(t2 - t1) / dur:.3f})")


if __name__ == "__main__":
    main()
