use std::ffi::c_void;
use std::ptr::NonNull;

use raw_window_handle::{RawDisplayHandle, RawWindowHandle, UiKitDisplayHandle, UiKitWindowHandle};

use super::{Effects, Glitch, Layer, Renderer, View, glass_from_flat};

/// `view` 는 UIView 포인터다. 호출자가 destroy 때까지 뷰를 붙들고 있어야 한다.
#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_effect_create(
    view: *mut c_void,
    width: u32,
    height: u32,
    cover: *const u8,
    cover_len: usize,
    cover_w: u32,
    cover_h: u32,
    is_front: bool,
    weather: i32,
    screen: i32,
    camera: i32,
    camera_paused: bool,
) -> *mut c_void {
    let Some(view) = NonNull::new(view) else { return std::ptr::null_mut() };
    let raw_window = RawWindowHandle::UiKit(UiKitWindowHandle::new(view));
    let raw_display = RawDisplayHandle::UiKit(UiKitDisplayHandle::new());
    let data = unsafe { std::slice::from_raw_parts(cover, cover_len) };
    // 실패하면 null 을 돌려준다. panic 은 abort 라 앱 전체가 죽는다.
    let layer = if is_front { Layer::Front } else { Layer::Back };
    let effects = Effects::from_indices(weather, screen, camera, camera_paused);
    match Renderer::new(std::ptr::null_mut(), raw_display, raw_window, width, height, data, cover_w, cover_h, layer, effects) {
        Some(renderer) => Box::into_raw(Box::new(renderer)) as *mut c_void,
        None => std::ptr::null_mut(),
    }
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_effect_resize(handle: *mut c_void, width: u32, height: u32) {
    unsafe { &mut *(handle as *mut Renderer) }.resize(width, height);
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_effect_set_view(
    handle: *mut c_void,
    zoom: f32,
    center_x: f32,
    center_y: f32,
    shift_x: f32,
    shift_y: f32,
) {
    unsafe { &mut *(handle as *mut Renderer) }
        .set_view(View { zoom, center: [center_x, center_y], shift: [shift_x, shift_y] });
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_effect_set_glass(handle: *mut c_void, values: *const f32, len: usize) {
    let values = unsafe { std::slice::from_raw_parts(values, len) };
    unsafe { &mut *(handle as *mut Renderer) }.set_glass(&glass_from_flat(values));
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_effect_render(handle: *mut c_void, time: f32) {
    unsafe { &mut *(handle as *mut Renderer) }.render(time);
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_effect_destroy(handle: *mut c_void) {
    drop(unsafe { Box::from_raw(handle as *mut Renderer) });
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_effect_set_effects(handle: *mut c_void, weather: i32, screen: i32, camera: i32, camera_paused: bool) {
    unsafe { &mut *(handle as *mut Renderer) }.set_effects(Effects::from_indices(weather, screen, camera, camera_paused));
}

#[unsafe(no_mangle)]
pub unsafe extern "C" fn jt_effect_set_glitch(
    handle: *mut c_void,
    top: f32,
    bottom: f32,
    left: f32,
    right: f32,
    shift: f32,
    strength: f32,
) {
    unsafe { &mut *(handle as *mut Renderer) }.set_glitch(Glitch { top, bottom, left, right, shift, strength });
}
