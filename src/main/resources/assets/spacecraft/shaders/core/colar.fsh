#version 150
uniform sampler2D Sky;
uniform float Alpha;
in vec3 dir;
out vec4 fragColor;
void main() { fragColor = vec4(texelFetch(Sky, ivec2(gl_FragCoord.xy), 0).rgb, Alpha); }
