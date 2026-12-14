#ifdef GL_ES
precision highp float;
#endif

attribute vec3 a_position;
attribute vec3 a_normal;
attribute vec2 a_texCoord0;
attribute vec4 a_jointIndices;
attribute vec4 a_jointWeights;

uniform mat4 u_projViewTrans;
uniform mat4 u_worldTrans;
uniform mat3 u_normalMatrix;
uniform int  u_useSkinning;
uniform mat4 u_boneMatrices[5];

varying vec3 v_worldPosition;
varying vec3 v_worldNormal;
varying vec2 v_uv;

float boneWeight(float b, vec4 idx, vec4 w) {
    vec4 mask = 1.0 - min(abs(idx - vec4(b)) * 4.0, 1.0);
    return dot(mask, w);
}

void main() {
    vec4 localPos = vec4(a_position, 1.0);
    vec3 localNorm = a_normal;

    if (u_useSkinning > 0) {
        float w0 = boneWeight(0.0, a_jointIndices, a_jointWeights);
        float w1 = boneWeight(1.0, a_jointIndices, a_jointWeights);
        float w2 = boneWeight(2.0, a_jointIndices, a_jointWeights);
        float w3 = boneWeight(3.0, a_jointIndices, a_jointWeights);
        float w4 = boneWeight(4.0, a_jointIndices, a_jointWeights);

        mat4 skinMat = u_boneMatrices[0] * w0
                     + u_boneMatrices[1] * w1
                     + u_boneMatrices[2] * w2
                     + u_boneMatrices[3] * w3
                     + u_boneMatrices[4] * w4;

        localPos = skinMat * localPos;
        localNorm = mat3(skinMat) * localNorm;
    }

    vec4 worldPosition = u_worldTrans * localPos;
    v_worldPosition = worldPosition.xyz;
    v_worldNormal = normalize(u_normalMatrix * localNorm);
    v_uv = a_texCoord0;

    gl_Position = u_projViewTrans * worldPosition;
}
