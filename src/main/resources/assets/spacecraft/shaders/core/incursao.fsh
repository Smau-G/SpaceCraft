#version 150
#moj_import <spacecraft:cubo.glsl>
// O ceu de um mundo em incursao: sangra em volta do outro mundo, racha a partir dele e pulsa quando os dois se puxam.
// Saida pre-multiplicada: alfa escurece o ceu que ja estava la, cor soma luz.
uniform vec3 SisterC;     // direcao do outro mundo
uniform vec4 SisterGeo;   // distancia em raios dele, raio angular, visivel acima do horizonte (0 a 1), semente
uniform vec3 Up;
uniform float Progress;   // 0 = primeiro sinal, 1 = contato
uniform float Time;
uniform vec4 Pulse;       // idade do ultimo tranco em segundos, forca, clarao branco, dia (0 a 1)
in vec3 dir;
out vec4 fragColor;

vec3 grid(vec3 d, float n) { return cellCenter(cellOf(d, n), n); }

// Distancia ate a borda da celula de Voronoi mais proxima: vira a rede de rachaduras.
vec2 crackle(vec3 p) {
    vec3 b = floor(p), f = p - b, near = vec3(0.0), nr = vec3(0.0);
    float m = 9.0, id = 0.0;
    for (int k = -1; k <= 1; k++) for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec3 g = vec3(i, j, k), o = vec3(hash(b + g), hash(b + g + 17.3), hash(b + g + 41.9)), r = g + o - f;
        float q = dot(r, r);
        if (q < m) { m = q; nr = r; near = g; id = o.x; }
    }
    float e = 9.0;
    for (int k = -1; k <= 1; k++) for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
        vec3 g = near + vec3(i, j, k), o = vec3(hash(b + g), hash(b + g + 17.3), hash(b + g + 41.9)), r = g + o - f;
        if (dot(nr - r, nr - r) > 0.0001) e = min(e, dot(0.5 * (nr + r), normalize(r - nr)));
    }
    return vec2(e, id);
}

void main() {
    vec3 d0 = normalize(dir), d = grid(d0, 224.0);
    float ang = acos(clamp(dot(d, SisterC), -1.0, 1.0)), rad = SisterGeo.y, out_ = max(ang - rad, 0.0);
    float p = Progress, here = SisterGeo.z, high = dot(d, Up);
    float late = smoothstep(0.45, 0.95, p), last = smoothstep(0.86, 1.0, p);

    // sangue no ceu: comeca como um halo e no fim toma tudo, mais forte no horizonte
    float reach = mix(0.10, 1.9, p * p);
    float halo = exp(-out_ / reach) * smoothstep(0.0, 0.25, p) * here;
    float cloud = noise3(d * 3.0 + vec3(Time * 0.013, 0.0, Time * 0.009)) * 0.6 + noise3(d * 8.0 - Time * 0.02) * 0.4;
    float wash = clamp(halo * (0.55 + 0.7 * cloud) * (0.35 + 0.65 * late) + last * 0.55 * (0.6 + 0.4 * cloud), 0.0, 1.0);
    wash = floor(wash * 18.0 + bayer(floor(gl_FragCoord.xy / 3.0)) * 0.9) / 18.0;
    vec3 blood = mix(vec3(0.17, 0.018, 0.035), vec3(0.62, 0.13, 0.07), clamp(halo * 1.25 * cloud + 0.35 * halo - 0.18, 0.0, 1.0));
    vec3 c = blood * wash * mix(0.55, 1.0, Pulse.w);
    float a = clamp(wash * mix(0.85, 1.5, late), 0.0, 0.97);

    // rachaduras: crescem para fora do outro mundo
    float spread = mix(-0.15, 2.9, pow(max((p - 0.42) / 0.58, 0.0), 1.5));
    if (p > 0.42 && here > 0.0) {
        vec3 w = d + 0.17 * (vec3(noise3(d * 5.0), noise3(d * 5.0 + 9.0), noise3(d * 5.0 + 23.0)) - 0.5)
                 + 0.05 * (vec3(noise3(d * 19.0), noise3(d * 19.0 + 9.0), noise3(d * 19.0 + 23.0)) - 0.5);
        vec2 big = crackle(w * 2.6 + SisterGeo.w), small = crackle(w * 7.0 + SisterGeo.w * 3.0);
        float open = clamp((spread - out_) * 1.6, 0.0, 1.0);
        float wide = 0.012 + 0.016 * open * late;
        float b = 1.0 - smoothstep(wide * 0.5, wide, big.x), s = (1.0 - smoothstep(0.015, 0.035, small.x)) * step(0.74 - 0.18 * open, small.y) * 0.45;
        // cada rachadura respira no seu tempo
        float beat = 0.62 + 0.38 * sin(Time * (0.7 + big.y) + big.y * 40.0);
        float k = max(b, s * smoothstep(0.25, 0.8, open)) * smoothstep(0.0, 0.25, open) * beat * here;
        float soft = exp(-big.x / (wide * 3.0)) * smoothstep(0.1, 0.6, open) * 0.30 * beat * here;
        k = floor(k * 5.0 + 0.5) / 5.0;
        c += vec3(0.95, 0.20, 0.09) * soft + mix(vec3(1.0, 0.50, 0.26), vec3(1.0, 0.90, 0.76), k) * k * mix(0.75, 0.95, late);
        a = max(a, k * 0.9);
    }

    // por dentro do outro mundo nada disso aparece: ele tapa o ceu, e quanto mais perto mais solido
    if (ang < rad) { c = vec3(0.020, 0.010, 0.014) * late; a = 0.96 * late; }

    // tranco: um anel que sai do outro mundo e varre o ceu
    float ring = Pulse.x * 0.55, w = 0.05 + ring * 0.05;
    float r = exp(-pow((out_ - ring) / w, 2.0)) * exp(-Pulse.x * 0.55) * Pulse.y * here;
    r = floor(r * 7.0 + 0.4) / 7.0;
    c += vec3(1.0, 0.70, 0.48) * r * 0.75;

    // a borda iluminada do outro mundo
    float edge = exp(-out_ / mix(0.012, 0.055, late)) * step(rad, ang) * smoothstep(0.05, 0.5, p) * here;
    c += vec3(1.0, 0.58, 0.34) * floor(edge * 8.0 + 0.4) / 8.0 * mix(0.30, 0.85, late);

    c = mix(c, vec3(1.0, 0.97, 0.92), Pulse.z);
    a = mix(a, 1.0, Pulse.z);
    fragColor = vec4(c, clamp(a, 0.0, 1.0));
}
