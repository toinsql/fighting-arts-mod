#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 uv;
out vec4 col;
out vec2 par;
out vec3 nor;
out vec3 pos;
flat out ivec2 kind;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    uv = UV0;
    col = Color;
    par = vec2(float(UV2.x) / 1000.0, float(UV2.y) / 64.0);
    nor = Normal;
    pos = Position;
    kind = UV1;
}
