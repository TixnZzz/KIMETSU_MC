#version 330

// Fullscreen triangle. Also projects the sun/moon once per vertex and tests the depth
// there (5 taps), so the fragment shader only does the halo maths.
layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(std140) uniform ScreenFxData {
    vec4 SunView;   // xyz view-space sun/moon direction, w = bloom strength (0 = off)
    vec4 SunColor;  // rgb halo colour, w = aspect (width / height)
    vec4 Grade;     // rgb premultiplied overlay, a = alpha
    vec4 Vignette;  // rgb power colour, a = eased amount
    vec4 Flash;     // x = strength, y = chroma split (uv)
};

uniform sampler2D DepthSampler;

out vec2 texCoord;
flat out vec3 sunInfo;  // xy = sun uv, z = visible strength

void main() {
    vec2 uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
    texCoord = uv;

    sunInfo = vec3(0.0);
    if (SunView.w > 0.0) {
        vec4 clip = ProjMat * vec4(SunView.xyz, 0.0);
        if (clip.w > 1e-4) {  // in front of the camera
            vec2 s = clip.xy / clip.w * 0.5 + 0.5;
            float vis = 0.0;
            vec2 o = vec2(0.01 / SunColor.w, 0.01);
            vis += step(1.0, textureLod(DepthSampler, clamp(s, 0.0, 1.0), 0.0).r);
            vis += step(1.0, textureLod(DepthSampler, clamp(s + vec2(o.x, 0.0), 0.0, 1.0), 0.0).r);
            vis += step(1.0, textureLod(DepthSampler, clamp(s - vec2(o.x, 0.0), 0.0, 1.0), 0.0).r);
            vis += step(1.0, textureLod(DepthSampler, clamp(s + vec2(0.0, o.y), 0.0, 1.0), 0.0).r);
            vis += step(1.0, textureLod(DepthSampler, clamp(s - vec2(0.0, o.y), 0.0, 1.0), 0.0).r);
            // Fade out as the sun leaves the screen.
            float edge = 1.0 - smoothstep(0.0, 0.25, max(max(-s.x, s.x - 1.0), max(-s.y, s.y - 1.0)));
            sunInfo = vec3(s, SunView.w * vis * 0.2 * edge);
        }
    }
}
