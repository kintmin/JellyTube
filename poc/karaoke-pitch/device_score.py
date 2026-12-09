"""기기에서 뽑은 f0 덤프(# 머리줄 뒤에 10ms 마다 한 줄)를 참고 갈래와 비교해 채점한다.

  python device_score.py [--offset=초] <덤프>.txt [...]

참고 갈래(vocals_melroformer_rmvpe)는 ./run.sh ref 가 만든다.
"""
import os
import sys

import numpy as np

import bench

# 기기는 앱이 받은 AAC(m4a)를, PC 는 yt-dlp 가 받은 Opus 를 디코딩한다. 두 파일의 시작 지연이 달라
# Android(MediaCodec) 결과가 4프레임 늦게 나온다(구간별 최적 지연이 처음·중간·끝 모두 -40ms 로 같았다).
# iOS(AVAudioFile)는 AAC 인코더 지연을 잘라내 1프레임 이르게 나오므로 --offset=0.01 을 준다.
# PC 에서 song.wav 로 뽑은 덤프는 기준과 같은 파일이라 --offset=0 을 준다.
DEVICE_OFFSET_S = -0.04


def main():
    args = sys.argv[1:]
    offset = DEVICE_OFFSET_S
    if args and args[0].startswith("--offset="):
        offset = float(args.pop(0).split("=", 1)[1])
    for path in args:
        header = [line[2:].strip() for line in open(path, encoding="utf-8") if line.startswith("#")]
        f0 = np.array([float(line) for line in open(path, encoding="utf-8") if not line.startswith("#")])
        tag = "dev_" + os.path.splitext(os.path.basename(path))[0]
        np.savez(f"out/{tag}.npz", f0=f0, conf=f0 * 0, hop_s=0.01, offset_s=offset)
        frame, false_voiced, note, extra = bench.score(tag)
        print(os.path.basename(path))
        for line in header:
            print("  " + line)
        print(f"  프레임 일치 {frame:.1%} · 잘못된 유성 {false_voiced:.1%} · 음표 일치 {note:.1%} · 없는 음표 {extra:.1%}")


if __name__ == "__main__":
    main()
