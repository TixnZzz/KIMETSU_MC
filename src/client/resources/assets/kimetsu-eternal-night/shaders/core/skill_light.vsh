#version 330

// Fullscreen triangle (same as minecraft:core/screenquad) that also hands the fragment
// shader the inverse view-projection, so depth turns into a camera-relative position.
layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(std140) uniform SkillLightData {
    mat4 InvView;        // camera rotation (view is rotation only, positions are camera-relative)
    vec4 Info;           // x = light count
    vec4 LightPos[8];    // xyz camera-relative, w = radius
    vec4 LightColor[8];  // rgb already scaled by strength
};

out vec2 texCoord;
flat out mat4 invViewProj;

void main() {
    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
    texCoord = uv;
    // 3 vertices per frame, so the inverse here is free.
    invViewProj = InvView * inverse(ProjMat);
}
