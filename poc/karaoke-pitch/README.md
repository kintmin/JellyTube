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
./.venv/Scripts/pip install yt-dlp imageio-ffmpeg "onnxruntime==1.30.0" onnx numpy soundfile librosa matplotlib huggingface_hub psutil mido
# 곡: 주니퍼 - 하늘 끝에서 흘린 눈물 (yt-dlp 로 audio/song.wav), 모델: models/ (run.sh 가 없으면 받는다)
./run.sh          # B1, B2, A1
./run.sh ref      # 참고 갈래까지 (CPU 로 오래 걸린다)
```

## 보는 법

- `out/*.check.wav` — 원곡에 추출한 음정을 사인파로 겹친 것. 사인파가 노래를 따라가는지 귀로 판단한다.
- `out/compare_NN.png` — 20초 단위로 갈래별 음정 곡선을 겹친 그림. 세로축이 음이름이다.
- 참고 갈래를 돌렸으면 `compare.py vocals_melroformer_rmvpe` 가 각 갈래의 기준 일치율을 낸다.

## 2단계: 기기

기기 쪽은 앱이 같은 모델로 뽑은 f0 덤프를 PC 에서 채점한다. 덤프는 `#` 로 시작하는 머리줄 뒤에 10ms 프레임마다
f0(Hz, 무성은 0)를 한 줄씩 적은 텍스트다. 모델은 APK 에 넣지 않으므로 만들어 앱의 외부 파일 폴더로 올린다.

```sh
python device_models.py      # models/rmvpe-int8.onnx
mkdir -p models/ort && cp models/rmvpe-int8.onnx models/ort/
python -m onnxruntime.tools.convert_onnx_models_to_ort models/ort --optimization_style Fixed   # models/ort/rmvpe-int8.ort
adb push models/ort/rmvpe-int8.ort /sdcard/Android/data/<앱 id>/files/models/
```

- Git Bash 에서는 `export MSYS_NO_PATHCONV=1` 을 먼저 한다. 아니면 `/sdcard/...` 가 Windows 경로로 바뀐다.
- 분석 중에는 `./device_monitor.sh <serial> <앱 id> out/mon.csv` 로 CPU%·코어 주파수·GPU·배터리 온도를 2초마다
  남긴다. SoC 온도는 루트 없이 읽을 수 없다. 충전 중이면 배터리 온도와 잔량은 판단에 쓰지 않는다.
- 덤프를 받아 채점한다: `python device_score.py <덤프>.txt`

## 3단계: Rust

`shared/data/native/pitch/` 는 앱이 쓰는 음정 추출이다 — 16kHz 리샘플(rubato), 조각 나누기, 추론(ort), salience 해석. 디코딩은 각 OS 가 하고
PCM 만 넘겨받는다. Android 와 PC 에서는 ONNX Runtime 을 링크하지 않고 실행할 때 공유 라이브러리를 연다(`ort` 의
`load-dynamic`) — Android 는 `ort/build.sh` 가 만든 `libonnxruntime.so` 다.

기기의 ONNX Runtime 은 `ort/` 의 레시피로 이 모델이 쓰는 연산만 넣어 빌드한다. 축소 빌드는 `.ort` 모델만 읽는다
(2단계의 변환). 변환 결과 `models/ort/required_operators.config` 의 연산이 `ort/required_operators.config` 와 다르면
옮기고 엔진을 다시 빌드한다. CI 는 develop 에 `ort/` 의 변경이 들어오면 빌드해 `ort` Release 에 `ort/build.sh id` 를 앞에 붙인 파일로 더한다.

```sh
pip install "onnxruntime==1.30.0" cmake ninja flatbuffers   # .ort 는 엔진과 같은 버전으로 만든다
ANDROID_HOME=<SDK> ort/build.sh android arm64-v8a out/ort
ort/build.sh ios out/ort                           # macOS
```

PC 에서는 venv 의 ONNX Runtime 으로 같은 경로를 돌려 덤프 형식으로 남긴다.

```sh
python -c "import soundfile as sf; x,sr=sf.read('audio/song.wav',dtype='float32',always_2d=True); x.mean(1).astype('<f4').tofile('out/song.f32'); print(sr)"
cargo run --manifest-path ../../shared/data/native/pitch/Cargo.toml --release --example f0_file -- .venv/Lib/site-packages/onnxruntime/capi/onnxruntime.dll   models/rmvpe-int8.onnx out/song.f32 48000 out/f0_rust.txt
python device_score.py --offset=0 out/f0_rust.txt
```

iOS 는 ONNX Runtime 을 정적으로 링크한다. `ort/build.sh ios` 가 만든 xcframework 경로를 준다. 시뮬레이터에서는 예제를 그대로 돌릴 수
있고, 첫 인자는 쓰지 않는다. 시뮬레이터 링크에는 clang 런타임을 직접 넘겨야 한다 — 앱 링크에서는 clang 이 넣는다.

```sh
export ORT_IOS_XCFWK_PATH=$PWD/out/ort/onnxruntime.xcframework IPHONEOS_DEPLOYMENT_TARGET=18.0
export CARGO_TARGET_AARCH64_APPLE_IOS_SIM_RUSTFLAGS="-C link-arg=$(xcrun clang --print-resource-dir)/lib/darwin/libclang_rt.iossim.a"
cargo build --manifest-path ../../shared/data/native/pitch/Cargo.toml --release --target aarch64-apple-ios-sim --example f0_file
xcrun simctl spawn booted ../../shared/data/native/pitch/target/aarch64-apple-ios-sim/release/examples/f0_file - <절대경로>/rmvpe-int8.ort <절대경로>/song.f32 48000 <절대경로>/f0_sim.txt
```

iOS 기기에서 `AVAudioFile` 로 디코딩한 덤프는 `--offset=0.01` 로 채점한다.
