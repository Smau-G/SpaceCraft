#version 150
#moj_import <spacecraft:cubo.glsl>
// Ar quente: o que esta longe e rente ao horizonte treme, sobe e se espelha. Fontes proximas (lava, motores) entortam so o que esta atras delas.
uniform sampler2D Scene;
uniform sampler2D Depth;
uniform mat4 SkyMat;
uniform mat4 Sources;    // cada coluna: ponto em relacao a camera e forca
uniform vec4 Lens;       // m22 e m32 da projecao, forca do ambiente, segundos
uniform float Mist;      // distancia em que o ambiente ja treme por inteiro
in vec3 dir;
out vec4 fragColor;

float far(vec2 uv) {
    float z = texture(Depth, uv).r;
    return z > 0.99999 ? 1e6 : Lens.y / (z * 2.0 - 1.0 + Lens.x);
}

// quanto o ar neste raio treme; t = distancia do que se ve
float heat(vec3 d, float t) {
    float e = d.y, band = exp(-pow((e - 0.005) / (e > 0.0 ? 0.045 : 0.075), 2.0));
    float k = Lens.z * band * smoothstep(Mist * 0.12, Mist, t);
    for (int i = 0; i < 4; i++) {
        vec4 s = Sources[i];
        if (s.w <= 0.0) continue;
        float len = length(s.xyz);
        if (t < len - 0.8) continue;
        vec3 q = d * len - s.xyz;
        k += s.w * exp(-dot(q.xz, q.xz) / 9.0) * smoothstep(-0.8, 0.4, q.y) * exp(-max(q.y, 0.0) / 2.2);
    }
    return min(k, 1.3);
}

void main() {
    vec2 size = vec2(textureSize(Scene, 0)), uv = gl_FragCoord.xy / size;
    vec3 d = normalize(dir);
    float t = far(uv), k = heat(d, t);
    if (k < 0.01) discard;
    float az = atan(d.z, d.x), time = Lens.w;
    vec3 p = vec3(cos(az) * 26.0, d.y * 95.0 - time * 1.5, sin(az) * 26.0);
    vec2 w = vec2(noise3(p) - 0.5, noise3(p * vec3(1.0, 0.7, 1.0) + 37.0) - 0.5) + 0.5 * vec2(noise3(p * 2.7 + 11.0) - 0.5, noise3(p * 2.3 + 71.0) - 0.5);
    vec2 off = w * vec2(0.011 * size.y / size.x, 0.017) * k;
    vec3 c = vec3(0.0);
    float n = 0.0;
    for (int i = -1; i <= 1; i++) {
        vec2 q = clamp(uv + off * (1.0 + 0.35 * float(i)), vec2(0.001), vec2(0.999));
        // nada que esta na frente do ar quente vaza para dentro do tremor
        if (heat(d, far(q)) < k * 0.35) q = uv;
        c += texture(Scene, q).rgb;
        n += 1.0;
    }
    c /= n;
    // miragem: uma lamina de ceu deitada no chao, logo abaixo do horizonte
    float strong = smoothstep(0.45, 1.0, Lens.z) * smoothstep(-0.045, -0.02, d.y) * (1.0 - smoothstep(-0.008, -0.003, d.y)) * smoothstep(Mist * 0.4, Mist, t);
    if (strong > 0.0) {
        vec4 m = SkyMat * vec4(normalize(vec3(d.x, -d.y * 0.8 + w.y * 0.012, d.z)), 1.0);
        vec2 q = m.xy / m.w * 0.5 + 0.5;
        float patches = smoothstep(0.42, 0.62, noise3(vec3(cos(az) * 9.0, d.y * 160.0, sin(az) * 9.0 + time * 0.05)));
        if (m.w > 0.0 && q.x > 0.0 && q.x < 1.0 && q.y < 1.0 && far(q) > t * 0.9) c = mix(c, texture(Scene, q).rgb, strong * patches * 0.75);
    }
    fragColor = vec4(c, 1.0);
}
