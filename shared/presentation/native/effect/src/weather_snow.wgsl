// 눈은 가볍다. 줄마다 내려오는 속도가 다르고, 내려오다 잠깐 늦춰지며 떠 있고, 송이마다 다른 박자로 나풀거리며,
// 바람에 밀린다. 가까운 송이일수록 크고 부드럽게 번지며 바람에 더 밀린다. 모두 같은 속도로 곧게 내려오면
// 눈이 아니라 흰 점이 흘러가는 것처럼 보인다.
//
// 송이는 매끈한 원이 아니라 납작하고 들쭉날쭉한 조각이고, 뒤집히며 돌아 얇아졌다 넓어지며, 떨어지는 쪽으로
// 살짝 끌린다. 빛나는 원은 눈이 아니라 파티클로 읽힌다.

// 한 조각까지의 거리. 1 이 가장자리다. q 는 조각 가운데에서의 거리, seed 는 조각마다 다른 값이다.
fn flake_shape(q: vec2<f32>, size: f32, time: f32, smear: f32, seed: f32) -> f32 {
    // 떨어지는 쪽으로 끌린다.
    var p = vec2<f32>(q.x, q.y / (1.0 + smear));
    // 조각마다 기울어 있고, 납작한 조각이 뒤집히며 돌아 보이는 폭이 바뀐다.
    let tilt = seed * 6.2831 + time * (0.3 + 0.5 * fract(seed * 7.1)) * select(-1.0, 1.0, fract(seed * 3.3) > 0.5);
    let c = cos(tilt);
    let s = sin(tilt);
    p = vec2<f32>(c * p.x - s * p.y, s * p.x + c * p.y);
    let flip = 0.35 + 0.65 * abs(cos(time * (0.8 + 1.4 * fract(seed * 5.7)) + seed * 11.0));
    p = vec2<f32>(p.x / flip, p.y * (0.6 + 0.6 * fract(seed * 2.9)));
    // 가장자리가 들쭉날쭉하다.
    let angle = atan2(p.y, p.x);
    let ragged = 1.0 + 0.22 * sin(angle * 3.0 + seed * 19.0) + 0.12 * sin(angle * 5.0 + seed * 7.0);
    var d = length(p) / (size * ragged);
    // 어떤 송이는 두 조각이 엉겨 붙어 있다.
    if (fract(seed * 13.7) > 0.6) {
        let offset = vec2<f32>(size * 0.9, size * 0.3);
        d = min(d, length(p - offset) / (size * 0.7 * ragged));
    }
    return d;
}

// 화면 높이를 1 로 둔 좌표에서 칸마다 많아야 한 송이다. 송이가 나풀거려도 칸 밖으로 나가지 않게 가운데 근처에 둔다.
// radius 는 칸 대비 반지름, softness 는 가장자리가 번지는 몫(1 이면 가운데부터 번진다), depth 는 바람에 밀리는 정도다.
fn snow_layer(
    uv: vec2<f32>,
    time: f32,
    scale: f32,
    speed: f32,
    radius: f32,
    softness: f32,
    presence: f32,
    depth: f32,
    seed: f32,
) -> f32 {
    // 천천히 한쪽으로 흐르다 가끔 바람이 분다.
    let wind = (time * 0.012 + 0.05 * sin(time * 0.11 + seed) + 0.02 * sin(time * 0.37 + seed * 2.0)) * depth;
    var p = (uv + vec2<f32>(wind, 0.0)) * scale;
    // 줄마다 내려오는 속도가 다르고, 내려오다 잠깐 늦춰진다.
    let column = floor(p.x);
    let rc = hash11(column * 1.31 + seed);
    let rate = 0.55 + 0.9 * rc;
    let fall = time * speed * scale * rate + 0.25 * sin(time * (0.5 + rc) + rc * 6.2831);
    p.y = p.y - fall;
    let id = floor(p);
    let r1 = hash21(id + seed);
    let r2 = hash21(id + seed + 17.0);
    let on = step(1.0 - presence, hash21(id + seed + 31.0));
    // 느린 흔들림과 빠른 떨림을 겹쳐 송이마다 다른 박자로 나풀거린다.
    let flutter = 0.14 * sin(time * (0.7 + 1.1 * r2) + r1 * 6.2831) + 0.05 * sin(time * (2.3 + r1) + r2 * 6.2831);
    let center = vec2<f32>(0.5 + (r1 - 0.5) * 0.2 + flutter, 0.3 + 0.4 * r2);
    let size = radius * (0.6 + 0.8 * hash21(id + seed + 47.0));
    // 빨리 떨어지는 가까운 송이일수록 길게 끌린다.
    let smear = speed * rate * depth * 8.0;
    let d = flake_shape(fract(p) - center, size, time, smear, hash21(id + seed + 53.0));
    let flake = 1.0 - smoothstep(1.0 - softness, 1.0, d);
    return on * flake * (0.75 + 0.25 * r1);
}

fn weather_dim() -> f32 {
    return 0.8;
}

fn weather_light(fc: vec2<f32>, res: vec2<f32>, time: f32) -> vec3<f32> {
    let uv = fc / res.y;
    let far = snow_layer(uv, time, 28.0, 0.022, 0.09, 0.6, 0.22, 0.4, 1.0) * 0.3;
    let mid = snow_layer(uv, time, 15.0, 0.032, 0.11, 0.6, 0.2, 0.7, 7.0) * 0.45;
    let near = snow_layer(uv, time, 7.0, 0.05, 0.12, 0.7, 0.16, 1.0, 13.0) * 0.5;
    // 초점 밖으로 크게 번진 몇 송이.
    let close = snow_layer(uv, time, 2.6, 0.08, 0.18, 0.9, 0.12, 1.5, 19.0) * 0.22;
    // 빛나는 흰색이 아니라 반투명한 회백색이다.
    return vec3<f32>(0.88, 0.89, 0.9) * (far + mid + near + close);
}
