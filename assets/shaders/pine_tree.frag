#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

uniform sampler2D u_diffuseTex;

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

varying vec3 v_worldPosition;
varying vec3 v_worldNormal;
varying vec2 v_uv;

void main() {
    vec4 baseTex = texture2D(u_diffuseTex, v_uv);
    vec3 N = normalize(v_worldNormal);
    vec3 viewVec = v_worldPosition - u_cameraPosition;
    float camDist = length(viewVec);
    vec3 viewDir = (camDist > 0.0001) ? (viewVec / camDist) : vec3(0.0, 1.0, 0.0);

    vec3 sunDir = (u_dirLightCount > 0)
        ? normalize(u_dirLights[0].direction)
        : normalize(u_trueSunDir);
    vec3 sunColor = (u_dirLightCount > 0)
        ? u_dirLights[0].color
        : vec3(1.00, 0.72, 0.36);

    // v_uv.y >= 0.5 la vung la thong; v_uv.y < 0.5 la than/nhanh/goc/khuc go
    float isLeaf = step(0.5, v_uv.y);

    float ndotl = dot(N, sunDir);
    // La thong nhan anh sang mem hon (wrap shading), than go giu khoi low-poly sac net
    float smoothDiff = mix(smoothstep(-0.18, 0.88, ndotl), smoothstep(-0.38, 0.78, ndotl), isLeaf);
    float ao = 0.74 + 0.26 * clamp(N.z * 0.5 + 0.5, 0.0, 1.0);

    vec3 coolShadow = (u_ambientColor * 0.78 + u_shadowTintColor * 0.62) * ao;
    vec3 warmSun = sunColor * (0.26 + 0.96 * smoothDiff);
    vec3 litColor = baseTex.rgb * mix(coolShadow, warmSun + coolShadow * 0.40, smoothDiff);

    // Hieu ung xuyen sang vang cam qua tan la thong khi nhin nguoc huong mat troi
    float sunAlign = max(dot(viewDir, normalize(u_trueSunDir)), 0.0);
    float sunUp = clamp(u_trueSunDir.z * 3.0 + 0.25, 0.0, 1.0) * (1.0 - 0.80 * u_eclipseFactor);
    float leafTranslucency = isLeaf * pow(sunAlign, 2.4) * sunUp * (0.48 + 0.52 * u_duskFactor);
    vec3 goldenPass = mix(vec3(0.88, 0.74, 0.24), vec3(1.00, 0.56, 0.16), 0.45 + 0.55 * u_duskFactor);
    litColor += goldenPass * leafTranslucency * (0.55 + 0.35 * u_dayFactor);

    // Nguoc sang silhouette dam cho than cay & nhanh
    float trunkSilhouette = (1.0 - isLeaf) * pow(sunAlign, 3.0) * (1.0 - smoothDiff) * (0.22 + 0.26 * max(u_dayFactor, u_duskFactor));
    litColor *= (1.0 - trunkSilhouette);
    litColor += u_shadowTintColor * (1.0 - smoothDiff) * (0.06 + 0.06 * u_duskFactor);

    // Suong mu chan troi dong bo voi among_trees.frag
    float horizonMask = pow(1.0 - clamp(abs(viewDir.z), 0.0, 1.0), 2.8);
    float effectiveStart = mix(max(u_fogStart, 18.0), max(u_fogStart * 0.52, 14.0), horizonMask);
    float effectiveEnd = mix(max(u_fogEnd, effectiveStart + 20.0), max(u_fogEnd * 0.76, effectiveStart + 28.0), horizonMask);

    float rangeFog = smoothstep(effectiveStart, effectiveEnd, camDist);
    float expFog = 1.0 - exp(-pow(camDist * max(u_fogDensity, 0.0) * (1.0 + 0.90 * horizonMask), 1.45));
    float horizonMist = smoothstep(26.0, 114.0, camDist) * horizonMask * (0.34 + 0.22 * u_duskFactor);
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
