#version 330

// Screen-space coloured point lights from skills (low-res). Output is added onto the frame.
uniform sampler2D ColorSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(std140) uniform SkillLightData {
    mat4 InvView;
    vec4 Info;           // x = light count, y = scene darkness
    vec4 LightPos[8];
    vec4 LightColor[8];
};

in vec2 texCoord;

// View-space distance of an NDC depth (GL perspective): -z = P32 / (ndc + P22).
float linearDepth(float ndcZ) {
    return ProjMat[3][2] / (ndcZ + ProjMat[2][2]);
}

// Cheap screen-space shadow: march 6 steps from the surface toward the light; a step hidden
// behind nearer geometry (within 3 blocks, so walls count but far background does not) blocks it.
float lightVisibility(vec3 pos, vec3 lightPos) {
    mat3 view = transpose(mat3(InvView));
    float blocked = 0.0;
    for (int s = 1; s <= 6; s++) {
        vec3 p = mix(pos, lightPos, float(s) / 7.0);
        vec4 clip = ProjMat * vec4(view * p, 1.0);
        if (clip.w <= 0.0) continue;
        vec3 ndc = clip.xyz / clip.w;
        vec2 uv = ndc.xy * 0.5 + 0.5;
        if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) continue;
        float scene = linearDepth(texture(DepthSampler, uv).r * 2.0 - 1.0);
        float sampleLin = clip.w;
        if (scene < sampleLin - 0.15 && scene > sampleLin - 3.0) blocked += 1.0;
    }
    return clamp(1.0 - blocked / 2.0, 0.0, 1.0);  // two blocked steps = full shadow
}
flat in mat4 invViewProj;

out vec4 fragColor;

void main() {
    float depth = texture(DepthSampler, texCoord).r;
    vec4 p = invViewProj * vec4(vec3(texCoord, depth) * 2.0 - 1.0, 1.0);
    vec3 pos = p.xyz / p.w;
    // Derivatives before any branch (undefined inside non-uniform control flow).
    vec3 n = cross(dFdx(pos), dFdy(pos));

    if (depth >= 1.0) {
        fragColor = vec4(0.0);
        return;
    }
    n = normalize(n);
    if (dot(n, pos) > 0.0) n = -n;  // face the camera

    vec3 light = vec3(0.0);
    int count = int(Info.x);
    for (int i = 0; i < count; i++) {
        vec3 d = LightPos[i].xyz - pos;
        float dist = max(length(d), 1e-3);
        float a = clamp(1.0 - dist / LightPos[i].w, 0.0, 1.0);
        // Small wrap so grazing faces still pick up a little; back faces get nothing.
        float ndl = clamp((dot(n, d / dist) + 0.15) / 1.15, 0.0, 1.0);
        if (a * ndl <= 0.0) continue;
        light += LightColor[i].rgb * (a * a * ndl) * lightVisibility(pos, LightPos[i].xyz);
    }

    // Scene colour around this low-res texel: 4 taps one full-res pixel apart.
    vec2 px = 1.0 / vec2(textureSize(ColorSampler, 0));
    vec3 c = (texture(ColorSampler, texCoord + px * vec2(-1.0, -1.0)).rgb
            + texture(ColorSampler, texCoord + px * vec2(1.0, -1.0)).rgb
            + texture(ColorSampler, texCoord + px * vec2(-1.0, 1.0)).rgb
            + texture(ColorSampler, texCoord + px * vec2(1.0, 1.0)).rgb) * 0.25;
    float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));
    // Info.y = scene darkness at the camera (night/cave 1, day ~0.15): no daytime wash-out.
    // Bright pixels (snow, sand) still get about half, so the ground around a skill lights up at night.
    float dark = Info.y * mix(0.45, 1.0, 1.0 - lum);
    // Rough albedo: the scene's hue at full brightness, so lit blocks keep some texture tint.
    vec3 tint = c / max(max(c.r, max(c.g, c.b)), 0.08);

    // Soft shoulder instead of a hard clamp: stacked lights on white snow stay coloured, never blow out to white.
    vec3 add = light * mix(vec3(1.0), tint, 0.5) * dark;
    fragColor = vec4((vec3(1.0) - exp(-add)) * 0.7, 1.0);
}
