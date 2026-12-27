#version 150
#moj_import <spacecraft:ar.glsl>
#moj_import <spacecraft:hospede.glsl>
uniform float Behind;
uniform float Open;    // 0 = nuvem fechada entre o olho e o espaco
in vec4 color;
in vec3 dir;
out vec4 fragColor;
void main() {
    vec4 c = vec4(color.rgb * color.a, color.a) * Open;
    fragColor = Behind > 0.5 ? throughHost(c, normalize(dir)) : c;
}
