#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

// ─── Grass Texture ──────────────────────────────────────────
#define MAX_TEX 8
uniform sampler2D u_textures[MAX_TEX];
uniform int       u_texCount;
uniform float     u_texScales[MAX_TEX];

// ─── Dynamic Day / Night & Twilight Lighting ────────────────
#define MAX_DIR_LIGHTS 2

struct DirLight {
    vec3 direction;   // vector hướng VỀ phía mặt trời / mặt trăng
    vec3 color;       // color * intensity
};

uniform vec3     u_ambientColor;
uniform int      u_dirLightCount;
uniform DirLight u_dirLights[MAX_DIR_LIGHTS];

uniform vec3     u_skyZenithColor;
uniform vec3     u_horizonGlowColor;
uniform vec3     u_shadowTintColor;
uniform vec3     u_trueSunDir;
uniform float    u_dayFactor;
uniform float    u_duskFactor;

// ─── Horizon Mist & Directional Scattering Fog ──────────────
uniform vec3  u_cameraPosition;
uniform vec3  u_fogColor;
uniform float u_fogStart;
uniform float u_fogEnd;
uniform float u_fogDensity;

// ─── Directional Shadow Mapping (RGBA8 packed + 3x3 PCF) ────
uniform sampler2D u_shadowMap;
uniform mat4      u_lightProjView;
uniform float     u_shadowStrength;
uniform float     u_shadowTexelSize;

varying vec3 v_worldPosition;
varying vec3 v_worldNormal;
varying vec2 v_uv;

float unpackDepth(vec4 rgba) {
    const vec4 bitShift = vec4(1.0, 1.0 / 256.0, 1.0 / 65536.0, 1.0 / 16777216.0);
    return dot(rgba, bitShift);
}

float computeShadowFactor(vec3 worldPos, vec3 N, vec3 lightDir) {
    if (u_shadowStrength <= 0.005) {
        return 0.0;
    }
    vec4 clip = u_lightProjView * vec4(worldPos + N * 0.14, 1.0);
    vec3 proj = clip.xyz / clip.w * 0.5 + 0.5;
    if (proj.x <= 0.002 || proj.x >= 0.998 || proj.y <= 0.002 || proj.y >= 0.998 || proj.z >= 0.999) {
        return 0.0;
    }

    float edgeDist = max(abs(proj.x - 0.5), abs(proj.y - 0.5)) * 2.0;
    float edgeFade = 1.0 - smoothstep(0.84, 0.99, edgeDist);
    if (edgeFade <= 0.001) {
        return 0.0;
    }

    float ndotl = max(dot(N, lightDir), 0.0);
    float bias = max(0.0024 * (1.0 - ndotl), 0.0008);
    float currentDepth = proj.z - bias;

    // 4-tap rotated PCF (giảm >55% texture lookup so với 3x3 mà biên bóng vẫn mềm)
    float t = u_shadowTexelSize * 0.85;
    float occluded = 0.0;
    occluded += (currentDepth > unpackDepth(texture2D(u_shadowMap, proj.xy + vec2( t,  0.4 * t)))) ? 1.0 : 0.0;
    occluded += (currentDepth > unpackDepth(texture2D(u_shadowMap, proj.xy + vec2(-t, -0.4 * t)))) ? 1.0 : 0.0;
    occluded += (currentDepth > unpackDepth(texture2D(u_shadowMap, proj.xy + vec2(-0.4 * t,  t)))) ? 1.0 : 0.0;
    occluded += (currentDepth > unpackDepth(texture2D(u_shadowMap, proj.xy + vec2( 0.4 * t, -t)))) ? 1.0 : 0.0;
    return (occluded * 0.25) * edgeFade * u_shadowStrength;
}

