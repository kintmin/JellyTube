// 빗줄기는 스스로 빛나지 않고 주변의 빛을 받아 보인다. 불빛 앞을 지날 때만 그 색으로 반짝이고 어두운 곳에서는
// 거의 보이지 않는다. 한 색으로 칠하면 사진 위에 얹은 선처럼 보인다.

// 빗줄기 하나의 세기. soft 가 클수록 초점이 나가 굵고 흐려지며 그만큼 옅어진다.
fn rain_layer(fc: vec2<f32>, res: vec2<f32>, time: f32, cols: f32, speed: f32, len: f32, width: f32, soft: f32, seed: f32) -> f32 {
    let p = vec2<f32>(fc.x + fc.y * 0.18, fc.y);
    let col_w = res.x / cols;
    let cx = p.x / col_w;
    let id = floor(cx);
    let lx = (cx - id - 0.5) * col_w;
    let r = hash11(id + seed);
    let r2 = hash11(id * 3.17 + seed + 11.0);
    let r3 = hash11(id * 7.31 + seed + 23.0);
    let r4 = hash11(id * 2.13 + seed + 31.0);
    let dx = abs(lx - (r - 0.5) * col_w * 0.6);
    let h_len = len * res.y * (0.7 + 0.6 * r4);
    let head = fract(time * speed * (0.7 + 0.6 * r2) + r3) * (res.y + h_len);
    let d = head - fc.y;
    let tail = clamp(1.0 - d / h_len, 0.0, 1.0) * step(0.0, d);
    // 줄마다 굵기와 밝기가 다르다. 고르면 만화 속 비처럼 보인다.
    let w_px = width * (0.6 + 0.8 * r4) * soft;
    let w = 1.0 - smoothstep(w_px * 0.25, w_px, dx);
    let on = step(0.35, hash11(id * 5.7 + seed));
    let brightness = 0.5 + 0.5 * hash11(id * 9.1 + seed + 41.0);
    return tail * w * on * brightness / soft;
}

fn weather_dim() -> f32 {
    return 0.72;
}

fn weather_light(fc: vec2<f32>, res: vec2<f32>, time: f32) -> vec3<f32> {
    // 표지를 흐리는 동안에는 초점이 유리에 있으므로 바깥의 빗줄기도 초점 밖으로 번진다.
    let soft = 1.0 + u.extra.z * 400.0;
    let rain = rain_layer(fc, res, time, 70.0, 0.55, 0.10, 1.2, soft, 1.0) * 0.5
        + rain_layer(fc, res, time, 45.0, 0.80, 0.14, 1.6, soft, 7.0) * 0.6
        + rain_layer(fc, res, time, 22.0, 1.15, 0.22, 2.8, soft * 1.6, 13.0) * 0.55;
    // 주변 빛: 표지를 아주 크게 흐린 색. 밝은 쪽은 더 밝게 받아 불빛 근처에서만 반짝인다.
    let ambient_lod = log2(max(0.08 * res.y / cover_scale(), 1.0));
    let ambient = textureSampleLevel(cover_tex, cover_smp, cover_uv(fc), ambient_lod).rgb;
    let luma = dot(ambient, vec3<f32>(0.299, 0.587, 0.114));
    let lit = ambient * (0.35 + 1.4 * luma * luma) + vec3<f32>(0.04, 0.05, 0.07);
    return lit * rain * 1.3;
}
