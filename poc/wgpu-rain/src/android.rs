use std::ffi::c_void;
use std::ptr::NonNull;

use jni::JNIEnv;
use jni::objects::{JByteBuffer, JClass, JObject};
use jni::sys::{jfloat, jint, jlong, jobject};
use raw_window_handle::{
    AndroidDisplayHandle, AndroidNdkWindowHandle, RawDisplayHandle, RawWindowHandle,
};

use super::Renderer;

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
pub extern "system" fn Java_com_kintmin_jellytube_poc_WgpuRainNative_create(
    env: JNIEnv,
    _class: JClass,
    surface: JObject,
    width: jint,
    height: jint,
    cover: JByteBuffer,
    cover_w: jint,
    cover_h: jint,
) -> jlong {
    android_logger::init_once(
        android_logger::Config::default()
            .with_max_level(log::LevelFilter::Info)
            .with_tag("WgpuRain"),
    );
    let window = unsafe { ANativeWindow_fromSurface(env.get_raw(), surface.as_raw()) };
    let ptr = env.get_direct_buffer_address(&cover).expect("cover address");
    let len = env.get_direct_buffer_capacity(&cover).expect("cover capacity");
    let data = unsafe { std::slice::from_raw_parts(ptr, len) };
    let raw_window = RawWindowHandle::AndroidNdk(AndroidNdkWindowHandle::new(
        NonNull::new(window).expect("null ANativeWindow"),
    ));
    let raw_display = RawDisplayHandle::Android(AndroidDisplayHandle::new());
    let renderer = Renderer::new(
        window,
        raw_display,
        raw_window,
        width as u32,
        height as u32,
        data,
        cover_w as u32,
        cover_h as u32,
    );
    Box::into_raw(Box::new(renderer)) as jlong
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_jellytube_poc_WgpuRainNative_resize(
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
pub extern "system" fn Java_com_kintmin_jellytube_poc_WgpuRainNative_render(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
    time: jfloat,
) {
    let renderer = unsafe { &mut *(handle as *mut Renderer) };
    renderer.render(time);
}

#[unsafe(no_mangle)]
pub extern "system" fn Java_com_kintmin_jellytube_poc_WgpuRainNative_destroy(
    _env: JNIEnv,
    _class: JClass,
    handle: jlong,
) {
    drop(unsafe { Box::from_raw(handle as *mut Renderer) });
}
