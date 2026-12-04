// 겹친 표면 위에서 아래 화면을 어둡게(알파) 하거나 밝게(색) 한다. 출력은 premultiplied 다.
@fragment
fn fs_main(@builtin(position) pos: vec4<f32>) -> @location(0) vec4<f32> {
    let res = u.frame.xy;
    let fc = pos.xy;
    let time = u.frame.z;
    // 필름은 초당 12장처럼 끊어 바뀐다. 그레인까지 30fps 로 흐르면 노이즈로 보인다.
    let frame = floor(time * 12.0);

    var bright = 0.0;
    var dark = 0.0;

    let grain = hash21(floor(fc) + vec2<f32>(frame * 13.1, frame * 7.7)) - 0.5;
    bright = bright + max(grain, 0.0) * 0.10;
    dark = dark + max(-grain, 0.0) * 0.10;

    let q = (fc / res - 0.5) * vec2<f32>(res.x / res.y, 1.0);
    dark = dark + smoothstep(0.45, 1.05, length(q)) * 0.55;

    dark = dark + hash11(frame) * 0.05;

    // 세로 스크래치는 몇 장에 한 번, 한두 줄만 지나간다.
    for (var i = 0; i < 2; i = i + 1) {
        let seed = frame * 3.0 + f32(i) * 17.0;
        if (hash11(seed) > 0.6) {
            let x = hash11(seed + 5.0) * res.x;
            let line = 1.0 - smoothstep(0.0, 1.2, abs(fc.x - x));
            let fade = 0.5 + 0.5 * sin(fc.y * 0.02 + seed);
            if (hash11(seed + 9.0) > 0.5) {
                bright = bright + line * fade * 0.35;
            } else {
                dark = dark + line * fade * 0.35;
            }
        }
    }

    let a = clamp(dark, 0.0, 0.9);
    return vec4<f32>(vec3<f32>(min(bright, 1.0)), a);
}
