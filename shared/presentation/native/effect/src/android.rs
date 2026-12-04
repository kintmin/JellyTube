use std::ffi::c_void;
use std::ptr::NonNull;

use jni::JNIEnv;
use jni::objects::{JByteBuffer, JClass, JFloatArray, JObject};
use jni::sys::{jboolean, jfloat, jint, jlong, jobject};
use raw_window_handle::{
    AndroidDisplayHandle, AndroidNdkWindowHandle, RawDisplayHandle, RawWindowHandle,
};

use super::{Effects, Glitch, Layer, Renderer, View, glass_from_flat};

#[link(name = "android")]
unsafe extern "C" {
    fn ANativeWindow_fromSurface(env: *mut jni::sys::JNIEnv, surface: jobject) -> *mut c_void;
    fn ANativeWindow_release(window: *mut c_void);
}

impl Drop for Renderer {
    fn drop(&mut self) {
        unsafe { ANativeWindow_release(self.window) };
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_presentation_platform_RainEffectNative_create(
    env: JNIEnv,
    _class: JClass,
    surface: JObject,
    width: jint,
    height: jint,
    cover: JByteBuffer,
    cover_w: jint,
    cover_h: jint,
    is_front: jboolean,
    weather: jint,
    screen: jint,
    camera: jint,
    camera_paused: jboolean,
) -> jlong {
    android_logger::init_once(
        android_logger::Config::default()
            .with_max_level(log::LevelFilter::Info)
            .with_tag("RainEffect"),
    );
    let (Ok(ptr), Ok(len)) = (env.get_direct_buffer_address(&cover), env.get_direct_buffer_capacity(&cover)) else {
        return 0;
    };
    let data = unsafe { std::slice::from_raw_parts(ptr, len) };
    let window = unsafe { ANativeWindow_fromSurface(env.get_raw(), surface.as_raw()) };
    let Some(window_ptr) = NonNull::new(window) else { return 0 };
    let raw_window = RawWindowHandle::AndroidNdk(AndroidNdkWindowHandle::new(window_ptr));
    let raw_display = RawDisplayHandle::Android(AndroidDisplayHandle::new());
    // 실패하면 0 을 돌려준다. panic 은 abort 라 앱 전체가 죽는다.
    match Renderer::new(
        window,
        raw_display,
        raw_window,
        width as u32,
        height as u32,
        data,
        cover_w as u32,
        cover_h as u32,
        if is_front != 0 { Layer::Front } else { Layer::Back },
        Effects::from_indices(weather, screen, camera, camera_paused != 0),
    ) {
        Some(renderer) => Box::into_raw(Box::new(renderer)) as jlong,
        None => {
            unsafe { ANativeWindow_release(window) };
            0
        }
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_presentation_platform_RainEffectNative_resize(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    width: jint,
    height: jint,
) {
    let renderer = unsafe { &mut *(handle as *mut Renderer) };
    renderer.resize(width as u32, height as u32);
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_presentation_platform_RainEffectNative_setView(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    zoom: jfloat,
    center_x: jfloat,
    center_y: jfloat,
    shift_x: jfloat,
    shift_y: jfloat,
) {
    let renderer = unsafe { &mut *(handle as *mut Renderer) };
    renderer.set_view(View { zoom, center: [center_x, center_y], shift: [shift_x, shift_y] });
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_presentation_platform_RainEffectNative_setGlass(
    env: JNIEnv,
    _class: JClass,
    handle: jlong,
    values: JFloatArray,
) {
    let renderer = unsafe { &mut *(handle as *mut Renderer) };
    let len = env.get_array_length(&values).unwrap_or(0) as usize;
    let mut buf = vec![0f32; len];
    if env.get_float_array_region(&values, 0, &mut buf).is_ok() {
        renderer.set_glass(&glass_from_flat(&buf));
    }
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_presentation_platform_RainEffectNative_render(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    time: jfloat,
) {
    let renderer = unsafe { &mut *(handle as *mut Renderer) };
    renderer.render(time);
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_presentation_platform_RainEffectNative_setEffects(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    weather: jint,
    screen: jint,
    camera: jint,
    camera_paused: jboolean,
) {
    let renderer = unsafe { &mut *(handle as *mut Renderer) };
    renderer.set_effects(Effects::from_indices(weather, screen, camera, camera_paused != 0));
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_presentation_platform_RainEffectNative_setGlitch(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    top: jfloat,
    bottom: jfloat,
    left: jfloat,
    right: jfloat,
    shift: jfloat,
    strength: jfloat,
) {
    let renderer = unsafe { &mut *(handle as *mut Renderer) };
    renderer.set_glitch(Glitch { top, bottom, left, right, shift, strength });
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_presentation_platform_RainEffectNative_destroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    drop(unsafe { Box::from_raw(handle as *mut Renderer) });
}
