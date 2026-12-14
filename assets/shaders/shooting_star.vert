#ifdef GL_ES
precision highp float;
#endif

attribute vec3 a_position;
attribute vec2 a_texCoord0;
attribute vec4 a_color;

uniform mat4 u_projViewTrans;

varying vec2 v_uv;
varying vec4 v_color;

void main() {
    v_uv = a_texCoord0;
    v_color = a_color;
    gl_Position = u_projViewTrans * vec4(a_position, 1.0);
}
