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

// ─── Lighting (Teal & Orange Stylized) ──────────────────────
#define MAX_DIR_LIGHTS 2

struct DirLight {
    vec3 direction;   // vector hướng VỀ phía mặt trời
    vec3 color;       // color * intensity
};

uniform vec3     u_ambientColor;
uniform int      u_dirLightCount;
uniform DirLight u_dirLights[MAX_DIR_LIGHTS];

// ─── Atmospheric & Directional Scattering Fog ───────────────
uniform vec3  u_cameraPosition;
uniform vec3  u_fogColor;
uniform float u_fogStart;
uniform float u_fogEnd;
uniform float u_fogDensity;

varying vec3 v_worldPosition;
varying vec3 v_worldNormal;
varying vec2 v_uv;

void main() {
    vec3 N = normalize(v_worldNormal);
    vec3 viewDir = normalize(v_worldPosition - u_cameraPosition);

    vec3 sunDir = (u_dirLightCount > 0)
        ? normalize(u_dirLights[0].direction)
        : normalize(vec3(0.75, 0.45, 0.32));
    vec3 sunColor = (u_dirLightCount > 0)
        ? u_dirLights[0].color
        : vec3(1.00, 0.62, 0.30);

    // 1. Toàn bộ bề mặt dùng texture grass duy nhất (không specular gắt)
    vec2 uv0 = v_uv * u_texScales[0];
    vec4 texCol = texture2D(u_textures[0], uv0);

    // Làm dịu micro-detail của grass theo phong cách Stylized / Minimalist
    vec3 grassBase = mix(texCol.rgb, vec3(0.18, 0.56, 0.46), 0.28);

    // 2. Stylized Gradient Shading + Ambient Occlusion nhẹ
    float ndotl = dot(N, sunDir);
    float smoothDiff = smoothstep(-0.18, 0.85, ndotl);
    float ao = 0.78 + 0.22 * clamp(N.z, 0.0, 1.0);

    // 3. Fake Subsurface Scattering (SSS) / Teal Emissive Tint ở vùng râm lạnh
    vec3 tealGlow = vec3(0.11, 0.46, 0.48);
    vec3 coolShadow = (u_ambientColor * 0.85 + tealGlow * 0.45) * ao;
    vec3 warmSun = sunColor * (0.35 + 0.95 * smoothDiff);

    // Pha nóng - lạnh (Teal ở vùng khuất sáng <-> Orange ấm ở vùng đón nắng)
    vec3 litColor = grassBase * mix(coolShadow, warmSun + coolShadow * 0.45, smoothDiff);
    litColor += tealGlow * (1.0 - smoothDiff) * 0.08;

    // 4. Backlit Silhouette nhẹ khi nhìn ngược về phía mặt trời
    float sunAlign = max(dot(viewDir, sunDir), 0.0);
    float silhouette = pow(sunAlign, 3.0) * (1.0 - smoothDiff) * 0.38;
    litColor *= (1.0 - silhouette);

    // 5. Atmospheric Distance Fog + Directional Light Scattering (Teal -> Orange)
    float camDist = distance(v_worldPosition, u_cameraPosition);
    float expFog = 1.0 - exp(-pow(camDist * max(u_fogDensity, 0.0), 1.6));
    float rangeFog = smoothstep(max(u_fogStart * 0.72, 10.0), max(u_fogEnd, u_fogStart + 1.0), camDist);
    float fogFactor = clamp(max(expFog, rangeFog), 0.0, 1.0);

    vec3 fogCoolTeal = mix(u_fogColor, vec3(0.10, 0.36, 0.42), 0.65);
    vec3 fogWarmOrange = vec3(0.96, 0.58, 0.28);
    float scatter = pow(sunAlign, 2.5);
    vec3 directionalFogColor = mix(fogCoolTeal, fogWarmOrange, scatter * 0.85);

    // Subtle Bloom quanh chân trời hướng mặt trời
    litColor += fogWarmOrange * pow(sunAlign, 8.0) * fogFactor * 0.35;

    vec3 finalColor = mix(litColor, directionalFogColor, fogFactor);
    gl_FragColor = vec4(finalColor, texCol.a);
}
