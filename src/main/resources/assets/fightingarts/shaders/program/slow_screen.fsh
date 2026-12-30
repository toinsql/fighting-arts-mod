#version 150

// Slow: the cold blue of a place where the time crawls. Blur: dizzy eyes. Drag: how much of the last picture stays.
uniform sampler2D DiffuseSampler;
uniform sampler2D TrailSampler;
uniform float Focus;
uniform float Slow;
uniform float Blur;
uniform float Drag;
uniform float Time;
uniform float Aspect;

in vec2 texCoord;
out vec4 fragColor;

vec3 take(vec2 p) {
    return texture(DiffuseSampler, clamp(p, vec2(.001), vec2(.999))).rgb;
}

void main() {
    vec2 p = texCoord - .5;
    float r = length(vec2(p.x * Aspect, p.y));
    // The whole picture breathes a little, more towards the border.
    vec2 uv = texCoord + p * (.010 * Slow * sin(Time * 1.1) * smoothstep(.1, .9, r));
    vec3 c = take(uv);
    if (Focus > .003) {
        float edge = smoothstep(.14, .68, r) * Focus;
        vec3 sum = c;
        for (int i = 1; i <= 12; i++) {
            float n = float(i);
            vec2 disk = vec2(cos(n * 2.39996) / Aspect, sin(n * 2.39996)) * sqrt(n / 12.);
            sum += take(uv + edge * (.009 * disk + p * (n - 6.5) * .005));
        }
        c = mix(c, sum / 13., smoothstep(.0, .35, edge));
        c = mix(c, vec3(.015, .105, .085), .32 * edge * edge);
    }
    if (Blur > .003) {
        vec2 sway = vec2(sin(Time * 1.7), cos(Time * 1.3) * .6) * .012 * Blur;
        vec2 wide = vec2(.0085 / Aspect, .0085) * Blur;
        vec3 sum = c * 1.2;
        for (int i = 0; i < 10; i++) {
            float a = float(i) * 2.39996, d = sqrt((float(i) + .5) / 10.0);
            sum += take(uv + (i % 2 == 0 ? sway : -sway) + vec2(cos(a), sin(a)) * d * wide);
        }
        c = mix(c, sum / 11.2, min(1.0, Blur * 1.6));
        c = mix(c, vec3(dot(c, vec3(.21, .71, .08))), .35 * Blur);
        c *= 1.0 - .42 * Blur * smoothstep(.35, .95, r);
    }
    if (Slow > .003) {
        float edge = smoothstep(.12, .80, r);
        vec2 split = p * .010 * Slow * edge;
        c = vec3(mix(c.r, take(uv + split).r, .7), c.g, mix(c.b, take(uv - split).b, .7));
        float l = dot(c, vec3(.2126, .7152, .0722));
        vec3 cold = mix(vec3(.02, .06, .17), vec3(.74, .92, 1.0), smoothstep(0.0, .95, l));
        cold = mix(cold, c * vec3(.62, .86, 1.22), .42);
        c = mix(c, cold, .86 * Slow);
        c = mix(c, vec3(.05, .15, .38), .62 * Slow * smoothstep(.42, 1.02, r));
    }
    fragColor = vec4(mix(c, texture(TrailSampler, texCoord).rgb, Drag), 1.0);
}
