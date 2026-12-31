#version 150

uniform sampler2D DiffuseSampler;
uniform vec2 Center;
uniform vec2 Direction;
uniform float Mode;
uniform float Gain;
uniform float Aspect;

in vec2 texCoord;
out vec4 fragColor;

vec2 safeUv(vec2 p) {
    return clamp(p, vec2(0.001), vec2(0.999));
}

void main() {
    vec2 p = texCoord - Center;
    vec2 a = vec2(p.x * Aspect, p.y);
    vec2 axis = length(Direction) > 0.08 ? normalize(Direction) : normalize(vec2(1.0, 0.35));
    float radius = length(a);

    float peripheral = smoothstep(0.18, 0.65, radius);
    vec2 shift = p * (0.023 * Gain * peripheral);
    vec2 uv = texCoord + shift;
    if (Mode == 2.0) {
        vec2 streak = axis * (0.018 * Gain * peripheral);
        vec3 base = texture(DiffuseSampler, safeUv(uv)).rgb;
        vec3 forward = texture(DiffuseSampler, safeUv(uv + streak)).rgb;
        vec3 back = texture(DiffuseSampler, safeUv(uv - streak)).rgb;
        fragColor = vec4(base * 0.52 + (forward + back) * 0.24, 1.0);
    } else {
        vec2 fringe = p * (0.015 * Gain * peripheral);
        fragColor = vec4(texture(DiffuseSampler, safeUv(uv + fringe)).r,
                         texture(DiffuseSampler, safeUv(uv)).g,
                         texture(DiffuseSampler, safeUv(uv - fringe)).b, 1.0);
    }
}
