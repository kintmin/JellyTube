// 눈은 가볍다. 줄마다 내려오는 속도가 다르고, 내려오다 잠깐 늦춰지며 떠 있고, 송이마다 다른 박자로 나풀거리며,
// 바람에 밀린다. 가까운 송이일수록 크고 부드럽게 번지며 바람에 더 밀린다. 모두 같은 속도로 곧게 내려오면
// 눈이 아니라 흰 점이 흘러가는 것처럼 보인다.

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
    let fall = time * speed * scale * (0.55 + 0.9 * rc) + 0.25 * sin(time * (0.5 + rc) + rc * 6.2831);
    p.y = p.y - fall;
    let id = floor(p);
    let r1 = hash21(id + seed);
    let r2 = hash21(id + seed + 17.0);
    let on = step(1.0 - presence, hash21(id + seed + 31.0));
    // 느린 흔들림과 빠른 떨림을 겹쳐 송이마다 다른 박자로 나풀거린다.
    let flutter = 0.14 * sin(time * (0.7 + 1.1 * r2) + r1 * 6.2831) + 0.05 * sin(time * (2.3 + r1) + r2 * 6.2831);
    let center = vec2<f32>(0.5 + (r1 - 0.5) * 0.2 + flutter, 0.3 + 0.4 * r2);
    let size = radius * (0.6 + 0.8 * hash21(id + seed + 47.0));
    let d = length(fract(p) - center);
    let flake = 1.0 - smoothstep(size * (1.0 - softness), size, d);
    // 송이가 돌며 빛을 받는 면이 바뀐다.
    let twinkle = 0.75 + 0.25 * sin(time * (1.2 + 1.8 * r1) + r2 * 6.2831);
    return on * flake * twinkle;
}

fn weather_dim() -> f32 {
    return 0.8;
}

fn weather_light(fc: vec2<f32>, res: vec2<f32>, time: f32) -> vec3<f32> {
    let uv = fc / res.y;
    let far = snow_layer(uv, time, 28.0, 0.022, 0.09, 0.5, 0.22, 0.4, 1.0) * 0.35;
    let mid = snow_layer(uv, time, 15.0, 0.032, 0.11, 0.6, 0.2, 0.7, 7.0) * 0.6;
    let near = snow_layer(uv, time, 7.0, 0.05, 0.12, 0.8, 0.16, 1.0, 13.0) * 0.6;
    // 초점 밖으로 크게 번진 몇 송이.
    let close = snow_layer(uv, time, 2.6, 0.08, 0.2, 1.0, 0.12, 1.5, 19.0) * 0.22;
    return vec3<f32>(0.95, 0.97, 1.0) * (far + mid + near + close);
}
