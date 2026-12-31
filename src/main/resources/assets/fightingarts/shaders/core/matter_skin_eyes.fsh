#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform sampler2D SceneColor;
uniform vec4 ColorModulator;
uniform float EyePower;
uniform float EyeMask;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec4 skin = texture(Sampler0, texCoord0);
    if (skin.a < 0.1) discard;
    ivec2 texel = ivec2(floor(texCoord0 * 64.0));
    bool eye = texel.y == 12 && ((texel.x >= 9 && texel.x <= 10) || (texel.x >= 13 && texel.x <= 14));
    if (EyeMask > 0.5) {
        if (!eye) discard;
        // Animated eyelids and accessories can cover the skin texels before the bloom pass.
        vec3 visible = texelFetch(SceneColor, ivec2(gl_FragCoord.xy), 0).rgb;
        float emission = smoothstep(0.74, 0.96, min(visible.r, min(visible.g, visible.b)));
        if (emission <= 0.0) discard;
        fragColor = vec4(vec3(EyePower * emission), 1.0);
    } else {
        vec4 color = skin * vertexColor * ColorModulator;
        color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
        color *= lightMapColor;

        if (eye) color.rgb = mix(color.rgb, vec3(1.0), EyePower);
        fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
    }
}
