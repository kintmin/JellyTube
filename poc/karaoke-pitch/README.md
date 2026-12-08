# 노래방 음정 PoC — 1단계: 품질 상한

`docs/experiments/karaoke-pitch.md` 를 다시 보기 위한 PC 실험이다. 앱 코드는 건드리지 않는다.
**같은 ONNX 파일이면 PC 와 기기의 결과가 같으므로**, 여기서는 품질만 판단하고 속도는 2단계에서 기기로 잰다.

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
