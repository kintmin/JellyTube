// 유리에 맺힌 물방울. 방울마다 사각형 하나를 그리고, 그 안에서 방울 모양과 렌즈를 계산한다.
// 방울 안은 뒤의 배경을 거꾸로 비추고, 그 아래 글씨가 흐리게 비치도록 반투명으로 덮는다.
// 출력은 premultiplied 다.

struct DropOut {
    @builtin(position) pos: vec4<f32>,
    // 방울 가운데에서의 거리. 가로는 반지름, 세로는 늘어난 반지름으로 나눈 값이다.
    @location(0) local: vec2<f32>,
    @location(1) radius_px: f32,
};

// 사각형이 방울보다 조금 커야 가장자리가 잘리지 않는다.
const DROP_QUAD: f32 = 1.15;

// d 는 x, y(화면 너비를 1 로 둔 좌표, y 는 아래로), 반지름, 세로로 늘어난 배율이다.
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
    let px = d.xy * res.x + c * vec2<f32>(radius_px, radius_px * d.w);
    var out: DropOut;
    out.pos = vec4<f32>(px.x / res.x * 2.0 - 1.0, 1.0 - px.y / res.y * 2.0, 0.0, 1.0);
    out.local = c;
    out.radius_px = radius_px;
    return out;
}

@fragment
fn fs_drop(in: DropOut) -> @location(0) vec4<f32> {
    // 위는 좁고 아래는 둥근 물방울. 무게가 아래로 쏠린다.
    let width = mix(0.6, 1.0, smoothstep(-1.0, 0.3, in.local.y));
    let n = vec2<f32>(in.local.x / width, in.local.y);
    let d = length(n);
    let mask = 1.0 - smoothstep(0.85, 1.0, d);
    if (mask <= 0.0) {
        discard;
    }
    // 렌즈라 가운데에서 먼 쪽일수록 반대편을 비춘다. 가장자리는 빛이 꺾여 어둡다.
    var col = background(in.pos.xy - n * in.radius_px * 1.6) * mix(1.1, 0.35, smoothstep(0.5, 1.0, d));
    let highlight = 1.0 - smoothstep(0.0, 0.25, length(n - vec2<f32>(-0.3, -0.45)));
    col = col + vec3<f32>(highlight * 0.5);
    let a = mask * 0.85;
    return vec4<f32>(col * a, a);
}
