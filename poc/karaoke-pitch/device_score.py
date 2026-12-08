"""기기 PoC 의 덤프(f0 한 줄에 하나)를 참고 갈래와 비교해 채점한다.

  adb pull /sdcard/Android/data/<앱 id>/files/pitch_poc/ out/device/
  python device_score.py out/device/pitch_poc/<덤프>.txt [...]

참고 갈래(vocals_melroformer_rmvpe)는 ./run.sh ref 가 만든다.
"""
import os
import sys

import numpy as np

import bench

# 기기는 앱이 받은 AAC(m4a)를, PC 는 yt-dlp 가 받은 Opus 를 디코딩한다. 두 파일의 시작 지연이 달라
# 기기 결과가 4프레임 늦게 나온다(구간별 최적 지연이 처음·중간·끝 모두 -40ms 로 같았다).
DEVICE_OFFSET_S = -0.04


def main():
    for path in sys.argv[1:]:
        header = [line[2:].strip() for line in open(path, encoding="utf-8") if line.startswith("#")]
        f0 = np.array([float(line) for line in open(path, encoding="utf-8") if not line.startswith("#")])
        tag = "dev_" + os.path.splitext(os.path.basename(path))[0]
        np.savez(f"out/{tag}.npz", f0=f0, conf=f0 * 0, hop_s=0.01, offset_s=DEVICE_OFFSET_S)
        frame, false_voiced, note, extra = bench.score(tag)
        print(os.path.basename(path))
        for line in header:
            print("  " + line)
        print(f"  프레임 일치 {frame:.1%} · 잘못된 유성 {false_voiced:.1%} · 음표 일치 {note:.1%} · 없는 음표 {extra:.1%}")


if __name__ == "__main__":
    main()
