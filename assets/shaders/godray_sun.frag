#ifdef GL_ES
precision highp float;
#endif

uniform vec2  u_sunScreenPos;
uniform float u_aspect;

varying vec2 v_uv;

void main() {
    vec2 d = vec2((v_uv.x - u_sunScreenPos.x) * u_aspect, v_uv.y - u_sunScreenPos.y);
    float r = length(d);
    float core = 1.0 - smoothstep(0.025, 0.16, r);
    float halo = (1.0 - smoothstep(0.08, 0.42, r)) * 0.48;
    float val = clamp(core + halo, 0.0, 1.0);
    gl_FragColor = vec4(val, val, val, 1.0);
}
