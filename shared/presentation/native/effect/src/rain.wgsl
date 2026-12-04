const MAX_GLASS: u32 = 8u;

struct Uniforms {
    frame: vec4<f32>, // resolution.xy, time, glass count
    cover: vec4<f32>, // coverSize.xy, zoom, glass blur (fraction of height)
    view: vec4<f32>,  // center.xy (cover 0~1), shift.xy (fraction of screen)
    glass: array<vec4<f32>, 8>,  // x, y, w, h (fraction of screen)
    radius: array<vec4<f32>, 2>, // corner radius per glass (fraction of height)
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

fn rain_layer(fc: vec2<f32>, res: vec2<f32>, time: f32, cols: f32, speed: f32, len: f32, seed: f32) -> f32 {
    let p = vec2<f32>(fc.x + fc.y * 0.18, fc.y);
    let col_w = res.x / cols;
    let cx = p.x / col_w;
    let id = floor(cx);
    let lx = (cx - id - 0.5) * col_w;
    let r = hash11(id + seed);
    let r2 = hash11(id * 3.17 + seed + 11.0);
    let r3 = hash11(id * 7.31 + seed + 23.0);
    let dx = abs(lx - (r - 0.5) * col_w * 0.6);
    let h_len = len * res.y;
    let head = fract(time * speed * (0.7 + 0.6 * r2) + r3) * (res.y + h_len);
    let d = head - fc.y;
    let tail = clamp(1.0 - d / h_len, 0.0, 1.0) * step(0.0, d);
    let w = 1.0 - smoothstep(0.3, 1.4, dx);
    let on = step(0.35, hash11(id * 5.7 + seed));
    return tail * w * on;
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

@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.frame.xy;
    let time = u.frame.z;
    let cs = u.cover.xy;
    let fc = pos.xy;

    // 표지는 비율을 지킨 채 화면을 꽉 채우고, 그 위에 확대와 가운데 점을 얹는다.
    let s = max(res.x / cs.x, res.y / cs.y) * u.cover.z;
    let screen = fc - res * (0.5 + u.view.zw);
    let uv = (screen / s + u.view.xy * cs) / cs;
    let base = textureSampleLevel(cover_tex, cover_smp, uv, 0.0).rgb;

    let rain = rain_layer(fc, res, time, 70.0, 0.55, 0.10, 1.0) * 0.35
        + rain_layer(fc, res, time, 45.0, 0.80, 0.14, 7.0) * 0.55
        + rain_layer(fc, res, time, 28.0, 1.10, 0.20, 13.0) * 0.80;
    let rain_col = vec3<f32>(0.70, 0.78, 0.95) * rain;
    let clear = base * 0.72 + rain_col;

    // 유리 판 아래는 표지의 작은 mip 을 읽어 흐리고, 비는 약하게만 비친다.
    let m = glass_mask(fc, res);
    if (m <= 0.0) {
        return vec4<f32>(clear, 1.0);
    }
    let blur_texels = u.cover.w * res.y / s;
    let lod = log2(max(blur_texels, 1.0));
    let blurred = textureSampleLevel(cover_tex, cover_smp, uv, lod).rgb;
    let frosted = blurred * 0.62 + vec3<f32>(0.06, 0.06, 0.06) + rain_col * 0.25;
    return vec4<f32>(mix(clear, frosted, m), 1.0);
}
