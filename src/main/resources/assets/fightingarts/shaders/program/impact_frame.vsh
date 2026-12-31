#version 150

uniform sampler2D DiffuseSampler;
in vec3 Position;
out vec2 texCoord;
// How bright the whole still is, so that night and day give the same drawing.
flat out float level;

void main() {
    gl_Position = vec4(Position, 1.0);
    texCoord = Position.xy * 0.5 + 0.5;
    float sum = 0.0;
    for (int i = 0; i < 48; i++)
        sum += dot(textureLod(DiffuseSampler, vec2((float(i % 8) + 0.5) / 8.0, (float(i / 8) + 0.5) / 6.0), 0.0).rgb, vec3(0.2126, 0.7152, 0.0722));
    level = clamp(sum / 48.0, 0.04, 0.72);
}
