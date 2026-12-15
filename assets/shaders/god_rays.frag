#ifdef GL_ES
precision highp float;
#endif

uniform sampler2D u_occlusionTex;
uniform vec2  u_sunScreenPos;
uniform vec3  u_rayColor;
uniform float u_rayIntensity;
uniform float u_aspect;

varying vec2 v_uv;

void main() {
    if (u_rayIntensity <= 0.001) {
        gl_FragColor = vec4(0.0);
        return;
    }

    vec2 delta = (v_uv - u_sunScreenPos);
    const int NUM_SAMPLES = 44;
    float density = 0.92;
    float weight = 0.064;
    float decay = 0.964;
    float exposure = 0.96;

    vec2 stepUv = delta * (density / float(NUM_SAMPLES));
    vec2 coord = v_uv;

    // Vector vuong goc theo phuong tia de mo rong be ngang & lam mem bien thanh cac dai sang
    vec2 aspectDelta = vec2(delta.x * u_aspect, delta.y);
    float distFromSun = length(aspectDelta);
    vec2 rayDir = (distFromSun > 0.0005) ? (aspectDelta / distFromSun) : vec2(1.0, 0.0);
    vec2 perpUv = vec2(-rayDir.y / max(u_aspect, 0.1), rayDir.x);

    // Dither nhe theo pixel de xoa van chia buoc
    float jitter = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    coord -= stepUv * jitter;

    float illuminationDecay = 1.0;
    float accum = 0.0;

    for (int i = 0; i < NUM_SAMPLES; i++) {
        coord -= stepUv;
        if (coord.x >= 0.0 && coord.x <= 1.0 && coord.y >= 0.0 && coord.y <= 1.0) {
            // Mo rong be ngang mem dan theo khoang cach tu tam mat troi -> dai sang rong, mem
            float tStep = float(i) / float(NUM_SAMPLES);
            float bandSpread = (0.006 + 0.022 * (1.0 - tStep)) * clamp(distFromSun * 1.4 + 0.35, 0.35, 1.35);

            float c0 = texture2D(u_occlusionTex, coord).r;
            float c1 = texture2D(u_occlusionTex, clamp(coord + perpUv * bandSpread, 0.0, 1.0)).r;
            float c2 = texture2D(u_occlusionTex, clamp(coord - perpUv * bandSpread, 0.0, 1.0)).r;
            float sampleVal = c0 * 0.44 + (c1 + c2) * 0.28;

            accum += sampleVal * illuminationDecay * weight;
        }
        illuminationDecay *= decay;
    }

    float radialFade = 1.0 - smoothstep(0.06, 1.25, distFromSun);
    float softShaft = smoothstep(0.02, 0.92, accum * exposure * u_rayIntensity * (0.48 + 0.52 * radialFade));
    float finalAlpha = clamp(softShaft * 0.92, 0.0, 0.92);
    gl_FragColor = vec4(u_rayColor * finalAlpha, finalAlpha);
}
