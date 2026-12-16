#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

uniform sampler2D u_diffuseTex;
uniform int       u_isGrass;

#define MAX_DIR_LIGHTS 2
struct DirLight {
    vec3 direction;
    vec3 color;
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
uniform float    u_eclipseFactor;

uniform vec3     u_cameraPosition;
uniform vec3     u_fogColor;
uniform float    u_fogStart;
uniform float    u_fogEnd;
uniform float    u_fogDensity;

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
    vec4 clip = u_lightProjView * vec4(worldPos + N * 0.16, 1.0);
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
    float bias = max(0.0026 * (1.0 - ndotl), 0.0009);
    float currentDepth = proj.z - bias;

    // Cỏ nền dùng 1-tap để tối ưu fillrate; cây/đá dùng 4-tap rotated PCF
    if (u_isGrass > 0) {
        float storedDepth = unpackDepth(texture2D(u_shadowMap, proj.xy));
        return ((currentDepth > storedDepth) ? 1.0 : 0.0) * edgeFade * u_shadowStrength;
    }

    float t = u_shadowTexelSize * 0.85;
    float occluded = 0.0;
    occluded += (currentDepth > unpackDepth(texture2D(u_shadowMap, proj.xy + vec2( t,  0.4 * t)))) ? 1.0 : 0.0;
    occluded += (currentDepth > unpackDepth(texture2D(u_shadowMap, proj.xy + vec2(-t, -0.4 * t)))) ? 1.0 : 0.0;
    occluded += (currentDepth > unpackDepth(texture2D(u_shadowMap, proj.xy + vec2(-0.4 * t,  t)))) ? 1.0 : 0.0;
    occluded += (currentDepth > unpackDepth(texture2D(u_shadowMap, proj.xy + vec2( 0.4 * t, -t)))) ? 1.0 : 0.0;
    return (occluded * 0.25) * edgeFade * u_shadowStrength;
}

void main() {
    vec4 baseTex = texture2D(u_diffuseTex, v_uv);
    vec3 N = normalize(v_worldNormal);
    vec3 viewVec = v_worldPosition - u_cameraPosition;
    float camDist = length(viewVec);
    vec3 viewDir = (camDist > 0.0001) ? (viewVec / camDist) : vec3(0.0, 1.0, 0.0);

    // Bụi cỏ dùng toàn bộ foliage wrap shading; cây thông tách lá (v_uv.y >= 0.5) và thân gỗ (v_uv.y < 0.5)
    float isLeaf = (u_isGrass > 0) ? 1.0 : step(0.5, v_uv.y);
    float ao = 0.74 + 0.26 * clamp(N.z * 0.5 + 0.5, 0.0, 1.0);
    vec3 coolShadow = (u_ambientColor * 0.78 + u_shadowTintColor * 0.62) * ao;

    // Cong don doc lap 2 nguon dinh huong: Mat Troi (0) & Mat Trang (1)
    vec3 totalDirLight = vec3(0.0);
    float maxLitWeight = 0.0;
    vec3 primaryLightDir = normalize(u_trueSunDir);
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
                float smoothDiff = mix(smoothstep(-0.18, 0.88, ndotl), smoothstep(-0.38, 0.78, ndotl), isLeaf);
                totalDirLight += lColor * (0.26 + 0.96 * smoothDiff) * smoothDiff;
                maxLitWeight = max(maxLitWeight, smoothDiff * lStrength);
            }
        }
    }

    float shadow = computeShadowFactor(v_worldPosition, N, primaryLightDir);
    // Tan la cay & co mem hon mot chut khi tu do bong de tranh bi den cuc bo
    float receiverScale = mix(1.0, 0.78, isLeaf);
    float directVis = 1.0 - shadow * receiverScale;
    totalDirLight *= directVis;
    maxLitWeight *= directVis;

    vec3 litColor = baseTex.rgb * (coolShadow * mix(1.0, 0.44, maxLitWeight) + totalDirLight);

    // Nguoc sang silhouette dam cho than cay & nhanh
    float sunAlign = max(dot(viewDir, normalize(u_trueSunDir)), 0.0);
    float trunkSilhouette = (1.0 - isLeaf) * pow(sunAlign, 3.0) * (1.0 - maxLitWeight) * (0.22 + 0.26 * max(u_dayFactor, u_duskFactor));
    litColor *= (1.0 - trunkSilhouette);
    litColor += u_shadowTintColor * (1.0 - maxLitWeight) * (0.06 + 0.06 * u_duskFactor);

    // Suong mu chan troi dong bo voi among_trees.frag
    float horizonMask = pow(1.0 - clamp(abs(viewDir.z), 0.0, 1.0), 2.8);
    float effectiveStart = mix(max(u_fogStart, 18.0), max(u_fogStart * 0.52, 14.0), horizonMask);
    float effectiveEnd = mix(max(u_fogEnd, effectiveStart + 20.0), max(u_fogEnd * 0.76, effectiveStart + 28.0), horizonMask);

    float rangeFog = smoothstep(effectiveStart, effectiveEnd, camDist);
    float expFog = 1.0 - exp(-pow(camDist * max(u_fogDensity, 0.0) * (1.0 + 0.90 * horizonMask), 1.45));
    float mistStrength = clamp(u_fogDensity / 0.0082, 0.25, 1.85);
    float horizonMist = smoothstep(26.0, 114.0, camDist) * horizonMask * (0.22 + 0.24 * u_duskFactor) * mistStrength;
    float fogFactor = clamp(max(max(expFog, rangeFog), horizonMist), 0.0, 1.0);

    vec3 horizonBase = mix(
        u_fogColor,
        u_horizonGlowColor,
        pow(sunAlign, 2.2) * (0.45 + 0.45 * u_duskFactor)
    );
    vec3 skyTargetColor = mix(horizonBase, u_skyZenithColor, pow(clamp(viewDir.z, 0.0, 1.0), 0.55));
    float twilightBand = horizonMask * u_duskFactor * (0.35 + 0.65 * pow(sunAlign, 1.4));
    skyTargetColor = mix(skyTargetColor, u_horizonGlowColor, clamp(twilightBand * 0.42, 0.0, 0.58));

    litColor += u_horizonGlowColor * pow(sunAlign, 6.5) * fogFactor * (0.26 + 0.38 * u_duskFactor);

    vec3 finalColor = mix(litColor, skyTargetColor, fogFactor);
    gl_FragColor = vec4(finalColor, baseTex.a);
}
