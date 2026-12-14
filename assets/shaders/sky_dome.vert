#ifdef GL_ES
precision highp float;
#endif

attribute vec2 a_position;

uniform mat4 u_invProjView;
uniform vec3 u_cameraPosition;

varying vec3 v_worldDir;

void main() {
    vec4 worldFar = u_invProjView * vec4(a_position, 1.0, 1.0);
    worldFar.xyz /= max(abs(worldFar.w), 0.0001);
    v_worldDir = worldFar.xyz - u_cameraPosition;
    gl_Position = vec4(a_position, 0.9999, 1.0);
}
