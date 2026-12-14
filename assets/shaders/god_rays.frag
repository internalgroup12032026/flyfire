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
    const int NUM_SAMPLES = 48;
    float density = 0.94;
    float weight = 0.062;
    float decay = 0.962;
    float exposure = 0.85;

    vec2 stepUv = delta * (density / float(NUM_SAMPLES));
    vec2 coord = v_uv;

    // Dither nhe theo pixel de xoa van chia buoc
    float jitter = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    coord -= stepUv * jitter;

    float illuminationDecay = 1.0;
    float accum = 0.0;

    for (int i = 0; i < NUM_SAMPLES; i++) {
        coord -= stepUv;
        if (coord.x >= 0.0 && coord.x <= 1.0 && coord.y >= 0.0 && coord.y <= 1.0) {
            float sampleVal = texture2D(u_occlusionTex, coord).r;
            accum += sampleVal * illuminationDecay * weight;
        }
        illuminationDecay *= decay;
    }

    // Giam dan theo khoang cach toi mat troi tren man hinh de tia muot va tu nhien
    vec2 aspectDelta = vec2((v_uv.x - u_sunScreenPos.x) * u_aspect, v_uv.y - u_sunScreenPos.y);
    float radialFade = 1.0 - smoothstep(0.08, 1.15, length(aspectDelta));

    float shaft = clamp(accum * exposure * u_rayIntensity * (0.45 + 0.55 * radialFade), 0.0, 0.85);
    gl_FragColor = vec4(u_rayColor * shaft, shaft);
}
