#version 150
#moj_import <spacecraft:cubo.glsl>
// Os dois mundos vistos do espaco: arcos entre eles, a costura em brasa no toque, a implosao e a onda.
// Posicoes em raios de um mundo, relativas a camera. Saida pre-multiplicada, por cima dos corpos ja pintados.
uniform vec3 A;
uniform vec3 B;
uniform vec4 Stage;   // progresso, parte do contato (0 a 1), segundos desde a implosao (-1 = ainda nao), tempo
in vec3 dir;
out vec4 fragColor;

const vec3 WHITE = vec3(1.0, 0.95, 0.86), GOLD = vec3(1.0, 0.66, 0.28), EMBER = vec3(0.86, 0.22, 0.07), DARK = vec3(0.32, 0.03, 0.03);
vec3 fire(float k) { return k < 0.33 ? mix(DARK, EMBER, k * 3.0) : k < 0.66 ? mix(EMBER, GOLD, k * 3.0 - 1.0) : mix(GOLD, WHITE, min(k * 3.0 - 2.0, 1.0)); }

float hitBall(vec3 c, float r, vec3 d) {
    float b = dot(c, d), h = r * r - dot(c - d * b, c - d * b);
    return h < 0.0 || b < 0.0 ? 1e9 : b - sqrt(h);
}
float fbm(vec3 p) { return noise3(p) * 0.55 + noise3(p * 2.1 + 7.0) * 0.28 + noise3(p * 4.3 + 3.0) * 0.17; }
void add(inout vec3 c, inout float a, vec3 e, float k) { c = c * (1.0 - k) + e * k; a = 1.0 - (1.0 - a) * (1.0 - k); }

