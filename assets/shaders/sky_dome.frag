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
uniform vec3  u_trueSunDir;
uniform vec3  u_moonDir;
uniform vec3  u_moonColor;
uniform float u_moonVisibility;
uniform float u_eclipseFactor;
uniform float u_dayFactor;
uniform float u_duskFactor;
uniform float u_twilightFlash;
uniform float u_time;

varying vec3 v_worldDir;

vec2 hash22(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec3 evalStarLayer(vec2 uv, float scale, float densityThreshold, float sizeScale, float horizonFade) {
    vec2 scaled = uv * scale;
    vec2 cell = floor(scaled);
    vec2 gv = fract(scaled) - 0.5;

    vec2 rnd = hash22(cell);
    float spawn = fract(rnd.x * 17.31 + rnd.y * 31.7);
    if (spawn < densityThreshold) {
        return vec3(0.0);
    }

    vec2 offset = (rnd - 0.5) * 0.62;
    float d = length(gv - offset);

    float mag = (spawn - densityThreshold) / (1.0 - densityThreshold);
    float radius = mix(0.035, 0.095, mag * mag) * sizeScale;
    float core = smoothstep(radius, 0.0, d);
    float halo = exp(-d * (16.0 / sizeScale)) * (0.28 + 0.45 * mag);

    float twinkle = 0.72 + 0.28 * sin(u_time * (1.8 + rnd.x * 3.6) + rnd.y * 6.28318);
    vec3 coolStar = vec3(0.74, 0.87, 1.00);
    vec3 warmStar = vec3(1.00, 0.89, 0.72);
    vec3 starTint = mix(coolStar, warmStar, rnd.y);

    return starTint * (core * 1.15 + halo) * twinkle * (0.45 + 0.65 * mag) * horizonFade;
}

void main() {
    vec3 dir = normalize(v_worldDir);
    vec3 lightSunDir = normalize(u_sunDir);
    vec3 sunDir = normalize(u_trueSunDir);
    vec3 moonDir = normalize(u_moonDir);

    float lightAlign = max(dot(dir, lightSunDir), 0.0);
    float sunAlign = max(dot(dir, sunDir), 0.0);
    float moonAlign = max(dot(dir, moonDir), 0.0);

    // 1. Nền bầu trời gradient & ráng chiều cam - tím hồng
    float up = clamp(dir.z, 0.0, 1.0);
    float horizonBand = exp(-abs(dir.z) * 6.5);
    float skyCurve = pow(up, 0.55);

    vec3 horizonBase = mix(
        u_fogColor,
        u_horizonGlowColor,
        pow(lightAlign, 2.2) * (0.45 + 0.45 * u_duskFactor)
    );
    vec3 sky = mix(horizonBase, u_skyZenithColor, skyCurve);

    float twilightBand = horizonBand * u_duskFactor * (0.35 + 0.65 * pow(lightAlign, 1.4));
    sky = mix(sky, u_horizonGlowColor, clamp(twilightBand * 0.42, 0.0, 0.58));

    // Quầng sáng mặt trời / mặt trăng tổng quát + lóa chói bất thường lúc Bình minh & Hoàng hôn
    float sunGlow = pow(lightAlign, 5.5) * (0.45 + 0.55 * horizonBand);
    sky += u_horizonGlowColor * sunGlow * (0.34 + 0.44 * u_duskFactor) * (1.0 - 0.35 * u_eclipseFactor);

    // Chói sáng bất thường & dải sáng vàng rộng chỉ xuất hiện ~3s đúng lúc vừa bình minh / hoàng hôn tàn rồi trở về bình thường
    float twilightRayStrength = clamp(u_twilightFlash, 0.0, 1.0) * (1.0 - u_eclipseFactor);
    if (twilightRayStrength > 0.005 && sunAlign > 0.15) {
        // Quầng lóa chói bất thường quanh Mặt Trời sát chân trời
        float overbrightCore = pow(sunAlign, 14.0) * 1.15 + pow(sunAlign, 3.5) * 0.55;
        vec3 glareColor = mix(vec3(1.00, 0.68, 0.28), vec3(1.00, 0.95, 0.80), pow(sunAlign, 8.0));
        sky += glareColor * overbrightCore * twilightRayStrength * (0.70 + 0.55 * horizonBand);

        // Các dải sáng rộng, mềm biên tỏa hướng tâm từ Mặt Trời qua màn sương chân trời
        vec3 upRef = vec3(0.0, 0.0, 1.0);
        vec3 sunRight = normalize(cross(upRef, sunDir) + vec3(0.0001, 0.0, 0.0));
        vec3 sunUp = normalize(cross(sunDir, sunRight));
        vec2 localDir = vec2(dot(dir, sunRight), dot(dir, sunUp));
        float angle = atan(localDir.y, localDir.x);

        float broadBandA = smoothstep(-0.15, 0.85, cos(angle * 4.0 + 0.6));
        float broadBandB = smoothstep(-0.10, 0.90, cos(angle * 6.0 - 1.3));
        float wideBands = (broadBandA * 0.58 + broadBandB * 0.42);
        float radialSpread = smoothstep(0.20, 0.92, sunAlign) * (1.0 - smoothstep(0.985, 0.999, sunAlign));
        float aboveGround = smoothstep(-0.04, 0.10, dir.z);

        vec3 lastGoldBeam = vec3(1.00, 0.78, 0.36);
        sky += lastGoldBeam * wideBands * radialSpread * aboveGround * twilightRayStrength * 0.48;
    }

    // 2. Mặt Trăng & Mặt Trời (độc lập, hỗ trợ nhật thực che đĩa & đêm không trăng)
    float horizonClip = smoothstep(-0.04, 0.04, dir.z);
    float moonCos = 0.99900;
    float sunCos = 0.99912;

    float moonDisc = smoothstep(moonCos - 0.00018, moonCos + 0.00012, moonAlign) * horizonClip;
    float sunDisc = smoothstep(sunCos - 0.00022, sunCos + 0.00012, sunAlign) * horizonClip;

    // Phần Mặt Trời không bị Mặt Trăng che
    float visibleSun = sunDisc * (1.0 - moonDisc);
    sky += u_sunColor * visibleSun * (0.75 + 0.45 * u_dayFactor + 0.30 * u_duskFactor);

    // Các lớp hào quang phát sáng quanh Mặt Trời: dày nhất giữa trưa, tắt dần lúc chiều, tắt hẳn khi hoàng hôn / tối
    float middayGlow = smoothstep(0.24, 0.84, sunDir.z)
                     * (1.0 - smoothstep(0.15, 0.52, u_duskFactor))
                     * smoothstep(0.30, 0.78, u_dayFactor)
                     * (1.0 - u_eclipseFactor);
    if (middayGlow > 0.005 && sunAlign > 0.45) {
        float thickness = mix(1.25, 0.72, middayGlow); // Giữa trưa số mũ thấp hơn -> các lớp phát sáng dày và rộng hơn
        float layer1 = pow(sunAlign, 380.0 * thickness) * 1.10; // Lõi hào quang trắng vàng sắc nét
        float layer2 = pow(sunAlign, 72.0 * thickness) * 0.65;  // Lớp phát sáng vàng ấm tầm trung
        float layer3 = pow(sunAlign, 18.0 * thickness) * 0.36;  // Lớp quầng khí quyển rộng ngoài cùng

        vec3 sunAura = vec3(1.00, 0.98, 0.90) * layer1
                     + vec3(1.00, 0.92, 0.70) * layer2
                     + vec3(1.00, 0.85, 0.56) * layer3;
        sky += sunAura * middayGlow * horizonClip;
    }

    // Vầng nhật hoa rực sáng quanh rìa Mặt Trăng khi xảy ra Nhật thực
    if (u_eclipseFactor > 0.01) {
        float coronaRing = exp(-abs(moonAlign - moonCos) * 950.0) * (1.0 - moonDisc * 0.92);
        float outerCorona = pow(moonAlign, 36.0) * 0.55;
        vec3 coronaColor = mix(vec3(1.00, 0.48, 0.20), vec3(1.00, 0.86, 0.64), coronaRing);
        sky += coronaColor * (coronaRing * 1.45 + outerCorona) * u_eclipseFactor * horizonClip;
    }

    // Hiển thị Mặt Trăng (khi mọc trên chân trời; đêm không trăng thì moonVisibility = 0)
    if (moonDisc > 0.001 || (u_moonVisibility > 0.01 && moonAlign > 0.985)) {
        // Bề mặt đĩa tối khi nhật thực, sáng bạc dịu khi ban đêm
        float phaseShade = clamp(0.45 - 0.55 * dot(moonDir, sunDir), 0.18, 1.0);
        float nightMoonStrength = clamp(1.0 - u_dayFactor * 0.72, 0.22, 1.0) * u_moonVisibility;
        vec3 litMoon = mix(sky, u_moonColor * (0.95 * phaseShade), 0.92 * nightMoonStrength);

        // Nếu đang nhật thực, mặt tối Mặt Trăng che đen đĩa Mặt Trời
        vec3 eclipseDarkMoon = vec3(0.02, 0.02, 0.06);
        vec3 finalMoon = mix(litMoon, eclipseDarkMoon, clamp(u_eclipseFactor * 1.25, 0.0, 1.0));
        sky = mix(sky, finalMoon, moonDisc * max(u_moonVisibility, u_eclipseFactor));
    }

    // Hào quang trăng đa lớp (alpha thấp, kích thước tăng dần -> chuyển mượt ra nền trời đêm, không cắt viền)
    float moonHaloVis = u_moonVisibility * (1.0 - u_dayFactor * 0.85) * (1.0 - u_eclipseFactor) * horizonClip;
    if (moonHaloVis > 0.005 && moonAlign > 0.55) {
        float haloMask = (1.0 - moonDisc * 0.82) * smoothstep(0.55, 0.75, moonAlign);
        float mLayer1 = pow(moonAlign, 420.0) * 0.16;  // Lớp sát rìa trăng (nhỏ, dịu)
        float mLayer2 = pow(moonAlign, 95.0)  * 0.085; // Lớp trung cận (rộng hơn, mờ hơn)
        float mLayer3 = pow(moonAlign, 26.0)  * 0.045; // Lớp trung gian (tán xạ rộng)
        float mLayer4 = pow(moonAlign, 7.5)   * 0.022; // Lớp khí quyển ngoài cùng (rất rộng, alpha cực thấp)

        vec3 innerMoonTint = mix(u_moonColor, vec3(0.86, 0.96, 1.00), 0.35);
        vec3 moonAura = innerMoonTint * mLayer1
                      + u_moonColor * (mLayer2 + mLayer3 + mLayer4);
        sky += moonAura * moonHaloVis * haloMask;
    }

    // 3. Bầu trời sao 2 tầng sắc nét, nhấp nháy nhẹ (hiện rõ ban đêm & khi nhật thực toàn phần)
    float starVisibility = clamp(max(1.0 - u_dayFactor * 1.75, u_eclipseFactor * 0.92), 0.0, 1.0);
    float starHorizonFade = smoothstep(0.03, 0.28, dir.z);
    if (starVisibility > 0.01 && starHorizonFade > 0.01) {
        vec2 starUv = dir.xy / (dir.z + 0.55);
        vec3 stars = evalStarLayer(starUv, 52.0, 0.945, 1.15, starHorizonFade)
                   + evalStarLayer(starUv + vec2(19.3, 7.1), 112.0, 0.905, 0.85, starHorizonFade);
        sky += stars * starVisibility * (1.0 - moonDisc) * (1.0 - visibleSun);
    }

    gl_FragColor = vec4(sky, 1.0);
}
