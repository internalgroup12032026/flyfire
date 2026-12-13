#ifdef GL_ES
precision highp float;
#endif

// Vertex attributes
attribute vec3 a_position;
attribute vec3 a_normal;
attribute vec2 a_texCoord0;
attribute vec3 a_biomeTint;
attribute vec4 a_biomeWeights;

// Camera and chunk transformations
uniform mat4 u_projViewTrans;
uniform mat4 u_worldTrans;
uniform mat3 u_normalMatrix;
uniform vec2 u_uvOffset;

// Data passed to fragment shader
varying vec3 v_worldPosition;
varying vec3 v_worldNormal;
varying vec2 v_uv;

void main() {
    vec4 worldPosition = u_worldTrans * vec4(a_position, 1.0);
    v_worldPosition = worldPosition.xyz;
    v_worldNormal = normalize(u_normalMatrix * a_normal);
    v_uv = a_texCoord0 + u_uvOffset;

    gl_Position = u_projViewTrans * worldPosition;
}
