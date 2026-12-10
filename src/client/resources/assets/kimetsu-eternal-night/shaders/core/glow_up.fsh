#version 330

// Dual Kawase upsample: 4 axis taps (weight 1) + 4 diagonal taps (weight 2).
uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 h = 0.3 / vec2(textureSize(InSampler, 0)); // tighter blur: soft edge only
    vec4 c = texture(InSampler, texCoord + vec2(-h.x * 2.0, 0.0));
    c += texture(InSampler, texCoord + vec2(h.x * 2.0, 0.0));
    c += texture(InSampler, texCoord + vec2(0.0, h.y * 2.0));
    c += texture(InSampler, texCoord + vec2(0.0, -h.y * 2.0));
    c += texture(InSampler, texCoord + vec2(-h.x, h.y)) * 2.0;
    c += texture(InSampler, texCoord + vec2(h.x, h.y)) * 2.0;
    c += texture(InSampler, texCoord + vec2(h.x, -h.y)) * 2.0;
    c += texture(InSampler, texCoord + vec2(-h.x, -h.y)) * 2.0;
    fragColor = c / 12.0 * 0.35; // glow strength (~35%, tuned after in-game test)
}
