// 빛을 받아 떠다니는 먼지. 느리게 올라가며 반짝임이 천천히 오르내린다.
fn dust_layer(uv: vec2<f32>, time: f32, scale: f32, speed: f32, radius: f32, seed: f32) -> f32 {
    var p = uv * scale;
    p.y = p.y + time * speed * scale;
    p.x = p.x + sin(time * 0.13 + seed) * 0.6;
    let id = floor(p);
    let r1 = hash21(id + seed);
    let r2 = hash21(id + seed + 17.0);
    let on = step(0.7, hash21(id + seed + 31.0));
    let center = vec2<f32>(0.2 + 0.6 * r1, 0.2 + 0.6 * r2);
    let d = length(fract(p) - center);
    let twinkle = 0.55 + 0.45 * sin(time * (0.4 + r2 * 0.8) + r1 * 6.2831);
    return on * twinkle * (1.0 - smoothstep(0.0, radius, d));
}

fn weather_dim() -> f32 {
    return 0.76;
}

fn weather_light(fc: vec2<f32>, res: vec2<f32>, time: f32) -> vec3<f32> {
    let uv = fc / res.y;
    let dust = dust_layer(uv, time, 14.0, 0.006, 0.08, 3.0) * 0.30
        + dust_layer(uv, time, 7.0, 0.010, 0.14, 11.0) * 0.40
        + dust_layer(uv, time, 3.5, 0.014, 0.22, 19.0) * 0.30;
    return vec3<f32>(1.0, 0.88, 0.66) * dust;
}
