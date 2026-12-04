// 유리에 맺힌 물방울. 방울마다 사각형 하나를 그리고, 그 안에서 방울 모양과 렌즈를 계산한다.
// 방울 안은 뒤의 배경을 거꾸로 비추고, 그 아래 글씨가 흐리게 비치도록 반투명으로 덮는다.
// 출력은 premultiplied 다.

struct DropOut {
    @builtin(position) pos: vec4<f32>,
    // 방울 가운데에서의 거리. 가로는 반지름, 세로는 늘어난 반지름으로 나눈 값이다.
    @location(0) local: vec2<f32>,
    @location(1) radius_px: f32,
    // 0 은 방울, 1 은 흘러내린 자리의 물막 토막, 2 는 둥근 물보라다.
    @location(2) kind: f32,
    // 방울마다 다른 값. 윤곽을 제각각 찌그러뜨린다.
    @location(3) seed: f32,
    // 0 은 가만히 있는 둥근 방울, 1 은 빠르게 미끄러지는 긴 물방울이다.
    @location(4) elongation: f32,
};

// 사각형이 방울보다 조금 커야 가장자리가 잘리지 않는다.
const DROP_QUAD: f32 = 1.15;

// d 는 x, y(화면 너비를 1 로 둔 좌표, y 는 아래로), 반지름, 세로로 늘어난 배율이다. 배율이 음수면 물막,
// 1 이면 물보라다.
@vertex
fn vs_drop(@builtin(vertex_index) i: u32, @location(0) d: vec4<f32>) -> DropOut {
    var corners = array<vec2<f32>, 4>(
        vec2<f32>(-1.0, -1.0),
        vec2<f32>(1.0, -1.0),
        vec2<f32>(-1.0, 1.0),
        vec2<f32>(1.0, 1.0),
    );
    let c = corners[i] * DROP_QUAD;
    let res = u.frame.xy;
    let radius_px = d.z * res.x;
    let px = d.xy * res.x + c * vec2<f32>(radius_px, radius_px * abs(d.w));
    var out: DropOut;
    out.pos = vec4<f32>(px.x / res.x * 2.0 - 1.0, 1.0 - px.y / res.y * 2.0, 0.0, 1.0);
    out.local = c;
    out.radius_px = radius_px;
    out.kind = select(select(0.0, 2.0, d.w <= 1.0), 1.0, d.w < 0.0);
    out.seed = fract(sin(dot(d.xy, vec2<f32>(91.7, 37.3))) * 43758.5453);
    out.elongation = clamp((d.w - 1.05) / 0.8, 0.0, 1.0);
    return out;
}

@fragment
fn fs_drop(in: DropOut) -> @location(0) vec4<f32> {
    if (in.kind > 1.5) {
        // 물보라와 흘러내린 자리의 구슬은 하이라이트 없는 작은 점이다. 방울처럼 그리면 방울을 복제한 것처럼 보인다.
        // 몇 px 짜리 점이 어두운 곳을 비추거나 테두리가 어두우면 물이 아니라 먼지로 보이므로, 그 자리의 배경과
        // 섞어 살짝 밝게만 한다.
        let d = length(in.local);
        let mask = 1.0 - smoothstep(0.6, 1.0, d);
        if (mask <= 0.0) {
            discard;
        }
        let lens = background(in.pos.xy - in.local * in.radius_px * 1.5);
        let col = mix(lens, background(in.pos.xy), 0.5) * mix(1.15, 0.95, smoothstep(0.3, 1.0, d));
        let a = mask * 0.55;
        return vec4<f32>(col * a, a);
    }
    if (in.kind > 0.5) {
        // 물막은 위아래로 고른 가는 줄이고, 양 끝만 부드럽게 끊긴다.
        let mask = (1.0 - smoothstep(0.6, 1.0, abs(in.local.x))) * (1.0 - smoothstep(0.85, 1.15, abs(in.local.y)));
        if (mask <= 0.0) {
            discard;
        }
        let col = background(in.pos.xy - vec2<f32>(in.local.x * in.radius_px * 2.0, 0.0)) * 0.9
            + vec3<f32>(0.06, 0.06, 0.06);
        let a = mask * 0.6;
        return vec4<f32>(col * a, a);
    }
    // 가만히 있는 방울은 둥글되 윤곽이 제각각 조금씩 찌그러져 있다. 미끄러지는 방울만 위가 좁아져 물방울
    // 모양이 된다. 모두 같은 물방울 모양이면 유리에 맺힌 물이 아니라 붙여 놓은 그림처럼 보인다.
    let width = mix(1.0, mix(0.55, 1.0, smoothstep(-1.0, 0.3, in.local.y)), in.elongation);
    let n = vec2<f32>(in.local.x / width, in.local.y);
    let angle = atan2(n.y, n.x);
    let wobble = 1.0 + 0.07 * sin(angle * 3.0 + in.seed * 6.2831) + 0.04 * sin(angle * 5.0 + in.seed * 17.0);
    let d = length(n) / wobble;
    let mask = 1.0 - smoothstep(0.82, 1.0, d);
    if (mask <= 0.0) {
        discard;
    }
    // 렌즈라 뒤의 배경을 뒤집고 키워 비춘다. 빛이 꺾이는 아래쪽 가장자리만 어둡고, 위쪽에 작은 반사가 맺힌다.
    // 작은 방울은 가장자리가 면적의 대부분이라, 가장자리를 넓고 진하게 어둡히면 방울 전체가 흙탕물 얼룩처럼 보인다.
    var col = mix(background(in.pos.xy - n * in.radius_px * 2.2), background(in.pos.xy), 0.2) * 1.1 + vec3<f32>(0.03);
    let rim = smoothstep(0.75, 1.0, d) * (0.15 + 0.2 * smoothstep(-0.5, 0.8, n.y));
    col = col * (1.0 - rim);
    let highlight = 1.0 - smoothstep(0.0, 0.2, length(n - vec2<f32>(-0.25, -0.45)));
    col = col + vec3<f32>(highlight * 0.35 * smoothstep(3.0, 8.0, in.radius_px));
    let a = mask * 0.85;
    return vec4<f32>(col * a, a);
}
