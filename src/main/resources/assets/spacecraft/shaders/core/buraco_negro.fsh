#version 150
#moj_import <spacecraft:cubo.glsl>
uniform sampler2D Map;
uniform sampler2D Scene;  // o ceu ja pintado: estrelas e planetas atras do buraco tambem se dobram
uniform mat4 SkyMat;
uniform float Live;       // 1 = usar Scene
uniform float MapN;
uniform vec3 BodyC;
uniform vec4 BodyGeo;
uniform vec3 RingN;
uniform vec2 Disk;       // dentro e fora, em raios do horizonte
uniform float Edge;      // cosseno do angulo onde o efeito termina
uniform float Time;
in vec3 dir;
out vec4 fragColor;

vec4 disk(vec3 p, vec3 d) {
    float r = length(p);
    if (r < Disk.x || r > Disk.y) return vec4(0.0);
    vec3 u = normalize(cross(RingN, vec3(0.31, 0.2, 0.9))), v = cross(RingN, u);
    float x = (r - Disk.x) / (Disk.y - Disk.x), th = atan(dot(p, v), dot(p, u));
    // gira mais rapido perto do centro; dois tempos alternados para nao enrolar
    float w = 1.9 / pow(r / Disk.x, 1.5), ta = mod(Time, 40.0), tb = mod(Time + 20.0, 40.0), k = abs(ta / 20.0 - 1.0);
    float band = floor(x * 44.0);
    float g = 0.0;
    for (int i = 0; i < 2; i++) {
        float a = th - w * (i == 0 ? ta : tb);
        vec2 q = vec2(cos(a), sin(a));
        q = floor(q * 26.0 + 0.5) / 26.0;
        float s = noise3(vec3(q * 2.2, band * 0.37 + float(i) * 31.0)) * 0.6 + noise3(vec3(q * 6.0, band * 0.9 + 50.0)) * 0.4;
        g += s * (i == 0 ? 1.0 - k : k);
    }
    g = 0.22 + 1.10 * smoothstep(0.25, 0.72, g) + 0.18 * (hash(vec3(band, 2.0, 7.0)) - 0.5);
    float body = smoothstep(0.0, 0.05, x) * pow(1.0 - x, 1.5) * (0.82 + 0.35 * step(0.5, hash(vec3(floor(x * 11.0), 8.0, 1.0))));
    float spin = dot(normalize(cross(RingN, p)), -d);
    float i = g * body * (1.0 + 0.40 * spin) * 1.55;
    i = floor(i * 13.0 + 0.5) / 13.0;
    vec3 c = i < 0.35 ? mix(vec3(0.16, 0.035, 0.01), vec3(0.80, 0.30, 0.07), i / 0.35)
           : i < 0.8 ? mix(vec3(0.80, 0.30, 0.07), vec3(1.0, 0.72, 0.33), (i - 0.35) / 0.45)
           : mix(vec3(1.0, 0.72, 0.33), vec3(1.0, 0.97, 0.87), min((i - 0.8) / 0.5, 1.0));
    float a = clamp(i * 1.9, 0.0, 0.97);
    return vec4(c * a, a);
}

#moj_import <spacecraft:ceu_vivo.glsl>

void main() {
    vec3 d0 = normalize(dir), d = onGrid(d0, BodyC, BodyGeo.z);
    float dist = BodyGeo.x, b = dot(d, BodyC);
    vec3 q = d * b - BodyC;          // do centro ate o ponto mais proximo, em dist
    float imp = length(q) * dist, far = max(Disk.y * 1.6, 24.0);
    // pula direto para a esfera onde a curva importa
    float start = dist > far ? dist * b - sqrt(max(far * far - imp * imp, 0.0)) : 0.0;
    vec3 p = d * start - BodyC * dist, vel = d;
    vec3 L = cross(p, vel);
    float h2 = dot(L, L), glow = 0.0;
    vec4 acc = vec4(0.0);
    bool eaten = false;
    for (int i = 0; i < 110; i++) {
        float r = length(p);
        if (r < 1.0) { eaten = true; break; }
        if (r > far + 1.0 && dot(p, vel) > 0.0) break;
        float dt = clamp(0.10 * r, 0.035, 2.0);
        vec3 np = p + vel * dt;
        vec3 nv = vel - 1.5 * h2 * np / pow(dot(np, np), 2.5) * dt;
        float s0 = dot(p, RingN), s1 = dot(np, RingN);
        if (s0 * s1 < 0.0) {
            vec4 k = disk(mix(p, np, s0 / (s0 - s1)), normalize(vel));
            acc += k * (1.0 - acc.a);
            if (acc.a > 0.985) break;
        }
        glow += dt * exp(-abs(s1) * 1.7) * smoothstep(Disk.y, Disk.x, r) * smoothstep(1.2, 2.6, r) * (1.0 - acc.a);
        p = np;
        vel = nv;
    }
    vec3 back = vec3(0.0);
    if (!eaten) {
        float keep = smoothstep(Edge, mix(Edge, 1.0, 0.35), b);
        vec3 e = normalize(mix(d0, normalize(vel), keep));
        back = liveSky(e);
        // anel de fotons
        float ph = exp(-pow((imp - 2.63) / 0.055, 2.0));
        back += vec3(1.0, 0.86, 0.6) * floor(ph * 4.0 + 0.4) / 4.0 * 0.9;
    }
    vec3 c = acc.rgb + back * (1.0 - acc.a) + vec3(1.0, 0.5, 0.18) * floor(min(glow * (eaten ? 0.018 : 0.055), 0.5) * 26.0 + 0.5) / 26.0;
    float a = smoothstep(Edge, mix(Edge, 1.0, 0.12), b);
    fragColor = vec4(c * a, a);
}
