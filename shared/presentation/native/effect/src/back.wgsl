@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.frame.xy;
    let fc = pos.xy;
    let light = weather_light(fc, res, u.frame.z);
    let uv = cover_uv(fc);
    let blur_lod = log2(max(u.extra.z * res.y / cover_scale(), 1.0));
    let clear = textureSampleLevel(cover_tex, cover_smp, uv, blur_lod).rgb * weather_dim() + light;

    // 유리 판 아래는 표지의 작은 mip 을 읽어 흐리고, 날씨는 약하게만 비친다.
    let m = glass_mask(fc, res);
    if (m <= 0.0) {
        return vec4<f32>(clear, 1.0);
    }
    let blur_texels = u.cover.w * res.y / cover_scale();
    let lod = log2(max(blur_texels, 1.0));
    let blurred = textureSampleLevel(cover_tex, cover_smp, uv, lod).rgb;
    let frosted = blurred * 0.62 + vec3<f32>(0.06, 0.06, 0.06) + light * 0.25;
    return vec4<f32>(mix(clear, frosted, m), 1.0);
}
