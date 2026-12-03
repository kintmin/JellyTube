use std::ffi::c_void;
use std::ptr::NonNull;

use raw_window_handle::{RawDisplayHandle, RawWindowHandle, UiKitDisplayHandle, UiKitWindowHandle};

use super::Renderer;

/// `view` 는 UIView 포인터다. 호출자가 destroy 때까지 뷰를 붙들고 있어야 한다.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn wgpu_rain_create(
    view: *mut c_void,
    width: u32,
    height: u32,
    cover: *const u8,
    cover_len: usize,
    cover_w: u32,
    cover_h: u32,
) -> *mut c_void {
    let raw_window = RawWindowHandle::UiKit(UiKitWindowHandle::new(
        NonNull::new(view).expect("null UIView"),
    ));
    let raw_display = RawDisplayHandle::UiKit(UiKitDisplayHandle::new());
    let data = unsafe { std::slice::from_raw_parts(cover, cover_len) };
    let renderer = Renderer::new(
        std::ptr::null_mut(),
        raw_display,
        raw_window,
        width,
        height,
        data,
        cover_w,
        cover_h,
    );
    Box::into_raw(Box::new(renderer)) as *mut c_void
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn wgpu_rain_resize(handle: *mut c_void, width: u32, height: u32) {
    unsafe { &mut *(handle as *mut Renderer) }.resize(width, height);
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn wgpu_rain_render(handle: *mut c_void, time: f32) {
    unsafe { &mut *(handle as *mut Renderer) }.render(time);
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn wgpu_rain_destroy(handle: *mut c_void) {
    drop(unsafe { Box::from_raw(handle as *mut Renderer) });
}
