#version 150
#moj_import <spacecraft:cubo.glsl>
// Perto da borda dos chunks o chao real troca, quadrado por quadrado, pelo globo pintado que ja estava atras.
uniform sampler2D Sky;
uniform mat4 SkyMat;
uniform vec4 Ground;     // altura da camera sobre o chao, inicio, fim, forca
uniform vec2 CamCell;
in vec3 dir;
out vec4 fragColor;
void main() {
    vec3 d = normalize(dir);
    if (d.y > -0.002) discard;
    float t = Ground.x / -d.y;
    vec2 s = d.xz * t, cell = floor((s + CamCell) / 4.0), big = floor(cell / 4.0);
    float at = length((cell + 0.5) * 4.0 - CamCell);
    float k = smoothstep(Ground.y, Ground.z, at) * Ground.w;
    if (hash(vec3(cell, 1.0)) * 0.6 + hash(vec3(big, 4.0)) * 0.4 >= k) discard;
    fragColor = vec4(texelFetch(Sky, ivec2(gl_FragCoord.xy), 0).rgb, 1.0);
    vec4 p = SkyMat * vec4(d * max(t - 3.0 / -d.y, 0.1), 1.0);
    gl_FragDepth = clamp(p.z / p.w * 0.5 + 0.5, 0.0, 0.99999);
}
