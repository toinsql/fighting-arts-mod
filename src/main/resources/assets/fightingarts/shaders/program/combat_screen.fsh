#version 150

uniform sampler2D DiffuseSampler;
uniform vec3 DarkColor;
uniform vec3 LightColor;
uniform vec2 Center;
uniform vec2 Direction;
uniform float Style;
uniform float Mode;
uniform float Gain;
uniform float Aspect;

in vec2 texCoord;
out vec4 fragColor;

vec2 safeUv(vec2 p) {
    return clamp(p, vec2(0.001), vec2(0.999));
}

float luma(vec2 p) {
    return dot(texture(DiffuseSampler, safeUv(p)).rgb, vec3(0.2126, 0.7152, 0.0722));
}

float noise1(float n) {
    return fract(sin(n * 71.37 + 17.17) * 5437.791);
}

bool knife(vec2 p, vec2 start, vec2 tip, float width, float crest) {
    vec2 d = tip - start;
    vec2 offset = p - start;
    float t = dot(offset, d) / dot(d, d);
    float thickness = min(t / crest, (1.0 - t) / (1.0 - crest));
    return thickness > 0.0 && abs(dot(offset, normalize(vec2(-d.y, d.x)))) < width * thickness;
}

bool impactInk(vec2 uv, vec2 impact, vec2 axis) {
    vec2 local = vec2(dot(impact, axis), dot(impact, vec2(-axis.y, axis.x)));
    float r = length(local);
    float angle = atan(local.y, local.x);
    float phase = Style == 2.0 ? 0.63 : -0.18;
    float rays = (angle + 3.141593 + phase) * 4.297184;
    float i = floor(rays);
    float jitter = noise1(i + 11.0);
    float skew = fract(rays) - mix(0.25, 0.73, jitter) - (r - 0.45) * (jitter - 0.5) * 0.48;
    float start = mix(0.22, 0.68, noise1(i + 37.0));
    float tipWidth = (r - start) * mix(0.13, 0.40, jitter);
    bool spike = r > start && abs(skew) < tipWidth;
    bool bright = luma(uv) > 0.54 + 0.16 * smoothstep(0.14, 0.72, r);

    // White shards taper away from the contact. Ink wedges enter from the perimeter.
    if (spike) bright = noise1(i + 2.0) > 0.30;
    float fan = (angle + 3.141593) * 2.705634;
    float branch = floor(fan);
    float reach = mix(0.095, 0.32, noise1(branch + 9.0));
    float width = max(0.0, 1.0 - r / reach) * mix(0.10, 0.48, noise1(branch + 23.0));
    if (abs(fract(fan) - 0.48 + r * 0.18) < width) bright = true;

    bool slash = knife(local, vec2(-0.55, 0.07), vec2(0.68, -0.15), 0.035, 0.45)
              || knife(local, vec2(-0.18, -0.42), vec2(0.28, 0.49), 0.025, 0.43)
              || knife(local, vec2(-0.34, -0.17), vec2(0.07, 0.05), 0.017, 0.68);
    if (Style == 1.0) {
        slash = slash || knife(local, vec2(-0.81, -0.07), vec2(0.94, 0.035), 0.058, 0.49)
                     || knife(local, vec2(-0.25, 0.18), vec2(0.52, -0.28), 0.022, 0.42);
    } else if (Style == 2.0) {
        vec2 sweep = local - vec2(0.0, 0.38 * local.x * local.x);
        slash = slash || knife(sweep, vec2(-0.76, -0.12), vec2(0.74, 0.16), 0.047, 0.53)
                     || knife(sweep, vec2(-0.58, 0.18), vec2(0.70, -0.19), 0.024, 0.45);
    }
    return slash || bright;
}

// The end of a silence. Style 3: one cut from corner to corner. 4: the picture slips along it. 5: it breaks like glass.
bool silenceInk(vec2 uv, vec2 a, int step) {
    vec2 along = normalize(vec2(0.86, 0.36));
    vec2 local = vec2(dot(a, along), dot(a, vec2(-along.y, along.x)));
    if (step == 0) {
        bool cut = abs(local.y) < 0.030 * (1.0 - smoothstep(0.2, 1.1, abs(local.x))) + 0.002;
        bool thin = abs(local.y - 0.055 - local.x * 0.03) < 0.0035 || abs(local.y + 0.075 - local.x * 0.05) < 0.0025;
        return cut || thin || luma(uv) > 0.50 + abs(local.y) * 0.55;
    }
    float side = sign(local.y);
    vec2 slip = along * side * (step == 1 ? 0.035 : 0.055);
    vec2 moved = uv + vec2(slip.x / Aspect, slip.y);
    bool bright = luma(moved) > 0.42;
    if (abs(local.y) < (step == 1 ? 0.012 : 0.020)) return true;
    if (step == 2) {
        // Panes between cracks that run to the border
        float r = length(a), angle = atan(a.y, a.x);
        float n = angle * 2.86479 + 9.0;
        float i = floor(n);
        float edge = abs(fract(n) - 0.5 - (noise1(i) - 0.5) * 0.7 * r);
        if (edge < 0.012 / max(r, 0.08) && r > 0.05) return true;
        float hoop = 0.16 + 0.11 * noise1(i + 3.0), two = 0.38 + 0.16 * noise1(i + 8.0);
        if (abs(r - hoop) < 0.0035 || abs(r - two) < 0.0045) return true;
        float pane = noise1(i * 3.0 + (r > two ? 2.0 : r > hoop ? 1.0 : 0.0));
        bright = luma(moved + (pane - 0.5) * vec2(0.06, 0.05)) > 0.30 + pane * 0.34;
    }
    return bright;
}

