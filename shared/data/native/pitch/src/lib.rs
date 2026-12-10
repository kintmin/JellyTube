use std::path::Path;
use std::sync::{Mutex, OnceLock};

use audioadapter_buffers::direct::InterleavedSlice;
use ort::environment::Environment;
use ort::session::Session;
use ort::value::Tensor;
use rubato::{Fft, FixedSync, Resampler};

pub const SAMPLE_RATE: usize = 16_000;
const HOP: usize = 160;
const CONTEXT: usize = SAMPLE_RATE;
/// RMVPE 칸은 32.70Hz 부터 20cent 간격.
const FIRST_CENTS: f64 = 1997.3794084376191;
const CENTS_STEP: f64 = 20.0;

/// 채널을 평균해 모노로 섞는다. 디코더 버퍼마다 부르므로 곡 전체를 다채널로 들고 있지 않는다.
pub fn downmix(interleaved: &[f32], channels: usize, out: &mut [f32]) -> Result<(), String> {
    if channels == 0 || interleaved.len() != out.len() * channels {
        return Err(format!("{} 샘플을 {channels} 채널 {} 프레임으로 나눌 수 없다", interleaved.len(), out.len()));
    }
    for (frame, mono) in interleaved.chunks_exact(channels).zip(out.iter_mut()) {
        *mono = frame.iter().sum::<f32>() / channels as f32;
    }
    Ok(())
}

pub fn resample(pcm: &[f32], rate_in: usize) -> Result<Vec<f32>, String> {
    if rate_in == 0 {
        return Err("rate_in 은 0 보다 커야 한다".into());
    }
    if rate_in == SAMPLE_RATE {
        return Ok(pcm.to_vec());
    }
    let mut resampler =
        Fft::<f32>::new(rate_in, SAMPLE_RATE, 1024, 1, FixedSync::Input).map_err(|e| e.to_string())?;
    let input = InterleavedSlice::new(pcm, 1, pcm.len()).map_err(|e| e.to_string())?;
    let output = resampler.process_all(&input, pcm.len(), None).map_err(|e| e.to_string())?;
    Ok(output.take_data())
}

/// ONNX Runtime 은 앱이 싣는 공유 라이브러리를 처음 한 번 불러와 쓴다.
#[cfg(not(target_os = "ios"))]
pub fn environment(ort_library: &Path) -> Result<&'static Environment, String> {
    init_once(|| ort::init_from(ort_library).map_err(|e| e.to_string()))
}

// 정적 ONNX Runtime 이 쓰는데 ort-sys 가 링크 목록에 넣지 않는 것들.
#[cfg(target_os = "ios")]
#[link(name = "UIKit", kind = "framework")]
#[link(name = "Network", kind = "framework")]
unsafe extern "C" {}

/// iOS 는 앱 바이너리에 정적으로 링크된 ONNX Runtime 을 쓴다.
#[cfg(target_os = "ios")]
pub fn environment() -> Result<&'static Environment, String> {
    init_once(|| Ok(ort::init()))
}

fn init_once(
    builder: impl FnOnce() -> Result<ort::environment::EnvironmentBuilder, String>,
) -> Result<&'static Environment, String> {
    static ENV: OnceLock<Environment> = OnceLock::new();
    once(&ENV, || builder()?.build().map_err(|e| e.to_string()))
}

