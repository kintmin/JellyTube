struct Uniforms {
    a: vec4<f32>, // resolution.xy, time, unused
    b: vec4<f32>, // coverSize.xy, unused, unused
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

@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.a.xy;
    let time = u.a.z;
    let cs = u.b.xy;
    let fc = pos.xy;
    let s = max(res.x / cs.x, res.y / cs.y);
    let off = (res - cs * s) * 0.5;
    let uv = ((fc - off) / s) / cs;
    let base = textureSampleLevel(cover_tex, cover_smp, uv, 0.0);
    let rain = rain_layer(fc, res, time, 70.0, 0.55, 0.10, 1.0) * 0.35
        + rain_layer(fc, res, time, 45.0, 0.80, 0.14, 7.0) * 0.55
        + rain_layer(fc, res, time, 28.0, 1.10, 0.20, 13.0) * 0.80;
    let col = base.rgb * 0.72 + vec3<f32>(0.70, 0.78, 0.95) * rain;
    return vec4<f32>(col, 1.0);
}
