use std::ffi::{CStr, CString, c_char, c_void};
use std::path::Path;

type OnChunk = extern "C" fn(context: *mut c_void, index: u32, count: u32) -> bool;

/// 실패하면 false 이고 `error` 에 메시지를 담는다. panic 은 abort 라 앱 전체가 죽으므로 입력은 Err 로 거른다.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_pitch_estimate(
    model: *const c_char,
    pcm: *const f32,
    len: usize,
    rate_in: u32,
    chunk_seconds: u32,
    threshold: f32,
    on_chunk: OnChunk,
    context: *mut c_void,
    out: *mut *mut f32,
    out_len: *mut usize,
    error: *mut *mut c_char,
) -> bool {
    let result = (|| -> Result<Vec<f32>, String> {
        if model.is_null() || (pcm.is_null() && len > 0) {
            return Err("model 이나 pcm 이 null 이다".into());
        }
        let model = unsafe { CStr::from_ptr(model) }.to_str().map_err(|e| e.to_string())?;
        let pcm = if len == 0 { &[][..] } else { unsafe { std::slice::from_raw_parts(pcm, len) } };
        let audio = super::resample(pcm, rate_in as usize)?;
        let env = super::environment()?;
        super::estimate(env, Path::new(model), &audio, chunk_seconds as usize, threshold, |i, n| {
            if on_chunk(context, i as u32, n as u32) { Ok(()) } else { Err("취소됐다".into()) }
        })
    })();
    match result {
        Ok(f0) => {
            let f0 = f0.into_boxed_slice();
            unsafe {
                *out_len = f0.len();
                *out = Box::into_raw(f0) as *mut f32;
            }
            true
        }
        Err(message) => {
            let message = CString::new(message.replace('\0', " ")).unwrap_or_default();
            unsafe { *error = message.into_raw() };
            false
        }
    }
}

/// `out` 은 `frames` 개를 받을 자리여야 한다. 입력이 맞지 않으면 false 다.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_pitch_downmix(interleaved: *const f32, frames: usize, channels: u32, out: *mut f32) -> bool {
    if interleaved.is_null() || out.is_null() || frames == 0 {
        return frames == 0;
    }
    let channels = channels as usize;
    let input = unsafe { std::slice::from_raw_parts(interleaved, frames * channels) };
    let output = unsafe { std::slice::from_raw_parts_mut(out, frames) };
    super::downmix(input, channels, output).is_ok()
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_pitch_free_f0(f0: *mut f32, len: usize) {
    if !f0.is_null() {
        drop(unsafe { Box::from_raw(std::ptr::slice_from_raw_parts_mut(f0, len)) });
    }
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_pitch_free_error(error: *mut c_char) {
    if !error.is_null() {
        drop(unsafe { CString::from_raw(error) });
    }
}
