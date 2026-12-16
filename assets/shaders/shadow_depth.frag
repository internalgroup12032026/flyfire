#ifdef GL_ES
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
#endif

varying float v_depth;

vec4 packDepth(float depth) {
    const vec4 bitShift = vec4(1.0, 256.0, 65536.0, 16777216.0);
    const vec4 bitMask  = vec4(1.0 / 256.0, 1.0 / 256.0, 1.0 / 256.0, 0.0);
    vec4 comp = fract(clamp(depth, 0.0, 0.999999) * bitShift);
    comp -= comp.yzww * bitMask;
    return comp;
}

void main() {
    gl_FragColor = packDepth(v_depth);
}