void main() {
    vec3 N = normalize(v_worldNormal);
    vec3 viewVec = v_worldPosition - u_cameraPosition;
    float camDist = length(viewVec);
    vec3 viewDir = (camDist > 0.0001) ? (viewVec / camDist) : vec3(0.0, 1.0, 0.0);

    vec3 trueSun = (length(u_trueSunDir) > 0.001)
        ? normalize(u_trueSunDir)
        : normalize(vec3(0.75, 0.45, 0.32));

    // 1. Nền cỏ stylized dịu mắt (giữ xanh ngọc nhẹ ban ngày, trầm ấm khi chiều tà & ban đêm)
    vec2 uv0 = v_uv * u_texScales[0];
    vec4 texCol = texture2D(u_textures[0], uv0);
    vec3 stylizedTint = mix(vec3(0.14, 0.36, 0.42), vec3(0.18, 0.56, 0.46), u_dayFactor);
    vec3 grassBase = mix(texCol.rgb, stylizedTint, 0.24 + 0.10 * u_duskFactor);

    // 2. Cộng dồn độc lập Mặt Trời (index 0) & Mặt Trăng (index 1) -> chuyển giao hoàng hôn hoàn toàn mượt
    float ao = 0.76 + 0.24 * clamp(N.z, 0.0, 1.0);
    vec3 coolShadow = (u_ambientColor * 0.72 + u_shadowTintColor * 0.65) * ao;

    vec3 totalDirLight = vec3(0.0);
    float maxLitWeight = 0.0;
    vec3 primaryLightDir = trueSun;
    float primaryStrength = 0.0;
    for (int i = 0; i < MAX_DIR_LIGHTS; i++) {
        if (i < u_dirLightCount) {
            vec3 lColor = u_dirLights[i].color;
            float lStrength = clamp(max(lColor.r, max(lColor.g, lColor.b)), 0.0, 1.0);
            if (lStrength > 0.001) {
                vec3 lDir = normalize(u_dirLights[i].direction);
                if (lStrength > primaryStrength) {
                    primaryStrength = lStrength;
                    primaryLightDir = lDir;
                }
                float ndotl = dot(N, lDir);
                float smoothDiff = smoothstep(-0.22, 0.85, ndotl);
                totalDirLight += lColor * (0.28 + 0.96 * smoothDiff) * smoothDiff;
                maxLitWeight = max(maxLitWeight, smoothDiff * lStrength);
            }
        }
    }

    float shadow = computeShadowFactor(v_worldPosition, N, primaryLightDir);
    float directVis = 1.0 - shadow;
    totalDirLight *= directVis;
    maxLitWeight *= directVis;

    vec3 litColor = grassBase * (coolShadow * mix(1.0, 0.46, maxLitWeight) + totalDirLight);
    litColor += u_shadowTintColor * (1.0 - maxLitWeight) * (0.08 + 0.07 * u_duskFactor);

    // 4. Backlit Silhouette nhẹ khi nhìn ngược hướng mặt trời
    float sunAlign = max(dot(viewDir, trueSun), 0.0);
    float silhouette = pow(sunAlign, 3.0) * (1.0 - maxLitWeight) * (0.16 + 0.24 * max(u_dayFactor, u_duskFactor));
    litColor *= (1.0 - silhouette);

    // 5. Sương mù biến thiên theo chu kỳ Ngày / Đêm (thoáng ban ngày, dày lúc Bình minh/Hoàng hôn & Ban đêm)
    float horizonMask = pow(1.0 - clamp(abs(viewDir.z), 0.0, 1.0), 2.8);
    float effectiveStart = mix(max(u_fogStart, 18.0), max(u_fogStart * 0.52, 14.0), horizonMask);
    float effectiveEnd = mix(max(u_fogEnd, effectiveStart + 20.0), max(u_fogEnd * 0.76, effectiveStart + 28.0), horizonMask);

    float rangeFog = smoothstep(effectiveStart, effectiveEnd, camDist);
    float expFog = 1.0 - exp(-pow(camDist * max(u_fogDensity, 0.0) * (1.0 + 0.90 * horizonMask), 1.45));
    float mistStrength = clamp(u_fogDensity / 0.0082, 0.25, 1.85);
    float horizonMist = smoothstep(26.0, 114.0, camDist) * horizonMask * (0.22 + 0.24 * u_duskFactor) * mistStrength;
    float fogFactor = clamp(max(max(expFog, rangeFog), horizonMist), 0.0, 1.0);

    // Đồng bộ chính xác màu sương mù với sky_dome.frag theo hướng viewDir -> đường chân trời tan liền mạch
    vec3 horizonBase = mix(
        u_fogColor,
        u_horizonGlowColor,
        pow(sunAlign, 2.2) * (0.45 + 0.45 * u_duskFactor)
    );
    vec3 skyTargetColor = mix(horizonBase, u_skyZenithColor, pow(clamp(viewDir.z, 0.0, 1.0), 0.55));
    float twilightBand = horizonMask * u_duskFactor * (0.35 + 0.65 * pow(sunAlign, 1.4));
    skyTargetColor = mix(skyTargetColor, u_horizonGlowColor, clamp(twilightBand * 0.42, 0.0, 0.58));

    // Quầng ráng chiều / tán xạ nắng hòa vào màn sương
    litColor += u_horizonGlowColor * pow(sunAlign, 6.5) * fogFactor * (0.28 + 0.40 * u_duskFactor);

    vec3 finalColor = mix(litColor, skyTargetColor, fogFactor);
    gl_FragColor = vec4(finalColor, texCol.a);
}
