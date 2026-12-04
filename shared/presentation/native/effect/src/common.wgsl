struct Uniforms {
    frame: vec4<f32>,  // resolution.xy, time, glass count
    cover: vec4<f32>,  // coverSize.xy, zoom, glass blur (fraction of height)
    view: vec4<f32>,   // center.xy (cover 0~1), shift.xy (fraction of screen)
    glitch: vec4<f32>, // block top, block bottom (fraction of height), shift (fraction of width), strength (0 = off)
    extra: vec4<f32>,  // glitch block left, right (fraction of width), cover blur (fraction of height), unused
    glass: array<vec4<f32>, MAX_GLASS>,       // x, y, w, h (fraction of screen)
    radius: array<vec4<f32>, MAX_GLASS / 4u>, // corner radius per glass (fraction of height)
};

@group(0) @binding(0) var<uniform> u: Uniforms;
@group(0) @binding(1) var cover_tex: texture_2d<f32>;
@group(0) @binding(2) var cover_smp: sampler;

@vertex
fn vs_main(@builtin(vertex_index) i: u32) -> @builtin(position) vec4<f32> {
    var p = array<vec2<f32>, 3>(
        vec2<f32>(-1.0, -1.0),
        vec2<f32>(3.0, -1.0),
        vec2<f32>(-1.0, 3.0),
    );
    return vec4<f32>(p[i], 0.0, 1.0);
}

fn hash11(n: f32) -> f32 {
    return fract(sin(n * 127.1) * 43758.5453);
}

fn hash21(p: vec2<f32>) -> f32 {
    return fract(sin(dot(p, vec2<f32>(127.1, 311.7))) * 43758.5453);
}

// 표지는 비율을 지킨 채 화면을 꽉 채우고, 그 위에 확대와 가운데 점을 얹는다.
fn cover_scale() -> f32 {
    let res = u.frame.xy;
    let cs = u.cover.xy;
    return max(res.x / cs.x, res.y / cs.y) * u.cover.z;
}

fn cover_uv(fc: vec2<f32>) -> vec2<f32> {
    let res = u.frame.xy;
    let cs = u.cover.xy;
    let screen = fc - res * (0.5 + u.view.zw);
    return (screen / cover_scale() + u.view.xy * cs) / cs;
}

// 표지에 날씨를 얹은 것. 글씨 앞의 층도 같은 공식으로 다시 계산해 뒤 층과 어긋나지 않게 한다.
fn background(fc: vec2<f32>) -> vec3<f32> {
    let base = textureSampleLevel(cover_tex, cover_smp, cover_uv(fc), 0.0).rgb;
    return base * weather_dim() + weather_light(fc, u.frame.xy, u.frame.z);
}

// 둥근 사각형 안이면 1, 밖이면 0. 가장자리 1px 은 부드럽게 넘어간다.
fn glass_mask(fc: vec2<f32>, res: vec2<f32>) -> f32 {
    var m = 0.0;
    let count = u32(u.frame.w);
    for (var i = 0u; i < MAX_GLASS; i = i + 1u) {
        if (i >= count) {
            break;
        }
        let g = u.glass[i];
        let half = g.zw * res * 0.5;
        let center = g.xy * res + half;
        let r = min(u.radius[i / 4u][i % 4u] * res.y, min(half.x, half.y));
        let q = abs(fc - center) - half + vec2<f32>(r, r);
        let dist = length(max(q, vec2<f32>(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - r;
        m = max(m, clamp(0.5 - dist, 0.0, 1.0));
    }
    return m;
}
