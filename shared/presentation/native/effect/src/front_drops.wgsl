// 유리에 맺힌 물방울. 추적추적 내리는 비처럼 방울이 하나씩 닿아 맺히고, 가끔 하나가 흘러내리며
// 지나간 자리를 쓸어 간다. 방울 안은 뒤의 배경을 거꾸로 비추는 렌즈이고, 그 아래 글씨가 흐리게
// 비치도록 반투명으로 덮는다. 출력은 premultiplied 다.

const SLIDE_COLS: f32 = 9.0;
const SLIDE_SEED: f32 = 3.0;
const TRAIL_LENGTH: f32 = 4.0;

// 흘러내리는 방울이 지나는 줄. x 는 줄 가운데에서의 거리, y 는 방울 머리에서 위로 잰 거리(줄 단위),
// z 는 이 줄에 방울이 있으면 1, w 는 머리가 이 자리를 지나간 뒤 흐른 시간(초)이다.
// 방울은 멈칫했다가 미끄러지기를 되풀이하며 좌우로 조금씩 휜다.
fn slide_track(uv: vec2<f32>, time: f32) -> vec4<f32> {
    let x = uv.x * SLIDE_COLS;
    let id = floor(x);
    let r1 = hash11(id + SLIDE_SEED);
    let r2 = hash11(id * 3.7 + SLIDE_SEED);
    let span = u.frame.y / u.frame.x * SLIDE_COLS + TRAIL_LENGTH + 2.0;
    let rate = 0.25 + 0.2 * r2;
    let step_time = time * rate + r1 * 10.0;
    let moved = floor(step_time) + pow(fract(step_time), 4.0);
    let head = fract(moved * 0.12 + r1) * span - 1.0;
    let y = uv.y * SLIDE_COLS;
    let wobble = 0.08 * sin(y * 2.3 + r1 * 6.2831) + 0.04 * sin(y * 5.1 + r2 * 6.2831);
    // 멈칫거림을 고르게 펴면 초당 0.12 * span * rate 줄을 내려온다.
    let speed = 0.12 * span * rate;
    let behind = head - y;
    let since_pass = select(behind + span, behind, behind >= 0.0) / speed;
    return vec4<f32>(fract(x) - 0.5 - wobble, behind, step(0.8, r2), since_pass);
}

// 흘러내리는 방울이 [age] 초 전에 맺힌 이 자리를 그 뒤에 쓸고 지나갔는지.
fn washed(at: vec2<f32>, age: f32, time: f32) -> bool {
    let t = slide_track(at, time);
    return t.z > 0.0 && abs(t.x) < 0.3 && t.w < age;
}

// 아래가 볼록한 물방울 모양까지의 거리. 1 이 가장자리다.
fn teardrop(offset: vec2<f32>, radius: f32) -> f32 {
    let bulge = 1.0 + 0.25 * clamp(offset.y / radius, -1.0, 1.0);
    return length(vec2<f32>(offset.x, offset.y * 0.85)) / (radius * bulge);
}

// 칸마다 제 주기 안의 어느 순간 방울 하나가 닿아 맺힌다. 크기는 줄지 않고, 쓸려 가거나 주기가 끝나면
// 사라진다. xy 는 방울 가운데에서의 거리(칸 단위), z 는 반지름이고 없으면 0 이다.
fn landed_drop(uv: vec2<f32>, time: f32, scale: f32, seed: f32, density: f32, size: vec2<f32>) -> vec3<f32> {
    let p = uv * scale;
    let id = floor(p);
    let period = 30.0 + 40.0 * hash21(id + seed + 41.0);
    let shifted = time + hash21(id + seed + 53.0) * period;
    let cell = id + seed + floor(shifted / period) * 17.0;
    let age = fract(shifted / period) * period - period * hash21(cell + 3.0);
    let center = vec2<f32>(0.25 + 0.5 * hash21(cell), 0.25 + 0.5 * hash21(cell + 7.0));
    if (hash21(cell + 29.0) > density || age < 0.0 || washed((id + center) / scale, age, time)) {
        return vec3<f32>(0.0, 0.0, 0.0);
    }
    return vec3<f32>(fract(p) - center, size.x + size.y * hash21(cell + 13.0));
}

@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.frame.xy;
    let fc = pos.xy;
    let time = u.frame.z;
    let uv = fc / res.x;

    // 맺힌 방울과 흘러내리는 방울 중 가장 안쪽에 든 것을 고른다.
    var best = landed_drop(uv, time, 11.0, 1.0, 0.18, vec2<f32>(0.12, 0.18));
    var best_d = select(9.0, teardrop(best.xy, best.z), best.z > 0.0);
    let small = landed_drop(uv, time, 24.0, 5.0, 0.15, vec2<f32>(0.1, 0.15));
    let small_d = select(9.0, teardrop(small.xy, small.z), small.z > 0.0);
    if (small_d < best_d) {
        best = small;
        best_d = small_d;
    }
    let track = slide_track(uv, time);
    let slide_d = select(9.0, teardrop(vec2<f32>(track.x, -track.y), 0.2), track.z > 0.0);
    if (slide_d < best_d) {
        best = vec3<f32>(track.x, -track.y, 0.2);
        best_d = slide_d;
    }

    var col = vec3<f32>(0.0, 0.0, 0.0);
    var a = 0.0;
    let mask = 1.0 - smoothstep(0.85, 1.0, best_d);
    if (mask > 0.0) {
        // 렌즈라 가운데에서 먼 쪽일수록 반대편을 비춘다. 가장자리는 빛이 꺾여 어둡다.
        let n = best.xy / best.z;
        col = background(fc - n * res.x * 0.035) * mix(1.1, 0.35, smoothstep(0.5, 1.0, best_d));
        let highlight = 1.0 - smoothstep(0.0, 0.22, length(n - vec2<f32>(-0.3, -0.4)));
        col = col + vec3<f32>(highlight * 0.55);
        a = mask * 0.85;
    }

    // 방울이 지나간 위쪽에 남은 구슬 사슬. 머리에서 멀수록 말라 작아진다.
    if (a <= 0.0 && track.z > 0.0 && track.y > 0.0 && track.y < TRAIL_LENGTH) {
        let fade = 1.0 - track.y / TRAIL_LENGTH;
        let spacing = 0.28;
        let bead_on = step(0.3, hash11(floor(track.y / spacing) * 1.7 + floor(uv.x * SLIDE_COLS) * 31.0));
        let bead = vec2<f32>(track.x, fract(track.y / spacing) * spacing - spacing * 0.5);
        let bead_r = max(0.055 * fade, 0.0001);
        let bead_d = length(bead) / bead_r;
        let bead_mask = (1.0 - smoothstep(0.7, 1.0, bead_d)) * bead_on;
        if (bead_mask > 0.0) {
            col = background(fc - bead / bead_r * res.x * 0.01) * mix(1.1, 0.4, smoothstep(0.4, 1.0, bead_d));
            a = bead_mask * 0.8;
        }
    }

    // 아주 작은 방울도 같은 규칙으로 하나씩 닿고 쓸려 간다.
    if (a <= 0.0) {
        let mist = landed_drop(uv, time, 120.0, 61.0, 0.06, vec2<f32>(0.18, 0.1));
        if (mist.z > 0.0) {
            let m = 1.0 - smoothstep(0.6, 1.0, length(mist.xy) / mist.z);
            col = background(fc + vec2<f32>(0.0, 2.0)) * 0.6 + vec3<f32>(0.12, 0.12, 0.12);
            a = m * 0.55;
        }
    }

    return vec4<f32>(col * a, a);
}
