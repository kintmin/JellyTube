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
    let size = (0.12 + 0.18 * r1) * smoothstep(0.0, 0.15, life) * smoothstep(1.0, 0.7, life) * step(0.75, r2);
    let center = vec2<f32>(0.25 + 0.5 * r1, 0.25 + 0.5 * r2);
    return vec3<f32>(fract(p) - center, size);
}

// 흘러내리는 방울이 지나는 줄. x 는 줄 가운데에서의 거리, y 는 방울 머리에서 위로 잰 거리(줄 단위)다.
// 방울은 내려오며 좌우로 조금씩 휘고, 물줄기는 그 휜 자리를 그대로 남긴다.
fn slide_track(uv: vec2<f32>, time: f32, cols: f32, seed: f32) -> vec3<f32> {
    let x = uv.x * cols;
    let id = floor(x);
    let r1 = hash11(id + seed);
    let r2 = hash11(id * 3.7 + seed);
    let speed = 0.04 + 0.05 * r2;
    let height = u.frame.y / u.frame.x * cols;
    let head = fract(time * speed + r1) * (height + 6.0) - 1.0;
    let y = uv.y * cols;
    let wobble = 0.08 * sin(y * 2.3 + r1 * 6.2831) + 0.04 * sin(y * 5.1 + r2 * 6.2831);
    let on = step(0.7, r2);
    return vec3<f32>((fract(x) - 0.5 - wobble) * on + (1.0 - on) * 9.0, head - y, r1);
}

const TRAIL_LENGTH: f32 = 4.0;

@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.frame.xy;
    let fc = pos.xy;
    let time = u.frame.z;
    let uv = fc / res.x;

    // 맺힌 방울과 흘러내리는 방울 중 가장 안쪽에 든 것을 고른다.
    var best = static_drop(uv, time, 12.0, 1.0);
    let small = static_drop(uv, time, 22.0, 5.0);
    if (small.z > 0.0 && length(small.xy) / small.z < length(best.xy) / max(best.z, 0.0001)) {
        best = small;
    }
    let track = slide_track(uv, time, 9.0, 3.0);
    let slide = vec3<f32>(track.x, -track.y * 0.7, 0.2);
    if (length(slide.xy) / slide.z < length(best.xy) / max(best.z, 0.0001)) {
        best = slide;
    }

    var col = vec3<f32>(0.0, 0.0, 0.0);
    var a = 0.0;
    if (best.z > 0.0) {
        let d = length(best.xy) / best.z;
        let mask = 1.0 - smoothstep(0.85, 1.0, d);
        if (mask > 0.0) {
            // 렌즈라 가운데에서 먼 쪽일수록 반대편을 비춘다.
            let lens = -best.xy / best.z * res.x * 0.035;
            col = background(fc + lens) * mix(1.0, 0.55, smoothstep(0.55, 1.0, d));
            let highlight = 1.0 - smoothstep(0.0, 0.25, length(best.xy / best.z - vec2<f32>(-0.35, -0.4)));
            col = col + vec3<f32>(highlight * 0.6);
            a = mask * 0.8;
        }
    }

    // 방울이 지나간 위쪽에 가는 물줄기와 그 위에 남은 잔방울. 머리에서 멀수록 말라 옅어진다.
    if (a <= 0.0 && track.y > 0.0 && track.y < TRAIL_LENGTH) {
        let fade = 1.0 - track.y / TRAIL_LENGTH;
        let streak = (1.0 - smoothstep(0.015, 0.04, abs(track.x))) * fade;
        let bead_id = floor(track.y / 0.45);
        let bead_on = step(0.45, hash11(bead_id + track.z * 31.0));
        let bead = vec2<f32>(track.x, fract(track.y / 0.45) * 0.45 - 0.22);
        let bead_mask = (1.0 - smoothstep(0.04, 0.06, length(bead))) * bead_on * fade;
        let wet = max(streak * 0.45, bead_mask * 0.7);
        if (wet > 0.0) {
            let lens = vec2<f32>(-track.x * res.x * 0.08, 0.0);
            col = background(fc + lens) * 0.85 + vec3<f32>(0.08, 0.08, 0.08);
            a = wet;
        }
    }

    return vec4<f32>(col * a, a);
}
