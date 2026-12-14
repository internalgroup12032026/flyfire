#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

varying vec2 v_uv;
varying vec4 v_color;

void main() {
    float across = abs(v_uv.x - 0.5) * 2.0; // 0 ở trục giữa -> 1 ở 2 mép
    float along = clamp(v_uv.y, 0.0, 1.0);  // 0 ở đuôi -> 1 ở đầu sao băng

    // Lõi mảnh sắc nét + quầng sáng dọc theo vệt dài
    float core = exp(-across * across * 26.0);
    float glow = exp(-across * across * 4.5);

    // Đuôi thon mờ dần từ đầu xuống cuối vệt
    float tailCurve = pow(along, 1.85) * smoothstep(1.0, 0.90, along * 0.98);
    float headSpark = smoothstep(0.84, 0.99, along) * exp(-across * across * 10.0);

    float intensity = (core * 1.15 + glow * 0.42) * tailCurve + headSpark * 0.95;
    vec3 finalRgb = mix(v_color.rgb, vec3(1.0, 0.99, 0.96), clamp(core * along + headSpark, 0.0, 1.0));

    gl_FragColor = vec4(finalRgb * intensity, v_color.a * intensity);
}
