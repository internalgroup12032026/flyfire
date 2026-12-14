#ifdef GL_ES
precision mediump float;
#endif

// 0 = terrain (che chan hoan toan), 1 = model cay (chan than & nhanh, bo qua la)
uniform int u_ignoreLeaves;

varying vec2 v_uv;

void main() {
    if (u_ignoreLeaves > 0 && v_uv.y >= 0.5) {
        discard;
    }
    gl_FragColor = vec4(0.0, 0.0, 0.0, 1.0);
}
