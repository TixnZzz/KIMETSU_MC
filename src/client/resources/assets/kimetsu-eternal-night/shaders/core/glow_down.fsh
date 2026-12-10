#version 330

// Dual Kawase downsample: centre x4 plus four diagonal half-texel taps (bilinear = 16 texels).
uniform sampler2D InSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 h = 0.3 / vec2(textureSize(InSampler, 0)); // tighter blur
    vec4 c = texture(InSampler, texCoord) * 4.0;
    c += texture(InSampler, texCoord - h);
    c += texture(InSampler, texCoord + h);
    c += texture(InSampler, texCoord + vec2(h.x, -h.y));
    c += texture(InSampler, texCoord - vec2(h.x, -h.y));
    fragColor = c / 8.0;
}
