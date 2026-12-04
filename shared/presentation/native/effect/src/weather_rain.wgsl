// 비는 거리에 따라 세 겹이다. 먼 비는 가늘고 많고 가장 옅으며, 가까운 비는 몇 줄뿐이지만 초점 밖이라 넓게
// 번진 반투명한 띠다. 한 겹으로 고르게 내리면 사진 위에 얹은 선처럼 보인다.

// 빗줄기 하나의 세기(0~1). width 는 반폭(px), presence 는 줄이 있는 칸의 비율이다.
fn rain_layer(
    fc: vec2<f32>,
    res: vec2<f32>,
    time: f32,
    cols: f32,
    speed: f32,
    len: f32,
    width: f32,
    presence: f32,
    seed: f32,
) -> f32 {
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
    let w_px = width * (0.7 + 0.6 * r4);
    let w = 1.0 - smoothstep(w_px * 0.2, w_px, dx);
    let on = step(1.0 - presence, hash11(id * 5.7 + seed));
    let brightness = 0.6 + 0.4 * hash11(id * 9.1 + seed + 41.0);
    return tail * w * on * brightness;
}

fn weather_dim() -> f32 {
    return 0.72;
}

fn weather_light(fc: vec2<f32>, res: vec2<f32>, time: f32) -> vec3<f32> {
    // 표지를 흐리는 동안에는 초점이 유리에 있어 빗줄기도 조금 더 번진다.
    let soft = 1.0 + u.extra.z * 80.0;
    let far = rain_layer(fc, res, time, 90.0, 0.9, 0.07, 0.9 * soft, 0.45, 1.0) * 0.16;
    let mid = rain_layer(fc, res, time, 45.0, 1.0, 0.14, 1.4 * soft, 0.35, 7.0) * 0.32;
    let near = rain_layer(fc, res, time, 9.0, 0.7, 0.55, 9.0 * soft, 0.3, 13.0) * 0.14;
    // 옅은 회백색에 주변 빛을 조금만 섞는다. 주변 빛을 그대로 받으면 어두운 실내에서 빗줄기가 얼룩처럼 어두워진다.
    let ambient_lod = log2(max(0.08 * res.y / cover_scale(), 1.0));
    let ambient = textureSampleLevel(cover_tex, cover_smp, cover_uv(fc), ambient_lod).rgb;
    let tint = mix(vec3<f32>(0.80, 0.84, 0.92), ambient * 1.4 + vec3<f32>(0.2, 0.2, 0.2), 0.2);
    return tint * (far + mid + near);
}
