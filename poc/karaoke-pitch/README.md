# 노래방 음정 PoC

`docs/experiments/karaoke-pitch.md` 를 다시 보기 위한 실험이다. 1단계는 PC 에서 품질을, 2단계는 기기에서
시간·메모리·발열을 본다. **같은 ONNX 파일이면 PC 와 기기의 결과가 같다** — 기기 덤프를 PC 의 참고 갈래로 채점한다.

## 갈래

| 갈래 | 파이프라인 | 기기 후보 크기 |
|---|---|---|
| B1 | 원곡 → FCPE | 47.8MB |
| B2 | 원곡 → RMVPE | 185.8MB |
| A1 | 원곡 → SCNet int8 → FCPE | 12.9MB + 47.8MB |
| 참고 | 원곡 → Mel-RoFormer fp16 → RMVPE | 464MB + 185.8MB, 품질 상한 |

## 준비와 실행

```sh
python -m venv .venv
./.venv/Scripts/pip install yt-dlp imageio-ffmpeg onnxruntime numpy soundfile librosa matplotlib huggingface_hub
# 곡: 주니퍼 - 하늘 끝에서 흘린 눈물 (yt-dlp 로 audio/song.wav), 모델: models/ (run.sh 가 없으면 받는다)
./run.sh          # B1, B2, A1
./run.sh ref      # 참고 갈래까지 (CPU 로 오래 걸린다)
```

## 보는 법

- `out/*.check.wav` — 원곡에 추출한 음정을 사인파로 겹친 것. 사인파가 노래를 따라가는지 귀로 판단한다.
- `out/compare_NN.png` — 20초 단위로 갈래별 음정 곡선을 겹친 그림. 세로축이 음이름이다.
- 참고 갈래를 돌렸으면 `compare.py vocals_melroformer_rmvpe` 가 각 갈래의 기준 일치율을 낸다.

## 2단계: 기기

기기 측정 앱 코드는 이 트리에 없다 — 병합 전에 걷어냈고 PR #207 의 커밋에 남아 있다. 그 브랜치의 debug 빌드는
별도 앱(`com.kintmin.jellytube.pitchpoc`)으로 깔리고, 곡 세부정보에 "음정 분석 (PoC)" 가 생긴다. 리샘플러로
TarsosDSP(GPL-3.0)를 쓰므로 그 코드를 앱으로 가져오지 않는다. 모델은 APK 에 넣지 않으므로 먼저 만들어 올린다.

```sh
python device_models.py      # rmvpe-int8.onnx, scnet-vocals.int8.onnx
adb push models/rmvpe-int8.onnx models/rmvpe.onnx models/fcpe.onnx models/scnet-vocals.int8.onnx     /sdcard/Android/data/com.kintmin.jellytube.pitchpoc/files/models/
```

- Git Bash 에서는 `export MSYS_NO_PATHCONV=1` 을 먼저 한다. 아니면 `/sdcard/...` 가 Windows 경로로 바뀐다.
- 분석 중에는 `./device_monitor.sh <serial> out/mon.csv` 로 CPU%·코어 주파수·GPU·배터리 온도를 2초마다 남긴다.
  SoC 온도는 루트 없이 읽을 수 없다. 충전 중이면 배터리 온도와 잔량은 판단에 쓰지 않는다.
- 결과 화면의 덤프 파일을 받아 채점한다.

```sh
adb pull /sdcard/Android/data/com.kintmin.jellytube.pitchpoc/files/pitch_poc/ out/device/
python device_score.py out/device/pitch_poc/*.txt
```
