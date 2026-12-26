#version 150
#moj_import <spacecraft:ar.glsl>
#moj_import <spacecraft:hospede.glsl>
uniform float Behind;
in vec4 color;
in vec3 dir;
out vec4 fragColor;
void main() {
    vec4 c = vec4(color.rgb * color.a, color.a);
    fragColor = Behind > 0.5 ? throughHost(c, normalize(dir)) : c;
}
