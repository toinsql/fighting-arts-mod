#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 Direction;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 light = texture(DiffuseSampler, texCoord).rgb * 0.28;
    light += texture(DiffuseSampler, texCoord + Direction).rgb * 0.23;
    light += texture(DiffuseSampler, texCoord - Direction).rgb * 0.23;
    light += texture(DiffuseSampler, texCoord + Direction * 2.2).rgb * 0.13;
    light += texture(DiffuseSampler, texCoord - Direction * 2.2).rgb * 0.13;
    fragColor = vec4(light, 1.0);
}
