// 유리에 맺힌 물방울. 방울 안은 뒤의 배경을 거꾸로 비추는 렌즈이고, 그 아래 글씨가 흐리게 비치도록
// 반투명으로 덮는다. 출력은 premultiplied 다.

// 제자리에 맺혔다가 천천히 말라 사라지는 방울. xy 는 방울 가운데에서의 거리(칸 단위), z 는 반지름.
fn static_drop(uv: vec2<f32>, time: f32, scale: f32, seed: f32) -> vec3<f32> {
    let p = uv * scale;
    let id = floor(p);
    let r1 = hash21(id + seed);
    let r2 = hash21(id + seed + 7.0);
    let r3 = hash21(id + seed + 13.0);
    let life = fract(time * 0.04 + r3);
    let size = (0.12 + 0.18 * r1) * smoothstep(0.0, 0.15, life) * smoothstep(1.0, 0.7, life) * step(0.5, r2);
    let center = vec2<f32>(0.25 + 0.5 * r1, 0.25 + 0.5 * r2);
    return vec3<f32>(fract(p) - center, size);
}

// 세로 줄마다 하나씩 미끄러져 내려오는 방울.
fn sliding_drop(uv: vec2<f32>, time: f32, cols: f32, seed: f32) -> vec3<f32> {
    let x = uv.x * cols;
    let id = floor(x);
    let r1 = hash11(id + seed);
    let r2 = hash11(id * 3.7 + seed);
    let speed = 0.04 + 0.06 * r2;
    let height = u.frame.y / u.frame.x * cols;
    let head = fract(time * speed + r1) * (height + 2.0) - 1.0;
    let dx = fract(x) - 0.5 - 0.2 * sin(uv.y * 30.0 + r1 * 6.2831) * 0.3;
    let dy = (uv.y * cols - head) * 0.7;
    let size = 0.22 * step(0.55, r2);
    return vec3<f32>(dx, dy, size);
}

@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.frame.xy;
    let fc = pos.xy;
    let time = u.frame.z;
    let uv = fc / res.x;

    var best = static_drop(uv, time, 14.0, 1.0);
    let small = static_drop(uv, time, 26.0, 5.0);
    if (small.z > 0.0 && length(small.xy) / small.z < length(best.xy) / max(best.z, 0.0001)) {
        best = small;
    }
    let slide = sliding_drop(uv, time, 9.0, 3.0);
    if (slide.z > 0.0 && length(slide.xy) / slide.z < length(best.xy) / max(best.z, 0.0001)) {
        best = slide;
    }
    if (best.z <= 0.0) {
        return vec4<f32>(0.0, 0.0, 0.0, 0.0);
    }
    let d = length(best.xy) / best.z;
    let mask = 1.0 - smoothstep(0.85, 1.0, d);
    if (mask <= 0.0) {
        return vec4<f32>(0.0, 0.0, 0.0, 0.0);
    }
    // 렌즈라 가운데에서 먼 쪽일수록 반대편을 비춘다.
    let lens = -best.xy / best.z * res.x * 0.035;
    var col = background(fc + lens);
    col = col * mix(1.0, 0.55, smoothstep(0.55, 1.0, d));
    let highlight = 1.0 - smoothstep(0.0, 0.25, length(best.xy / best.z - vec2<f32>(-0.35, -0.4)));
    col = col + vec3<f32>(highlight * 0.6);
    let a = mask * 0.8;
    return vec4<f32>(col * a, a);
}