// One still per school. Use the captured luma for the silhouette, then ink
// hard edges only. HUD, timing, accessibility toggle and freeze stay shared.
bool schoolInk(vec2 uv, vec2 a) {
    float r = length(a);
    float angle = atan(a.y, a.x + 0.000001);
    float grey = luma(uv);
    bool figure = grey > .45 + .18*smoothstep(.17,.67,r);
    if (Style == 6.0) {
        // Breaking wave and the barb of the spear.
        float spiral = fract(angle*.477465 + 1.88*r);
        float surf = abs(spiral-.5 + .027*sin(28.*angle+12.*r));
        bool foam = surf < .145*(1.-smoothstep(.04,.77,r)) || abs(surf-.193)<.012;
        vec2 v = vec2(abs(a.x),a.y);
        bool fang = knife(v,vec2(.006,-.10),vec2(.119,.101),.023,.75);
        return (r>.102 && foam) || fang || abs(a.x)<.014*max(0.,1.-2.*abs(a.y)) || figure;
    }
    if (Style == 7.0) {
        // Bent shards of the fault, tallest in the middle.
        float x = abs(a.x + .16*a.y);
        float column = floor(x*14.);
        float h = (.37+.24*noise1(column+4.))*max(0.,1.-1.45*x);
        float v = a.y+.13-.1*x;
        float gap = abs(fract(x*14.)-.5);
        bool basalt = v>0. && v<h && gap < .39*(1.-smoothstep(.62,1.,v/max(.0001,h)));
        float crack = a.y+.13-.1*x-.019*sin(31.*a.x)-.009*sin(79.*a.x);
        return (basalt && (gap>.31 || v>h*.65 || grey>.29)) || abs(crack)<.018 || figure;
    }
    if (Style == 8.0) {
        // Eight lancets of a rose window, with dark leading.
        float rose = abs(cos(4.*angle));
        float rim = abs(r-.34);
        float petal = abs(r-.08-.23*rose);
        if (rim<.026 || petal<.022) return rim<.011 || petal<.009;
        return figure || (r<.34 && r*.98<.09*rose) || (r>.37 && rose>.995);
    }
    if (Style == 9.0) {
        // Two opposing crescent blades.
        vec2 q = vec2(abs(a.x),a.y*sign(a.x));
        float outer = length(q-vec2(.041,-.018));
        float inner = length(q-vec2(-.042,.036));
        bool edge = outer<.34 && inner>.34;
        float seam = abs(abs(a.y)-.61*abs(a.x));
        return edge || seam<.025*max(0.,1.-1.62*r) || abs(outer-.363)<.004 || figure;
    }
    if (Style == 10.0) {
        // A single white brush stroke, flecks and a shifted silhouette.
        float y = a.y-.23*a.x+.056*a.x*a.x;
        float grain = noise1(floor(uv.x*170.));
        float w = .039*(1.-smoothstep(.05,.9,abs(a.x)))+.006*grain;
        if (abs(y)<w || abs(y-.047)<.003 || abs(y+.063)<.002) return true;
        return luma(uv+vec2(.021,-.008)*sign(y)) > .47+.29*abs(y);
    }
    // Broadside: three staggered muzzle flashes, each with its own rim.
    bool flash = false;
    for (int j=-1;j<=1;j++) {
        float i = float(j);
        vec2 q = a-vec2(i*.298,.05*i*i);
        float d = length(q);
        float spoke = abs(cos(5.*atan(q.y,q.x+.000001)+i*.83));
        float size = .17-.045*i*i;
        flash = flash || d < size*(.36+.77*pow(spoke,8.)) || abs(d-size)<.006;
    }
    return flash || figure;
}

void main() {
    vec2 p = texCoord - Center;
    vec2 a = vec2(p.x * Aspect, p.y);
    vec2 axis = length(Direction) > 0.08 ? normalize(Direction) : normalize(vec2(1.0, 0.35));
    float radius = length(a);

    if (Mode == 1.0) {
        if (Style >= 6.0) {
            fragColor = vec4(schoolInk(texCoord,a) ? LightColor : DarkColor, 1.0);
            return;
        }
        if (Style > 2.5) {
            fragColor = vec4(silenceInk(texCoord, texCoord * vec2(Aspect, 1.0) - vec2(Aspect, 1.0) * 0.5, int(Style - 2.5)) ? LightColor : DarkColor, 1.0);
            return;
        }
        fragColor = vec4(impactInk(texCoord, a, axis) ? LightColor : DarkColor, 1.0);
        return;
    }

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
