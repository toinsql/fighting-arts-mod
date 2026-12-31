#version 150

// Impact frames: every plate is one drawing in ink and paper, made from a still of the scene and the shapes of the
// bodies in it. a = place on the screen measured from the contact, with the height of the screen as 1.
uniform sampler2D DiffuseSampler;
uniform sampler2D BodySampler;
uniform sampler2D HandSampler;
uniform vec2 Center;
uniform vec2 Direction;
uniform vec3 Tint;
uniform float Plate;
uniform float Seed;
uniform float Blade;
uniform float Hand;
uniform float Aspect;
uniform float Gain;
uniform float Zoom;

in vec2 texCoord;
out vec4 fragColor;

const float TAU = 6.2831853;

float hash(float n, float s) {
    vec3 p = fract(vec3(n * 0.1031, s * 0.1030, (n + s) * 0.0973) + 0.137);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

vec2 inside(vec2 p) { return clamp(p, vec2(0.001), vec2(0.999)); }

// The still is seen from closer in most drawings. The rays keep their size.
vec2 screen(vec2 a) { return inside(Center + vec2(a.x / Aspect, a.y) / Zoom); }

float luma(vec2 uv) { return dot(texture(DiffuseSampler, inside(uv)).rgb, vec3(0.2126, 0.7152, 0.0722)); }

// How bright the whole still is, so that night and day give the same drawing.
float level() {
    float sum = 0.0;
    for (int i = 0; i < 16; i++) sum += luma(vec2(float(i % 4) + 0.5, float(i / 4) + 0.5) / 4.0);
    return clamp(sum / 16.0, 0.04, 0.72);
}

// 1 on a fighter, 2 on whoever stands near the contact, 1 on the hands of the first person view.
float body(vec2 uv) {
    vec4 m = texture(BodySampler, inside(uv));
    float hand = Hand > 0.5 && texture(HandSampler, inside(uv)).r < 0.9999 ? 1.0 : 0.0;
    return max(m.r > 0.5 ? 1.0 : 0.0, max(m.g > 0.5 ? 2.0 : 0.0, hand));
}

// One uneven tooth for each of n parts of the turn. Zero at the joints, so the circle closes.
float tooth(float turn, float n, float s) {
    float x = turn * n, i = mod(floor(x), n), f = fract(x);
    float top = 0.25 + 0.5 * hash(i, s + 7.0), h = hash(i, s);
    return h * h * min(f / top, (1.0 - f) / (1.0 - top));
}

float hair(float turn, float s) {
    return 0.62 * tooth(turn, 41.0, s) + 0.34 * tooth(turn, 97.0, s + 3.0) + 0.22 * tooth(turn, 211.0, s + 5.0);
}

// Thin rays of the pen, a few pixels wide at any distance.
bool ray(float turn, float r, float n, float share, float wide, float s) {
    float x = turn * n, i = mod(floor(x), n);
    float h = hash(i, s + 11.0);
    if (h > share) return false;
    float d = abs(fract(x) - 0.3 - 0.4 * hash(i, s + 13.0)) / n * TAU * r;
    return d < wide * (0.35 + 0.65 * hash(i, s + 17.0));
}

float cell(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i.x + i.y * 57.0, Seed), b = hash(i.x + 1.0 + i.y * 57.0, Seed);
    float c = hash(i.x + (i.y + 1.0) * 57.0, Seed), d = hash(i.x + 1.0 + (i.y + 1.0) * 57.0, Seed);
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float cloud(vec2 p) { return cell(p) * 0.55 + cell(p * 2.3 + 9.0) * 0.3 + cell(p * 5.1 + 23.0) * 0.15; }

// The shape of the bodies, torn away from the contact in teeth.
float torn(vec2 a, vec2 out_, float turn, float r, float reach) {
    float pull = reach * hair(turn, Seed + 2.0) * smoothstep(0.0, 0.25, r) * (0.5 + r);
    return max(body(screen(a)), body(screen(a - out_ * pull)));
}

float contour(vec2 uv, float wide) {
    vec2 px = wide / vec2(textureSize(DiffuseSampler, 0));
    float x = luma(uv + vec2(px.x, 0.0)) - luma(uv - vec2(px.x, 0.0)), y = luma(uv + vec2(0.0, px.y)) - luma(uv - vec2(0.0, px.y));
    float m = abs(body(uv + px) - body(uv - px)) + abs(body(uv + vec2(px.x, -px.y)) - body(uv - vec2(px.x, -px.y)));
    return max(length(vec2(x, y)), m > 0.5 ? 1.0 : 0.0);
}

float silence(vec2 uv, bool glass) {
    vec2 a = (uv - 0.5) * vec2(Aspect, 1.0), along = normalize(vec2(0.86, 0.36));
    vec2 local = vec2(dot(a, along), dot(a, vec2(-along.y, along.x)));
    if (!glass) {
        float x = local.x * 0.5 + 0.5;
        float teeth = 0.030 * tooth(fract(x), 53.0, Seed) + 0.018 * tooth(fract(x), 131.0, Seed);
        return abs(local.y) < (0.026 + teeth) * (1.0 - smoothstep(0.2, 1.15, abs(local.x))) + 0.002
                || abs(local.y - 0.055 - local.x * 0.03) < 0.0035 || abs(local.y + 0.075 - local.x * 0.05) < 0.0025 ? 1.0 : 0.0;
    }
    if (abs(local.y) < 0.018) return 1.0;
    float r = length(a), n = atan(a.y, a.x) * 2.86479 + 9.0, i = floor(n);
    float edge = abs(fract(n) - 0.5 - (hash(i, 1.0) - 0.5) * 0.7 * r);
    if (edge < 0.012 / max(r, 0.08) && r > 0.05) return 1.0;
    float hoop = 0.16 + 0.11 * hash(i, 3.0), two = 0.38 + 0.16 * hash(i, 8.0);
    if (abs(r - hoop) < 0.0035 || abs(r - two) < 0.0045) return 1.0;
    // Every pane shows the scene a little out of its place.
    float pane = hash(i * 3.0 + (r > two ? 2.0 : r > hoop ? 1.0 : 0.0), 5.0);
    vec2 moved = uv + along * sign(local.y) * 0.03 + (pane - 0.5) * vec2(0.07, 0.06);
    bool light = luma(moved) > level() * (0.75 + pane * 0.9);
    return (body(moved) > 0.5) != light ? 1.0 : 0.0;
}

float ink(int plate, vec2 a, vec2 way) {
    vec2 uv = screen(a), side = vec2(-way.y, way.x);
    float r = length(a), turn = atan(a.y, a.x) / TAU + 0.5;
    vec2 out_ = a / max(r, 0.0001);
    float ahead = dot(out_, way);
    // The light at the contact eats into everything.
    bool spark = r < 0.012 + 0.10 * hair(turn, Seed + 21.0);

    if (plate == 1) return 1.0;
    if (plate == 2) return 0.0;

    if (plate == 3) {                       // The bodies alone on the paper
        if (spark) return 1.0;
        if (torn(a, out_, turn, r, 0.24) < 0.5) return 1.0;
        return body(uv) > 0.5 && luma(uv) > 0.06 + level() * 1.25 ? 1.0 : 0.0;
    }
    if (plate == 4) {                       // Bodies combed by the rays, and teeth from the border
        float ring = 0.47 + 0.14 * ahead + 0.46 * hair(turn, Seed + 31.0);
        if (spark) return 1.0;
        bool comb = ray(turn, r, 150.0, 0.62, 0.0052, Seed);
        if (torn(a, out_, turn, r, 0.10) > 0.5) return comb ? 1.0 : 0.0;
        return r > ring && !ray(turn, r, 230.0, 0.55, 0.0045, Seed + 4.0) ? 0.0 : 1.0;
    }
    if (plate == 5) {                       // The scene dragged into streaks
        if (spark) return 1.0;
        if (torn(a, out_, turn, r, 0.34) > 0.5) return ray(turn, r, 170.0, 0.18, 0.004, Seed) ? 1.0 : 0.0;
        float drag = 0.0;
        for (int i = 0; i < 8; i++) drag += luma(screen(a * (1.0 - 0.055 * float(i) * (0.4 + hash(floor(turn * 180.0), Seed)))));
        float light = drag / 8.0 / level();
        light += 0.9 * (hash(floor(turn * 130.0), Seed + 1.0) - 0.5) + 0.7 * (cloud(vec2(turn * 60.0, r * 2.0)) - 0.5);
        light -= smoothstep(0.10, 0.85, r) * (0.95 + 0.35 * ahead) - 0.75 * (1.0 - smoothstep(0.05, 0.42, r));
        return light > 0.72 ? 1.0 : 0.0;
    }
    if (plate == 6) {                       // The burst of ink by itself, long along the edge of a blade
        vec2 b = vec2(dot(a, way) / mix(1.0, 2.7, Blade), dot(a, side) * mix(1.0, 1.75, Blade));
        float rb = length(b), tb = atan(b.y, b.x) / TAU + 0.5;
        float edge = 0.105 + 0.052 * hash(floor(tb * 9.0), Seed) * (1.0 - abs(fract(tb * 9.0) - 0.5) * 2.0) + 0.58 * hair(tb, Seed + 41.0);
        if (rb < edge) return 0.0;
        vec2 g = b * 34.0, i = floor(g);
        float drop = hash(i.x + i.y * 91.0, Seed + 5.0);
        return rb < 0.42 && drop > 0.90 + rb * 0.2 && length(fract(g) - 0.5) < 0.42 * hash(i.y + i.x * 37.0, Seed) ? 0.0 : 1.0;
    }
    if (plate == 7) {                       // The negative: white bodies before a stain
        if (spark) return 1.0;
        float who = body(uv);
        if (who > 0.5) {
            float line = contour(uv, 1.6);
            return line > 0.055 + level() * 0.22 && line < 0.99 ? 0.12 : who > 1.5 ? 1.0 : 0.93;
        }
        vec2 stain = a - way * 0.10 + side * 0.05;
        float grow = cloud(stain * 7.0 + 40.0) * 0.52 + 0.20 * hair(turn, Seed + 51.0);
        if (length(stain * vec2(1.0, 1.15)) < 0.05 + grow) return 0.0;
        float dark = smoothstep(0.42, 1.02, r + 0.55 * hair(turn, Seed + 61.0));
        float fine = 0.90 + 0.10 * hash(floor(turn * 420.0), Seed);
        if (r > 0.44 && ray(turn, r, 300.0, dark * 1.3, 0.0065, Seed + 9.0)) return 0.0;
        return mix(fine, 0.22, dark * 0.85);
    }
    if (plate == 8) {                       // Black figures inside a white crown
        if (torn(a, out_, turn, r, 0.05) > 0.5) return spark ? 1.0 : 0.0;
        float crown = 0.40 + 0.06 * ahead + 0.62 * hair(turn, Seed + 71.0);
        if (r < crown) return 1.0;
        return contour(screen(a * (1.0 - 0.02 * hash(floor(turn * 200.0), Seed))), 1.3) > 0.10 + level() * 0.35 ? 1.0 : 0.0;
    }
    if (plate == 9) {                       // The whole scene in two tones, the bodies the other way round
        float who = body(uv), l = luma(uv), mid = level();
        bool line = contour(uv, 1.3) > 0.09 + mid * 0.3;
        if (who > 0.5) return line || l > mid * 1.5 + 0.05 ? 0.0 : 1.0;
        return (l > mid) != line ? 1.0 : 0.0;
    }
    if (plate == 10) {                      // Pen on paper
        float line = contour(uv, 1.2);
        return 1.0 - 0.92 * smoothstep(0.03 + level() * 0.08, 0.10 + level() * 0.35, line) * (body(uv) > 0.5 ? 1.0 : 0.45);
    }
    if (plate == 13 || plate == 14) {       // The end of a silence: the cut, and the scene in panes
        float cut = silence(texCoord, plate == 14);
        if (cut > 0.5) return 1.0;
        return plate == 13 && r > 0.55 + 0.5 * hair(turn, Seed) && ray(turn, r, 200.0, 0.5, 0.005, Seed) ? 1.0 : 0.0;
    }
    return 1.0;
}

// Light that rings in the lens: a long level streak, a short tall one, and a heart with four points.
vec3 star(vec2 a, float size) {
    vec2 q = abs(a) / size;
    float level_ = exp(-q.y * 70.0) * exp(-q.x * 1.7), tall = exp(-q.x * 80.0) * exp(-q.y * 5.0);
    float point = sqrt(q.x) * 0.72 + sqrt(q.y);
    float heart = exp(-point * point * 13.0);
    float light = level_ * 1.05 + tall * 0.75 + heart * 2.2;
    return Tint * light * 1.3 + vec3(smoothstep(0.55, 1.35, light));
}

void main() {
    vec2 a = vec2((texCoord.x - Center.x) * Aspect, texCoord.y - Center.y);
    vec2 way = length(Direction) > 0.12 ? normalize(Direction) : normalize(vec2(1.0, 1.5 * hash(Seed, 3.0) - 0.75));
    int plate = int(Plate + 0.5);
    vec3 scene = texture(DiffuseSampler, texCoord).rgb;
    if (plate == 0) fragColor = vec4(scene, 1.0);
    else if (plate == 11) fragColor = vec4(min(vec3(1.0), scene + star(a, 1.0)), 1.0);
    else if (plate == 12) fragColor = vec4(min(vec3(1.0), star(a, 1.35)), 1.0);
    else if (Gain < 0.999) {
        // The calm version: one still, no flash, the brightness of the scene stays.
        float grey = dot(scene, vec3(0.2126, 0.7152, 0.0722));
        fragColor = vec4(mix(vec3(grey), vec3(ink(plate, a, way)) * clamp(level() * 2.2, 0.25, 0.8), Gain), 1.0);
    } else fragColor = vec4(vec3(ink(plate, a, way)), 1.0);
}
