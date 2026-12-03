package com.kintmin.jellytube.poc

// SkSL 과 AGSL 이 같은 소스를 쓴다. 진입점 시그니처가 같은 부분집합만 쓴다.
internal const val RAIN_SHADER = """
uniform float2 iResolution;
uniform float iTime;
uniform float2 coverSize;
uniform shader cover;

float hash11(float n) {
    return fract(sin(n * 127.1) * 43758.5453);
}

float rainLayer(float2 fc, float cols, float speed, float len, float seed) {
    float2 p = float2(fc.x + fc.y * 0.18, fc.y);
    float colW = iResolution.x / cols;
    float cx = p.x / colW;
    float id = floor(cx);
    float lx = (cx - id - 0.5) * colW;
    float r = hash11(id + seed);
    float r2 = hash11(id * 3.17 + seed + 11.0);
    float r3 = hash11(id * 7.31 + seed + 23.0);
    float dx = abs(lx - (r - 0.5) * colW * 0.6);
    float hLen = len * iResolution.y;
    float head = fract(iTime * speed * (0.7 + 0.6 * r2) + r3) * (iResolution.y + hLen);
    float d = head - fc.y;
    float tail = clamp(1.0 - d / hLen, 0.0, 1.0) * step(0.0, d);
    float w = 1.0 - smoothstep(0.3, 1.4, dx);
    float on = step(0.35, hash11(id * 5.7 + seed));
    return tail * w * on;
}

half4 main(float2 fc) {
    float s = max(iResolution.x / coverSize.x, iResolution.y / coverSize.y);
    float2 off = (iResolution - coverSize * s) * 0.5;
    half4 base = cover.eval((fc - off) / s);
    base.rgb *= 0.72;
    float rain = rainLayer(fc, 70.0, 0.55, 0.10, 1.0) * 0.35
        + rainLayer(fc, 45.0, 0.80, 0.14, 7.0) * 0.55
        + rainLayer(fc, 28.0, 1.10, 0.20, 13.0) * 0.80;
    half3 col = base.rgb + half3(0.70, 0.78, 0.95) * half(rain);
    return half4(col, 1.0);
}
"""
