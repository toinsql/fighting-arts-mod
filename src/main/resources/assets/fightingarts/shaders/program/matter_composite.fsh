#version 150

uniform sampler2D DiffuseSampler;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 light = texture(DiffuseSampler, texCoord).rgb;
    fragColor = vec4(light * vec3(0.72, 0.67, 0.82), 0.0);
}
