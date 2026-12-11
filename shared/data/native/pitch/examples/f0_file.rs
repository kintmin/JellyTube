//! PC 확인용: f32 모노 PCM 파일을 앱과 같은 경로(리샘플 → 추론)로 돌려 덤프 형식으로 쓴다.
//!   cargo run --release --example f0_file -- <onnxruntime.dll> <model.onnx> <pcm.f32> <rate> <out.txt>
//! iOS 는 ORT 를 정적 링크해 첫 인자를 무시한다 — 시뮬레이터에서는 `xcrun simctl spawn` 으로 돌린다.
use std::path::Path;
use std::time::Instant;

fn main() {
    let a: Vec<String> = std::env::args().collect();
    let bytes = std::fs::read(&a[3]).unwrap();
    let pcm: Vec<f32> = bytes.chunks_exact(4).map(|b| f32::from_le_bytes(b.try_into().unwrap())).collect();
    let t0 = Instant::now();
    let audio = jellytube_pitch::resample(&pcm, a[4].parse().unwrap()).unwrap();
    let t1 = Instant::now();
    #[cfg(not(target_os = "ios"))]
    let env = jellytube_pitch::environment(Path::new(&a[1])).unwrap();
    #[cfg(target_os = "ios")]
    let env = jellytube_pitch::environment().unwrap();
    let f0 = jellytube_pitch::estimate(env, Path::new(&a[2]), &audio, 10, 0.25, |_, _| Ok(())).unwrap();
    let t2 = Instant::now();
    let mut out = format!("# resample_ms={} inference_ms={}\n", (t1 - t0).as_millis(), (t2 - t1).as_millis());
    for v in f0 {
        out += &format!("{v}\n");
    }
    std::fs::write(&a[5], out).unwrap();
}
