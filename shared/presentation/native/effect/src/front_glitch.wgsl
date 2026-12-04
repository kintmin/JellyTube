// 깨진 띠 안을 밀리고 색이 갈라진 배경으로 덮는다. 띠 밖은 투명이다. 출력은 premultiplied 다.
@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.frame.xy;
    let fc = pos.xy;
    let g = u.glitch;
    let y = fc.y / res.y;
    if (g.w <= 0.0 || y < g.x || y > g.y) {
        return vec4<f32>(0.0, 0.0, 0.0, 0.0);
    }
    // 띠를 가는 조각으로 나눠 조각마다 조금씩 다르게 민다.
    let slice = floor(y * 60.0);
    let jitter = hash11(slice + floor(u.frame.z * 30.0)) * 2.0 - 1.0;
    let offset = vec2<f32>(g.z * res.x * (0.6 + 0.4 * jitter), 0.0);
    let split = vec2<f32>(4.0 * g.w, 0.0);
    let r = background(fc - offset + split).r;
    let gr = background(fc - offset).g;
    let b = background(fc - offset - split).b;
    let scan = 0.9 + 0.1 * sin(fc.y * 3.1416);
    return vec4<f32>(vec3<f32>(r, gr, b) * scan, 1.0);
}
