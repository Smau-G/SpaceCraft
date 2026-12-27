#version 150
#moj_import <spacecraft:cubo.glsl>
uniform sampler2D Map;
uniform float MapN;
uniform float Open;
in vec3 dir;
out vec4 fragColor;
void main() { fragColor = vec4(fetchCell(Map, cellOf(dir, MapN), MapN, 0).rgb * Open, 1.0); }