/// ort 는 프로세스당 환경을 하나만 만들게 해, 동시에 처음 부른 쪽이 둘 다 만들면 늦은 쪽이 실패한다.
fn once<T>(cell: &'static OnceLock<T>, make: impl FnOnce() -> Result<T, String>) -> Result<&'static T, String> {
    static MAKING: Mutex<()> = Mutex::new(());
    if let Some(value) = cell.get() {
        return Ok(value);
    }
    let _making = MAKING.lock().unwrap_or_else(|poisoned| poisoned.into_inner());
    if let Some(value) = cell.get() {
        return Ok(value);
    }
    let value = make()?;
    Ok(cell.get_or_init(|| value))
}

/// 16kHz 모노 음원을 조각 + 앞뒤 1초 문맥으로 나눠 10ms 마다 f0(Hz, 무성은 0)를 낸다.
/// `on_chunk` 가 Err 를 내면 남은 조각을 추론하지 않고 그 Err 로 끝난다.
pub fn estimate(
    env: &Environment,
    model: &Path,
    audio: &[f32],
    chunk_seconds: usize,
    threshold: f32,
    mut on_chunk: impl FnMut(usize, usize) -> Result<(), String>,
) -> Result<Vec<f32>, String> {
    if chunk_seconds == 0 {
        return Err("chunk_seconds 는 0 보다 커야 한다".into());
    }
    let e = |e: ort::Error| e.to_string();
    let mut session = Session::builder(env).map_err(e)?.commit_from_file(model).map_err(e)?;
    let chunk = chunk_seconds * SAMPLE_RATE;
    let frames = audio.len() / HOP + 1;
    let mut f0 = vec![0f32; frames];
    let chunk_count = audio.len().div_ceil(chunk);
    for (index, s) in (0..audio.len()).step_by(chunk).enumerate() {
        on_chunk(index + 1, chunk_count)?;
        let a = s.saturating_sub(CONTEXT);
        let b = (s + chunk + CONTEXT).min(audio.len());
        let input = Tensor::from_array(([1usize, b - a], audio[a..b].to_vec())).map_err(e)?;
        let outputs = session.run(ort::inputs![input]).map_err(e)?;
        let (shape, salience) = outputs[0].try_extract_tensor::<f32>().map_err(e)?;
        let lo = (s - a) / HOP;
        let k = s / HOP;
        let count = (chunk.min(audio.len() - s) / HOP).min(frames - k);
        write_frames(&mut f0[k..k + count], shape, salience, lo, threshold)?;
    }
    Ok(f0)
}

/// 조각의 모델 출력 `[1, 프레임, 칸]` 에서 `lo` 번째 프레임부터 `out` 길이만큼 f0 로 옮긴다.
fn write_frames(out: &mut [f32], shape: &[i64], salience: &[f32], lo: usize, threshold: f32) -> Result<(), String> {
    let &[_, rows, bins] = shape else {
        return Err(format!("모델 출력이 [1, 프레임, 칸] 이 아니다: {shape:?}"));
    };
    let (rows, bins) = (rows as usize, bins as usize);
    if bins == 0 || rows < lo + out.len() || salience.len() < rows * bins {
        return Err(format!("모델 출력 {shape:?} 가 프레임 {}..{} 를 담지 못한다", lo, lo + out.len()));
    }
    for (j, f) in out.iter_mut().enumerate() {
        let row = &salience[(lo + j) * bins..(lo + j + 1) * bins];
        *f = decode(row, threshold);
    }
    Ok(())
}

/// 봉우리 주변 9칸의 salience 가중 평균(모델이 함께 내놓는 디코더).
fn decode(salience: &[f32], threshold: f32) -> f32 {
    let peak = (0..salience.len()).fold(0, |p, i| if salience[i] > salience[p] { i } else { p });
    if salience[peak] <= threshold {
        return 0.0;
    }
    let (mut weight_sum, mut cents_sum) = (0f64, 0f64);
    for i in peak.saturating_sub(4)..=(peak + 4).min(salience.len() - 1) {
        let w = salience[i].max(0.0) as f64;
        weight_sum += w;
        cents_sum += w * (FIRST_CENTS + CENTS_STEP * i as f64);
    }
    (10.0 * 2f64.powf(cents_sum / weight_sum.max(1e-12) / 1200.0)) as f32
}

#[cfg(target_os = "ios")]
mod ios;

/// JNI 함수 이름이 바인딩할 Kotlin 클래스 경로를 정한다 — 클래스를 옮기면 이름도 바꿔야 링크된다.
/// `panic = "abort"` 라 panic 은 Java 예외가 아니라 프로세스 종료다: 입력은 Err 로 거른다.
#[cfg(target_os = "android")]
mod android {
    use std::path::Path;

    use jni::JNIEnv;
    use jni::objects::{JClass, JFloatArray, JObject, JString, JValue};
    use jni::sys::{jfloat, jfloatArray, jint};

    fn read(env: &mut JNIEnv, array: &JFloatArray) -> jni::errors::Result<Vec<f32>> {
        let mut buf = vec![0f32; env.get_array_length(array)? as usize];
        env.get_float_array_region(array, 0, &mut buf)?;
        Ok(buf)
    }

    fn give(env: &mut JNIEnv, result: Result<Vec<f32>, String>) -> jfloatArray {
        let made = result.and_then(|data| {
            let out = env.new_float_array(data.len() as i32).map_err(|e| e.to_string())?;
            env.set_float_array_region(&out, 0, &data).map_err(|e| e.to_string())?;
            Ok(out)
        });
        match made {
            Ok(out) => out.into_raw(),
            Err(message) => {
                if !env.exception_check().unwrap_or(false) {
                    let _ = env.throw_new("java/lang/RuntimeException", message);
                }
                std::ptr::null_mut()
            }
        }
    }

    #[unsafe(no_mangle)]
    pub extern "system" fn Java_com_kintmin_data_karaoke_1pitch_PitchNative_downmix<'l>(
        mut env: JNIEnv<'l>,
        _class: JClass<'l>,
        interleaved: JFloatArray<'l>,
        frames: jint,
        channels: jint,
        out: JFloatArray<'l>,
        out_offset: jint,
    ) {
        let result = (|| -> Result<(), String> {
            let (frames, channels, out_offset) = match (usize::try_from(frames), usize::try_from(channels), usize::try_from(out_offset)) {
                (Ok(f), Ok(c), Ok(o)) => (f, c, o),
                _ => return Err("frames·channels·out_offset 이 음수다".into()),
            };
            let mut input = vec![0f32; frames * channels];
            env.get_float_array_region(&interleaved, 0, &mut input).map_err(|e| e.to_string())?;
            let mut mono = vec![0f32; frames];
            super::downmix(&input, channels, &mut mono)?;
            env.set_float_array_region(&out, out_offset as i32, &mono).map_err(|e| e.to_string())
        })();
        if let Err(message) = result {
            if !env.exception_check().unwrap_or(false) {
                let _ = env.throw_new("java/lang/RuntimeException", message);
            }
        }
    }

    #[unsafe(no_mangle)]
    pub extern "system" fn Java_com_kintmin_data_karaoke_1pitch_PitchNative_resample<'l>(
        mut env: JNIEnv<'l>,
        _class: JClass<'l>,
        pcm: JFloatArray<'l>,
        rate_in: jint,
    ) -> jfloatArray {
        let result = usize::try_from(rate_in)
            .map_err(|_| "rate_in 이 음수다".to_string())
            .and_then(|rate_in| Ok((rate_in, read(&mut env, &pcm).map_err(|e| e.to_string())?)))
            .and_then(|(rate_in, pcm)| super::resample(&pcm, rate_in));
        give(&mut env, result)
    }

    #[unsafe(no_mangle)]
    pub extern "system" fn Java_com_kintmin_data_karaoke_1pitch_PitchNative_estimate<'l>(
        mut env: JNIEnv<'l>,
        _class: JClass<'l>,
        ort_library: JString<'l>,
        model: JString<'l>,
        audio: JFloatArray<'l>,
        chunk_seconds: jint,
        threshold: jfloat,
        on_chunk: JObject<'l>,
    ) -> jfloatArray {
        let result = (|| -> Result<Vec<f32>, String> {
            let ort_library: String = env.get_string(&ort_library).map_err(|e| e.to_string())?.into();
            let model: String = env.get_string(&model).map_err(|e| e.to_string())?.into();
            let audio = read(&mut env, &audio).map_err(|e| e.to_string())?;
            let chunk_seconds = usize::try_from(chunk_seconds).map_err(|_| "chunk_seconds 가 음수다".to_string())?;
            let ort_env = super::environment(Path::new(&ort_library))?;
            // 콜백이 던진 예외(취소 포함)가 걸린 채로 JNI 를 다시 부르면 안 되므로 여기서 끊는다.
            super::estimate(ort_env, Path::new(&model), &audio, chunk_seconds, threshold, |i, n| {
                env.call_method(&on_chunk, "onChunk", "(II)V", &[JValue::Int(i as i32), JValue::Int(n as i32)])
                    .map(|_| ())
                    .map_err(|e| e.to_string())
            })
        })();
        give(&mut env, result)
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::sync::atomic::{AtomicUsize, Ordering};
    use std::sync::{Arc, Barrier};

    #[test]
    fn once_makes_the_value_once_when_threads_race() {
        static CELL: OnceLock<usize> = OnceLock::new();
        static MADE: AtomicUsize = AtomicUsize::new(0);
        let barrier = Arc::new(Barrier::new(8));
        let threads: Vec<_> = (0..8)
            .map(|_| {
                let barrier = barrier.clone();
                std::thread::spawn(move || {
                    barrier.wait();
                    once(&CELL, || {
                        MADE.fetch_add(1, Ordering::SeqCst);
                        std::thread::sleep(std::time::Duration::from_millis(50));
                        Ok(7)
                    })
                    .copied()
                })
            })
            .collect();
        for t in threads {
            assert_eq!(t.join().unwrap(), Ok(7));
        }
        assert_eq!(MADE.load(Ordering::SeqCst), 1);
    }

    #[test]
    fn once_retries_after_a_failed_make() {
        static CELL: OnceLock<usize> = OnceLock::new();
        assert!(once(&CELL, || Err("실패".into())).is_err());
        assert_eq!(once(&CELL, || Ok(3)).copied(), Ok(3));
    }

    #[test]
    fn write_frames_rejects_an_output_that_is_not_rank_3() {
        let mut out = [0f32; 2];
        assert!(write_frames(&mut out, &[4, 360], &[0.0; 1440], 0, 0.25).is_err());
    }

    #[test]
    fn write_frames_rejects_an_output_with_too_few_frames() {
        let mut out = [0f32; 3];
        assert!(write_frames(&mut out, &[1, 2, 360], &[0.0; 720], 0, 0.25).is_err());
    }

    #[test]
    fn downmix_averages_the_channels_of_each_frame() {
        let mut out = [0f32; 2];
        downmix(&[1.0, 0.0, -0.5, 0.5], 2, &mut out).unwrap();
        assert_eq!(out, [0.5, 0.0]);
    }

    #[test]
    fn downmix_rejects_a_buffer_that_does_not_fit_the_frames() {
        let mut out = [0f32; 2];
        assert!(downmix(&[1.0, 0.0, -0.5], 2, &mut out).is_err());
        assert!(downmix(&[], 0, &mut []).is_err());
    }

    #[test]
    fn write_frames_decodes_each_frame() {
        let bins = 360;
        let mut salience = vec![0f32; 2 * bins];
        salience[bins + 100] = 0.9;
        let mut out = [1f32; 1];
        write_frames(&mut out, &[1, 2, bins as i64], &salience, 1, 0.25).unwrap();
        assert!((out[0] - decode(&salience[bins..], 0.25)).abs() < 1e-6 && out[0] > 0.0);
    }
}
