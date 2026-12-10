#version 330

// Premultiplied overlay, blended ONE / ONE_MINUS_SRC_ALPHA onto the frame:
// grading -> vignette -> (+ sun bloom) -> hit flash.
layout(std140) uniform ScreenFxData {
    vec4 SunView;
    vec4 SunColor;
    vec4 Grade;
    vec4 Vignette;
    vec4 Flash;
};

uniform sampler2D SceneSampler;

in vec2 texCoord;
flat in vec3 sunInfo;

out vec4 fragColor;

void main() {
    vec4 o = Grade;  // already premultiplied

    // Vignette: dark power-coloured edges. r = 0 centre, ~1 corners.
    float r = length(texCoord - 0.5) * 1.414;
    float v = smoothstep(0.4, 1.0, r) * Vignette.a * 0.6;
    o = vec4(Vignette.rgb * 0.35 * v, v) + o * (1.0 - v);

    if (sunInfo.z > 0.0) {
        vec2 d = (texCoord - sunInfo.xy) * vec2(SunColor.w, 1.0);
        float d2 = dot(d, d);
        o.rgb += SunColor.rgb * sunInfo.z * (0.6 * exp(-d2 * 60.0) + 0.25 * exp(-sqrt(d2) * 6.0));
    }

    if (Flash.x > 0.0) {
        // Light chromatic split away from the centre, then lift toward white.
        vec2 off = (texCoord - 0.5) * Flash.y * 4.0;
        vec3 s = vec3(texture(SceneSampler, texCoord + off).r,
                      texture(SceneSampler, texCoord).g,
                      texture(SceneSampler, texCoord - off).b);
        float f = Flash.x * 0.45;
        o = vec4(min(s * 1.3 + 0.25, 1.0) * f, f) + o * (1.0 - f);
    }

    fragColor = o;
}
