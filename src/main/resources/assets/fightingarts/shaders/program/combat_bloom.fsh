#version 150

uniform sampler2D DiffuseSampler;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    float core = texture(DiffuseSampler, texCoord).r;
    vec2 spread = vec2(4.0) / vec2(textureSize(DiffuseSampler, 0));
    float spill = (texture(DiffuseSampler, texCoord + spread).r
                 + texture(DiffuseSampler, texCoord - spread).r
                 + texture(DiffuseSampler, texCoord + vec2(spread.x, -spread.y)).r
                 + texture(DiffuseSampler, texCoord + vec2(-spread.x, spread.y)).r) * 0.25;
    float glow = 1.0 - exp(-2.25 * core - 0.82 * spill);
    fragColor = vec4(vec3(1.0, 0.875, 0.094) * glow, glow * 0.7);
}
