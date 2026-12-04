// 화면 높이를 1 로 둔 좌표에서 칸마다 눈송이 하나. 칸은 시간에 따라 아래로 흐르고 송이는 옆으로 흔들린다.
fn snow_layer(uv: vec2<f32>, time: f32, scale: f32, speed: f32, radius: f32, seed: f32) -> f32 {
    var p = uv * scale;
    p.y = p.y - time * speed * scale;
    let id = floor(p);
    let r1 = hash21(id + seed);
    let r2 = hash21(id + seed + 17.0);
    let on = step(0.45, hash21(id + seed + 31.0));
    let sway = 0.15 * sin(time * (0.5 + r2) + r1 * 6.2831);
    let center = vec2<f32>(0.2 + 0.6 * r1 + sway, 0.2 + 0.6 * r2);
    let d = length(fract(p) - center);
    return on * (1.0 - smoothstep(radius * 0.35, radius, d));
}

fn weather_dim() -> f32 {
    return 0.78;
}

fn weather_light(fc: vec2<f32>, res: vec2<f32>, time: f32) -> vec3<f32> {
    let uv = fc / res.y;
    let snow = snow_layer(uv, time, 22.0, 0.035, 0.10, 1.0) * 0.45
        + snow_layer(uv, time, 12.0, 0.055, 0.12, 7.0) * 0.70
        + snow_layer(uv, time, 6.0, 0.08, 0.13, 13.0) * 0.90;
    return vec3<f32>(0.95, 0.97, 1.0) * snow;
}
