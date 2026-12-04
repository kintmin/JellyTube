// 눈은 가볍다. 줄마다 내려오는 속도가 다르고, 내려오다 잠깐 늦춰지며 떠 있고, 송이마다 다른 박자로 나풀거리며,
// 바람에 밀린다. 가까운 송이일수록 크고 부드럽게 번지며 바람에 더 밀린다. 모두 같은 속도로 곧게 내려오면
// 눈이 아니라 흰 점이 흘러가는 것처럼 보인다.
//
// 송이에는 테두리가 없다. 가운데가 가장 밝고 바깥으로 갈수록 서서히 사라진다. 가운데를 꽉 채운 원판은 가장자리를
// 흐려도 테두리가 남아 눈이 아니라 붙여 놓은 원으로 보인다.

// 화면 높이를 1 로 둔 좌표에서 칸마다 많아야 한 송이다. 송이가 나풀거려도 칸 밖으로 나가지 않게 가운데 근처에 둔다.
// radius 는 칸 대비 크기(빛이 거의 사라지는 거리), depth 는 바람에 밀리는 정도다.
fn snow_layer(
    uv: vec2<f32>,
    time: f32,
    scale: f32,
    speed: f32,
    radius: f32,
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
    // 위아래로 살짝 길고, 빨리 떨어지는 송이일수록 조금 더 끌린다.
    let stretch = 1.15 + speed * rate * depth * 4.0;
    let q = (fract(p) - center) / vec2<f32>(size, size * stretch);
    let flake = exp(-dot(q, q) * 3.0);
    return on * flake * (0.7 + 0.3 * r1);
}

fn weather_dim() -> f32 {
    return 0.8;
}

fn weather_light(fc: vec2<f32>, res: vec2<f32>, time: f32) -> vec3<f32> {
    let uv = fc / res.y;
    // 아주 멀리 촘촘하게 깔린 작은 점.
    let dust = snow_layer(uv, time, 55.0, 0.016, 0.16, 0.25, 0.25, 3.0) * 0.28;
    let far = snow_layer(uv, time, 28.0, 0.022, 0.14, 0.22, 0.4, 1.0) * 0.35;
    let mid = snow_layer(uv, time, 15.0, 0.032, 0.15, 0.2, 0.7, 7.0) * 0.4;
    let near = snow_layer(uv, time, 7.0, 0.05, 0.16, 0.16, 1.0, 13.0) * 0.38;
    // 초점 밖으로 크게 번진 몇 송이.
    let close = snow_layer(uv, time, 2.6, 0.08, 0.2, 0.12, 1.5, 19.0) * 0.18;
    // 빛나는 흰색이 아니라 배경이 비치는 푸르스름한 회백색이다.
    return vec3<f32>(0.82, 0.86, 0.95) * (dust + far + mid + near + close);
}
