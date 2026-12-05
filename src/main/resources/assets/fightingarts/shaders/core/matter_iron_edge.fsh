#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform vec4 IronSprite;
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
    vec4 iron = texture(Sampler0, texCoord0);
    if (iron.a < 0.1) discard;

    vec2 uv = (texCoord0 - IronSprite.xy) * IronSprite.zw;
    ivec2 pixel = ivec2(floor(clamp(uv, 0.0, 0.9999) * 16.0));
    int left = pixel.y == 9 ? 7 : 13 - pixel.y;
    int right = pixel.y < 2 ? 15 : 17 - pixel.y;
    bool cuttingEdge = pixel.y <= 9 && pixel.x >= left && pixel.x <= right;
    vec4 color = iron * vertexColor * ColorModulator;
    color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a);
    color *= lightMapColor;
    if (cuttingEdge) color = vec4(1.0);
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
