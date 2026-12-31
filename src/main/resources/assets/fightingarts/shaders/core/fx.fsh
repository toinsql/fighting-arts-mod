#version 150

// One material for every combat effect. The colour always comes from a ramp, the shapes from the atlas or from the
// noise sheet, and everything is snapped to a texel grid so that it belongs next to the blocks.
//   col: r ramp row, g light of the place, b shade shift (.5 = none), a opacity
//   par: x how far it has dissolved, y width of the strip in blocks
//   kind: x material, y seed

uniform sampler2D Sampler0; // shapes
uniform sampler2D Sampler1; // noise: r clouds, g cell borders, b bristles, a grain
uniform sampler2D Sampler2; // ramps
uniform sampler2D Sampler3; // depth of the scene
uniform mat4 ProjMat;
uniform vec2 ScreenSize;
uniform float Time;
uniform float Mask;

in vec2 uv;
in vec4 col;
in vec2 par;
in vec3 nor;
in vec3 pos;
flat in ivec2 kind;

out vec4 fragColor;

const float TEXELS = 16.0;

vec3 ramp(float v) {
    return texture(Sampler2, vec2(clamp(v + (col.b - .5) * 2.0, .008, .992), (floor(col.r * 255.0 + .5) + .5) / 64.0)).rgb;
}

vec4 noise(vec2 p) {
    return texture(Sampler1, p);
}

float away(float depth) {
    return ProjMat[3][2] / (depth * 2.0 - 1.0 + ProjMat[2][2]);
}

float soft(float range) {
    float back = away(texture(Sampler3, gl_FragCoord.xy / ScreenSize).r);
    return clamp((back - away(gl_FragCoord.z)) / range, 0.0, 1.0);
}

