// 깨진 덩어리 안을 밀리고 색이 갈라진 배경으로 덮는다. 덩어리 밖은 투명이다. 출력은 premultiplied 다.
@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.frame.xy;
    let fc = pos.xy;
    let g = u.glitch;
    let x = fc.x / res.x;
    let y = fc.y / res.y;
    if (g.w <= 0.0 || y < g.x || y > g.y) {
        return vec4<f32>(0.0, 0.0, 0.0, 0.0);
    }
    // 덩어리를 가는 줄로 나눠 줄마다 양 끝과 밀림을 따로 흔든다. 반듯한 사각형이면 깨진 것이 아니라 붙인 것처럼 보인다.
    let frame = floor(u.frame.z * 30.0);
    let row = floor((y - g.x) / max(g.y - g.x, 0.001) * 7.0);
    let r1 = hash11(row * 7.13 + frame);
    let r2 = hash11(row * 3.71 + frame + 11.0);
    let r3 = hash11(row * 5.17 + frame + 23.0);
    let width = u.glitch_x.y - u.glitch_x.x;
    let left = u.glitch_x.x + (r1 - 0.5) * width * 0.6;
    let right = u.glitch_x.y + (r2 - 0.5) * width * 0.6;
    if (x < left || x > right || r3 < 0.15) {
        return vec4<f32>(0.0, 0.0, 0.0, 0.0);
    }
    let offset = vec2<f32>(g.z * res.x * (0.4 + 1.2 * r3), 0.0);
    let split = vec2<f32>(4.0 * g.w, 0.0);
    let r = background(fc - offset + split).r;
    let gr = background(fc - offset).g;
    let b = background(fc - offset - split).b;
    let scan = 0.9 + 0.1 * sin(fc.y * 3.1416);
    return vec4<f32>(vec3<f32>(r, gr, b) * scan, 1.0);
}
