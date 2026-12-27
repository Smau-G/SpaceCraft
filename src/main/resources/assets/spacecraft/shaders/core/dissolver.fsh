#version 150
#moj_import <spacecraft:cubo.glsl>
// Perto da borda dos chunks o chao real troca, quadrado por quadrado, pelo globo pintado que ja estava atras.
uniform sampler2D Sky;
uniform sampler2D Solid;  // profundidade do que ja foi desenhado
uniform mat4 SkyMat;
uniform vec4 Ground;     // (livre), inicio, fim, forca
uniform vec2 CamCell;
in vec3 dir;
out vec4 fragColor;
void main() {
    vec3 d = normalize(dir);
    if (d.y > -0.002) discard;
    float depth = texelFetch(Solid, ivec2(gl_FragCoord.xy), 0).r;
    if (depth >= 1.0) discard;
    // distancia do ponto que esta mesmo ali, e nao de um chao plano: morro, casa e nave ficam inteiros
    float z = depth * 2.0 - 1.0;
    vec4 a = SkyMat * vec4(d, 0.0), b = SkyMat * vec4(0.0, 0.0, 0.0, 1.0);
    float t = (z * b.w - b.z) / (a.z - z * a.w);
    vec2 s = d.xz * t, cell = floor((s + CamCell) / 4.0), big = floor(cell / 4.0);
    float at = length((cell + 0.5) * 4.0 - CamCell);
    float k = smoothstep(Ground.y, Ground.z, at) * Ground.w;
    if (hash(vec3(cell, 1.0)) * 0.6 + hash(vec3(big, 4.0)) * 0.4 >= k) discard;
    fragColor = vec4(texelFetch(Sky, ivec2(gl_FragCoord.xy), 0).rgb, 1.0);
    gl_FragDepth = depth;
}