void main() {
    int m = kind.x;
    float seed = float(kind.y) * .0137;
    float gone = par.x;
    float v = 0.0, a = 1.0, light = 0.0;

    if (m == 0 || m == 12) {                        // drawing from the atlas, 12 lies on the floor
        vec4 t = texture(Sampler0, uv);
        if (t.a < .3 || t.b < gone) discard;
        v = t.r;
        if (gone > .01 && t.b < gone + .07) v = min(1.0, v + .25 * t.g + .06);
        light = t.g;
        a = m == 0 ? soft(.18) : 1.0;
    } else if (m == 1) {                            // wake of a blade: u in blocks, v from the hollow to the edge
        float w = max(par.y, .02);
        vec2 g = (floor(vec2(uv.x, uv.y * w) * TEXELS) + .5) / TEXELS;
        float y = clamp(g.y / w, 0.0, 1.0);
        vec4 n = noise(vec2(g.x * .11 + seed - Time * .35, y * .62 + seed * 3.1));
        vec4 n2 = noise(vec2(g.x * .27 + seed, g.y * .27 - seed));
        float line = n.b * .72 + n2.r * .28;
        float keep = line * .55 + y * .62;
        if (keep < .36 + gone * .92) discard;
        float rim = step(w - g.y, 1.25 / TEXELS);
        float body = smoothstep(.10, .96, y);
        v = .16 + .56 * body + (line - .5) * .46;
        v = max(v, step(.80, line) * (.52 + .34 * body));
        v = max(v, rim);
        if (keep < .42 + gone * .92) v = min(v, .20 + .3 * body);
        light = .28 + .72 * max(rim, smoothstep(.5, 1.0, v));
        a = .80 + .20 * step(.6, v);
    } else if (m == 2) {                            // ring of pressure: u in blocks, v across
        float w = max(par.y, .02);
        vec2 g = (floor(vec2(uv.x, uv.y * w) * TEXELS) + .5) / TEXELS;
        float y = clamp(g.y / w, 0.0, 1.0);
        vec4 n = noise(vec2(g.x * .10 + seed, y * .30 + seed));
        float cut = noise(vec2(g.x * .055 + seed * 5.0, seed)).r;
        if (cut < gone * 1.05 || n.b * .5 + y * .7 < .40 + gone * .4) discard;
        float rim = step(w - g.y, 1.2 / TEXELS);
        v = max(rim, .34 + .52 * y * (.6 + .6 * n.b));
        light = .4 + .6 * rim;
        a = soft(.12);
    } else if (m == 3) {                            // streak: u from tail to head, v across
        float y = abs(uv.y * 2.0 - 1.0);
        float k = 1.0 - y;
        v = clamp(.30 + .55 * k + .42 * uv.x * uv.x * k, 0.0, 1.0);
        if (k < gone) discard;
        light = 1.0;
        a = smoothstep(0.0, .22, uv.x);
    } else if (m == 4) {                            // lightning: u in blocks, v across
        float w = max(par.y, .02);
        float y = abs((floor(uv.y * w * TEXELS * 2.0) + .5) / (w * TEXELS * 2.0) * 2.0 - 1.0);
        float n = noise(vec2(floor(uv.x * TEXELS) / TEXELS * .21 + seed, floor(Time * 24.0) * .173)).a;
        float thin = 1.0 - gone * .92;
        if (y > (.62 + .38 * n) * thin || n < gone * .8 - .35) discard;
        y /= thin;
        v = y < .26 + .12 * n ? 1.0 - .2 * gone : y < .58 ? .74 : .42;
        light = 1.0;
        a = y < .60 ? 1.0 : .62;
    } else if (m == 5) {                            // beam: u in blocks, v across
        float w = max(par.y, .02);
        vec2 g = (floor(vec2(uv.x, uv.y * w) * TEXELS) + .5) / TEXELS;
        float y = abs(g.y / w * 2.0 - 1.0);
        vec4 n = noise(vec2(g.x * .06 - Time * 1.7 + seed, g.y * .22 + seed));
        vec4 n2 = noise(vec2(g.x * .16 - Time * 2.9, g.y * .4 + seed));
        float k = 1.0 - y + (n.b - .5) * .55;
        if (k < .16 + gone * 1.1 || n2.r < gone * 1.1 - .1) discard;
        v = clamp(.10 + k * .92 + (n2.b - .5) * .35, 0.0, 1.0);
        if (y < .22 + .10 * n.r) v = 1.0;
        light = smoothstep(.25, .7, v);
        a = .72 + .28 * smoothstep(.2, .6, k);
    } else if (m == 6) {                            // water: u in blocks, v around
        float w = max(par.y, .05);
        vec2 g = (floor(vec2(uv.x, uv.y * w) * TEXELS) + .5) / TEXELS;
        vec3 n3 = normalize(nor);
        vec3 eye = normalize(pos);
        float rim = 1.0 - abs(dot(n3, eye));
        vec4 n = noise(vec2(g.x * .13 - Time * .55 + seed, g.y * .30 + Time * .06));
        vec4 n2 = noise(vec2(g.x * .22 - Time * .85, g.y * .5 - seed));
        float shade = dot(n3, normalize(vec3(.35, .85, .25))) * .5 + .5;
        v = .16 + .44 * shade + (n.b - .5) * .30;
        float foam = step(.66, n.g * .62 + n2.r * .42 + rim * .16);
        v = max(v, foam * .92);
        v = max(v, step(.72, rim + (n2.a - .5) * .30) * .96);
        if (n.r * .6 + n2.a * .4 < gone * 1.08 - .04) discard;
        light = .12 + .55 * step(.86, v);
        a = .90 + .10 * foam;
    } else if (m == 7) {                            // bubble of pressure
        vec3 n3 = normalize(nor);
        float rim = 1.0 - abs(dot(n3, normalize(pos)));
        vec4 n = noise(vec2(floor(uv.x * 90.0) / 90.0 + seed, floor(uv.y * 46.0) / 46.0 + Time * .05));
        float k = rim + (n.r - .5) * .22;
        if (k < .58 || n.a < gone * 1.05) discard;
        v = k > .86 ? 1.0 : k > .74 ? .74 : .5;
        light = 1.0;
        a = k > .74 ? 1.0 : .45;
    } else if (m == 8) {                            // front that runs over the ground, uv from -1 to 1
        vec2 g = (floor(uv * par.y * TEXELS) + .5) / (par.y * TEXELS);
        float r = length(g);
        float ang = atan(g.y, g.x) / 6.2831853;
        vec4 n = noise(vec2(ang * 3.0 + seed, r * .35 - gone * .5));
        vec4 n2 = noise(g * .6 + seed);
        float front = .30 + .66 * gone;
        float d = front - r + (n.b - .5) * .10;
        float wide = mix(.34, .10, gone);
        if (d < 0.0 || d > wide || n.b * .6 + n2.r * .4 < d / wide * .55 + smoothstep(.55, 1.0, gone) * .75) discard;
        v = d < wide * .16 ? 1.0 : .82 - d / wide * .62 + (n.b - .5) * .25;
        light = .35 + .65 * step(.9, v);
        a = 1.0 - smoothstep(.75, 1.0, gone) * .6;
    } else if (m == 9) {                            // solid: bark, crystal, scales; b holds the light of the face
        float w = max(par.y, .05);
        vec2 g = (floor(vec2(uv.x, uv.y * w) * TEXELS) + .5) / TEXELS;
        vec4 n = noise(g.yx * vec2(.40, .16) + seed);
        vec4 n2 = noise(g * .32 + seed);
        float shade = dot(normalize(nor), normalize(vec3(.35, .85, .25))) * .5 + .5;
        v = .18 + .46 * shade + (n.b - .5) * .34 + step(.80, n2.g) * -.14;
        if (n2.r * .6 + n.a * .4 < gone * 1.08 - .04) discard;
        if (gone > .02 && n2.r * .6 + n.a * .4 < gone * 1.08 + .03) v = .9;
    } else if (m == 10) {                           // cut crystal
        vec3 n3 = normalize(nor);
        vec2 g = (floor(uv * TEXELS) + .5) / TEXELS;
        vec4 n = noise(g * .21 + seed);
        float shade = dot(n3, normalize(vec3(.35, .85, .25))) * .5 + .5;
        float rim = 1.0 - abs(dot(n3, normalize(pos)));
        v = .30 + .48 * shade + step(.86, n.g) * .24 + (n.r - .5) * .16;
        if (par.y < 1.0 / TEXELS) v = 1.0;
        if (n.a < gone * 1.05) discard;
        light = .25 + .5 * step(.8, v);
        a = .92;
    } else if (m == 13) {                           // wall of a silence: staves that turn on a sphere, uv in turns, par.y the radius
        vec3 n3 = normalize(nor);
        float away2 = abs(dot(n3, normalize(pos)));
        float rim = 1.0 - away2;
        float high = uv.y * par.y * 3.1416;                 // blocks from the top along the wall
        float ring = sin(uv.y * 3.1416) * par.y * 6.2832;   // length of this circle of latitude
        vec2 g = vec2(floor(uv.x * 512.0) / 512.0, floor(high * 8.0) / 8.0);
        vec4 n = noise(vec2(g.x * 2.0 + seed + Time * .008, g.y * .09 - Time * .012));
        vec4 n2 = noise(vec2(g.x * 6.0 - Time * .015, g.y * .23 + seed));
        // Five lines to a stave, a wide gap, and again. Every second stave turns the other way.
        float band = floor(high / 4.5), y = high - band * 4.5;
        float turnw = Time * (mod(band, 2.0) < .5 ? .010 : -.013);
        float line = 0.0;
        for (int i = 0; i < 5; i++) line = max(line, step(abs(y - 1.0 - float(i) * .45), .055));
        line *= step(.18, fract((uv.x + turnw) * 9.0 + band * .37));
        // Notes of the atlas sit on the lines.
        float cells = floor(max(ring, 6.0) / 3.2);
        float at = (uv.x + turnw) * cells;
        vec2 q = vec2(fract(at) * 3.2, (y - 1.0) / 1.8);
        float note = 0.0;
        if (q.x < 1.3 && q.y > -.2 && q.y < 1.1 && fract(sin(floor(at) * 12.9 + band * 4.1) * 43.7) > .45) {
            float which = floor(fract(sin(floor(at) * 7.3 + band) * 91.7) * 4.0);
            vec4 t = texture(Sampler0, vec2((384.0 + which * 32.0 + clamp(q.x / 1.3, .02, .98) * 32.0) / 1024.0, (592.0 + clamp((q.y + .2) / 1.3, .02, .98) * 32.0) / 1024.0));
            note = step(.3, t.a) * (.5 + .5 * t.r);
        }
        float film = .16 + .20 * n.r + .55 * smoothstep(.45, 1.0, rim);
        float vein = step(.80, n2.g * .75 + n.r * .3);
        float foot = 1.0 - smoothstep(0.0, .9, soft(1.4)); // bright where the wall meets the ground and whoever stands in it
        if (n.a < gone * 1.05) discard;
        v = clamp(film + vein * .18 + line * .42 + note * .62 + foot * .55, 0.0, 1.0);
        light = max(max(note, line * .7), max(foot, smoothstep(.80, 1.0, rim))) * .85;
        a = clamp(.30 + .34 * smoothstep(.35, 1.0, rim) + .10 * vein + .34 * line + .65 * note + .5 * foot, 0.0, .95);
    } else if (m == 14) {                           // rift: a wound in the air. uv from 0 to 1, par.y its length in blocks, nor.x the root of half its width over that, nor.y teeth
        float long_ = max(par.y, .02), wide = max(nor.x * nor.x * long_, .004);
        float cellsz = clamp(long_ / 160.0, 1.0 / TEXELS, .16);
        vec2 g = (floor(vec2((uv.x - .5) * long_, (uv.y - .5) * 2.0 * wide) / cellsz) + .5) * cellsz;
        float x = g.x / long_ * 2.0;
        float body = pow(max(0.0, 1.0 - x * x), .72);
        vec4 n = noise(vec2(g.x / max(long_, 3.0) * .9 + seed, .37 + seed * 3.0));
        float tooth = abs(fract(g.x / clamp(long_ * .055, .35, 2.2) + seed * 7.0 + step(0.0, g.y) * .5) * 2.0 - 1.0);
        float edge = wide * body * (.80 + .28 * n.r) * (1.0 - nor.y * .42 * tooth) * (1.0 - gone);
        float d = edge - abs(g.y);
        if (d < 0.0) discard;
        float rim = clamp(wide * .16, 1.2 * cellsz, .34);
        vec2 swirl = vec2(g.x * .10 / max(wide, .3) - Time * .22, g.y * .20 / max(wide, .3) + seed) + (n.gr - .5) * .12;
        vec4 c1 = noise(swirl);
        vec4 c2 = noise(swirl * 2.3 + vec2(Time * .13, -Time * .07));
        float deep = .05 + .22 * c1.r + .20 * step(.70, c2.g) + .34 * step(.885, c1.b * .5 + c2.r * .5);
        float glow = 1.0 - smoothstep(0.0, rim * 3.4, d);
        v = max(deep, .30 + .52 * glow * glow);
        if (glow < .25) v = deep;
        if (d < rim) v = d < rim * .45 ? 1.0 : .86;
        light = max(step(d, rim), glow * glow * .8);
        a = .97;
    } else {                                        // hard edged light, v across: pillars and thin lines
        float y = abs(uv.y * 2.0 - 1.0);
        vec4 n = noise(vec2(floor(uv.x * TEXELS) / TEXELS * .09 - Time * .9, floor(uv.y * 24.0) / 24.0 * .4 + seed));
        float k = 1.0 - y;
        if (k * .8 + n.b * .4 < .22 + gone) discard;
        v = .35 + .65 * k * (.6 + .6 * n.b);
        light = 1.0;
        a = .55 + .45 * step(.7, v);
    }

    light *= step(.994, col.g);                      // what takes the light of the place does not shine
    float near = length(pos);                        // nothing may cover the eyes of who is inside of it, smoke least of all
    a *= col.a * mix(smoothstep(.70, 1.90, near), smoothstep(.30, 1.25, near), light);
    if (a < .004) discard;
    vec3 c = ramp(v);
    if (Mask > .5) {
        fragColor = vec4(c * a * light * smoothstep(.35, 1.0, v) * col.g, a * (1.0 - light * .7));
        return;
    }
    c *= mix(col.g, 1.0, light);
    fragColor = vec4(c * a, a * (1.0 - .45 * light * step(.7, v)));
}