void main() {
    vec3 mid = (A + B) * 0.5, md = normalize(mid), d = onGrid(normalize(dir), md, 0.0029);
    float t = Stage.w, near = length(mid);
    vec3 c = vec3(0.0);
    float a = 0.0;
    if (Stage.z < 0.0) {
        vec3 ax = normalize(B - A);
        float sep = length(B - A), gap = max(sep - 2.0, 0.0), touch = Stage.y;
        float ta = hitBall(A, 1.0, d), tb = hitBall(B, 1.0, d), th = min(ta, tb);
        // calor no chao dos dois, contado a partir do lado que olha para o outro
        if (th < 1e8) {
            vec3 q = d * th - (ta < tb ? A : B), n = q * (ta < tb ? 1.0 : -1.0);
            n = cellCenter(cellOf(n, 128.0), 128.0);
            float face = dot(n, ax), warm = smoothstep(0.7, 1.0, Stage.x);
            float edge = max(1.0 - sep * 0.5, 0.0), front = mix(1.02 - 0.22 * warm * (1.0 - smoothstep(0.0, 0.6, gap)), 1.0 - edge, step(0.0001, edge)) - touch * touch * 1.7;
            float rough = fbm(n * 5.0) - 0.5, k = (face - front) * 3.2 + rough * 0.9;
            float crack = 1.0 - smoothstep(0.0, 0.055, abs(fbm(n * 7.0 + 20.0) - 0.5));
            float web = crack * smoothstep(front - 0.55 - touch * 0.8, front + 0.1, face) * max(touch, warm * 0.8);
            k = clamp(max(k, web * 0.75), 0.0, 1.0);
            k = floor(k * 9.0 + 0.5) / 9.0;
            add(c, a, fire(k), smoothstep(0.05, 0.3, k));
        }
        // arcos de luz entre os dois, enquanto ha vao
        float s = dot(mid, d);
        if (gap > 0.0 && gap < 3.0) {
            // ponto do raio mais perto do eixo
            vec3 w = cross(ax, d);
            float m = dot(w, w), off = abs(dot(A, w)) / sqrt(max(m, 1e-5));
            float along = dot(cross(d, w), -A) / max(m, 1e-5);
            float h = (along - 1.0) / gap, depth = dot(d, A + ax * along);
            if (h > 0.0 && h < 1.0 && depth < th) {
                float bend = 0.0, k = 0.0;
                for (int i = 0; i < 5; i++) {
                    float f = float(i), life = fract(t * (0.5 + 0.13 * f) + f * 0.37), key = floor(t * (0.5 + 0.13 * f) + f * 0.37);
                    float x = (noise3(vec3(h * 5.0, key * 3.1, f * 9.0)) - 0.5) * 0.55 * sin(h * 3.1416) * (0.4 + gap) + (noise3(vec3(h * 21.0, key, f)) - 0.5) * 0.07;
                    k += exp(-pow((off - abs(x)) / 0.012, 2.0)) * (1.0 - life) * step(hash(vec3(key, f, 3.0)), 0.35 + 0.6 * smoothstep(0.7, 1.0, Stage.x));
                }
                k = floor(min(k, 1.0) * 5.0 + 0.4) / 5.0;
                add(c, a, mix(vec3(1.0, 0.45, 0.25), WHITE, k), k);
            }
        }
        // a costura: um anel em brasa onde as duas esferas se cortam, com luz que vaza dos lados
        if (Stage.x >= 0.93) {
            float rr = sqrt(max(1.0 - sep * sep * 0.25, 0.0)), den = dot(d, ax);
            float z = dot(mid, ax) / (abs(den) < 1e-4 ? 1e-4 : den);
            float lit = smoothstep(0.93, 1.0, Stage.x) * (0.25 + 0.75 * smoothstep(0.0, 0.08, touch));
            // jato no plano do choque
            if (z > 0.0 && z < th + 0.02) {
                vec3 q = d * z - mid;
                float r = length(q), an = atan(dot(q, cross(ax, vec3(0.0, 1.0, 0.0))), dot(q, normalize(cross(ax, cross(ax, vec3(0.0, 1.0, 0.0))))));
                float reach = 0.10 + 1.9 * sqrt(touch), ray = fbm(vec3(cos(an) * 6.0, sin(an) * 6.0, r * 2.2 - t * 1.6));
                float k = (1.0 - smoothstep(0.0, reach, r - rr)) * step(rr * 0.96, r) * (0.30 + 1.15 * ray) * lit;
                k = clamp(floor(k * 9.0 + 0.4) / 9.0, 0.0, 1.0);
                add(c, a, fire(k), k * 0.92);
            }
            float g = length(mid - d * max(s, 0.0)), glow = exp(-max(g - rr * 0.6, 0.0) * 1.5) * lit * (0.18 + 0.5 * touch);
            c += GOLD * floor(glow * 14.0 + bayer(floor(gl_FragCoord.xy / 2.0)) * 0.8) / 14.0;
            float white = smoothstep(0.80, 1.0, touch);
            c = mix(c, WHITE, white * exp(-max(g - 1.6, 0.0) * mix(3.0, 0.35, white)));
            a = max(a, white * exp(-max(g - 1.6, 0.0) * mix(3.0, 0.35, white)));
        }
    } else {
        // tudo vira uma bola branca que cai para dentro de si, some, e devolve uma onda
        float z = Stage.z, s = dot(mid, d), g = length(mid - d * max(s, 0.0));
        float flash = exp(-z * 0.55);
        float ball = 1.75 * pow(max(1.0 - z / 8.5, 0.0), 1.4) + 0.02;
        if (z < 9.0) {
            vec3 q = d * s - mid;
            vec3 u = normalize(cross(md, vec3(0.1, 1.0, 0.2))), w = cross(md, u);
            float an = atan(dot(q, w), dot(q, u));
            float swirl = fbm(vec3(cos(an + 2.2 / (g + 0.25) + z * 1.7) * 3.0, sin(an + 2.2 / (g + 0.25) + z * 1.7) * 3.0, g * 3.4 + z * 3.0));
            float body = 1.0 - smoothstep(ball * 0.80, ball * 1.15, g + (swirl - 0.5) * ball * 0.7);
            float arms = smoothstep(0.46, 0.72, swirl) * exp(-max(g - ball, 0.0) / (0.35 + ball * 0.8)) * smoothstep(0.4, 2.0, z);
            float k = clamp(body * (0.62 + 0.6 * swirl) + arms * 0.75, 0.0, 1.0);
            k = floor(k * 10.0 + 0.5) / 10.0;
            add(c, a, fire(k), min(k * 1.4, 1.0));
            c += GOLD * floor(exp(-max(g - ball, 0.0) / (0.4 + ball)) * 0.6 * 14.0 + bayer(floor(gl_FragCoord.xy / 2.0)) * 0.8) / 14.0;
        }
        // o instante em que nasce o buraco
        float born = z - 8.6;
        if (born > 0.0) {
            float peak = exp(-born * 2.2);
            c += WHITE * peak * (exp(-g * 0.55) + 0.25);
            a = max(a, peak * 0.8);
        }
        // duas ondas: uma no clarao do choque, outra no nascimento
        for (int i = 0; i < 2; i++) {
            float age = i == 0 ? z : born;
            if (age <= 0.0) continue;
            float r = age * (i == 0 ? 1.1 : 2.6) + 0.4, w = 0.05 + age * 0.05;
            float shell = exp(-pow((g - r) / w, 2.0)) * exp(-age * 0.16) * smoothstep(0.35, 0.6, fbm(normalize(d * s - mid) * 4.0 + age * 0.1) + 0.15);
            shell = floor(shell * 7.0 + 0.4) / 7.0;
            c += mix(EMBER, GOLD, shell) * shell * 0.7;
        }
        c = mix(c, WHITE, flash * (0.35 + 0.65 * exp(-g * 0.4)));
        a = mix(a, 1.0, flash * (0.35 + 0.65 * exp(-g * 0.4)));
    }
    fragColor = vec4(min(c, vec3(1.0)), clamp(a, 0.0, 1.0));
}
