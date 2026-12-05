#version 150

uniform sampler2D DiffuseSampler;
out vec4 fragColor;

float mask(ivec2 point) {
    ivec2 last = textureSize(DiffuseSampler, 0) - 1;
    return texelFetch(DiffuseSampler, clamp(point, ivec2(0), last), 0).a;
}

void main() {
    ivec2 point = ivec2(gl_FragCoord.xy);
    if (mask(point) > 0.5) discard;
    float border = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            border = max(border, mask(point + ivec2(x, y)));
        }
    }
    if (border < 0.5) discard;
    fragColor = vec4(0.95, 0.98, 1.0, 1.0);
}
