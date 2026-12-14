#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

uniform vec3  u_fogColor;
uniform vec3  u_skyZenithColor;
uniform vec3  u_horizonGlowColor;
uniform vec3  u_sunDir;
uniform vec3  u_sunColor;
uniform float u_dayFactor;
uniform float u_duskFactor;

varying vec3 v_worldDir;

float hashStars(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

void main() {
    vec3 dir = normalize(v_worldDir);
    float sunAlign = max(dot(dir, normalize(u_sunDir)), 0.0);

    // Dải mù chân trời ôm sát đường chân trời, đậm lên theo hướng mặt trời lặn/mọc
    float up = clamp(dir.z, 0.0, 1.0);
    float horizonBand = exp(-abs(dir.z) * 6.5);
    float skyCurve = pow(up, 0.55);

    // Chiều tà: cam rực phía mặt trời lặn loang mượt sang tím hồng trên đường chân trời & đỉnh trời
    vec3 horizonBase = mix(
        u_fogColor,
        u_horizonGlowColor,
        pow(sunAlign, 2.2) * (0.45 + 0.45 * u_duskFactor)
    );
    vec3 sky = mix(horizonBase, u_skyZenithColor, skyCurve);

    // Vệt ráng chiều / bình minh cam hồng quanh đường chân trời
    float twilightBand = horizonBand * u_duskFactor * (0.35 + 0.65 * pow(sunAlign, 1.4));
    sky = mix(sky, u_horizonGlowColor, clamp(twilightBand * 0.42, 0.0, 0.58));

    // Quầng sáng mặt trời / ánh trăng & đĩa sáng mềm
    float sunGlow = pow(sunAlign, 5.5) * (0.45 + 0.55 * horizonBand);
    sky += u_horizonGlowColor * sunGlow * (0.38 + 0.48 * u_duskFactor);

    float sunDisc = smoothstep(0.9978, 0.9994, sunAlign);
    sky += u_sunColor * sunDisc * (0.45 + 0.45 * u_dayFactor + 0.30 * u_duskFactor);

    // Sao nhẹ trên bầu trời cao vào ban đêm & chạng vạng muộn
    float nightWeight = clamp(1.0 - u_dayFactor * 1.6, 0.0, 1.0) * smoothstep(0.08, 0.42, dir.z);
    if (nightWeight > 0.01) {
        vec2 starCell = floor(dir.xy / max(dir.z + 0.35, 0.2) * 140.0);
        float rnd = hashStars(starCell);
        if (rnd > 0.9945) {
            float starBright = (rnd - 0.9945) / 0.0055;
            sky += vec3(0.75, 0.84, 1.00) * starBright * nightWeight * 0.85;
        }
    }

    gl_FragColor = vec4(sky, 1.0);
}
