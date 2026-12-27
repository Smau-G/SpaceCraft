#version 150
#moj_import <spacecraft:cubo.glsl>
// Buraco de minhoca: uma esfera por onde se ve o outro ceu. O raio de luz e seguido numa geometria de duas bocas
// (raio da garganta 1, comprimento Throat.x, suavidade da borda Throat.y); o sinal de l diz de que lado ele saiu.
uniform sampler2D Map;
uniform sampler2D Scene;
uniform mat4 SkyMat;
uniform float Live;
uniform float MapN;
uniform sampler2D Other;  // mapa do ceu do outro lado
uniform float OtherN;
uniform mat3 OtherRot;
uniform vec3 BodyC;
uniform vec4 BodyGeo;     // distancia ao centro em raios (negativa: ja do lado de la), -, grade
uniform vec2 Throat;
uniform vec3 Axis;        // eixo por onde se entra: as duas bocas se encontram espelhadas nele
uniform mat4 Beyond;      // ate 4 corpos do outro lado: direcao e raio angular
uniform mat4 BeyondCol;   // cor e brilho; brilho negativo = buraco negro
uniform float Edge;
uniform float Time;
in vec3 dir;
out vec4 fragColor;
#moj_import <spacecraft:ceu_vivo.glsl>

float shape(float l) {
    float x = max(abs(l) - Throat.x, 0.0) / Throat.y;
    return 1.0 + Throat.y * (x * atan(x) - 0.5 * log(1.0 + x * x)) * (2.0 / PI);
}
float slope(float l) {
    float x = max(abs(l) - Throat.x, 0.0) / Throat.y;
    return sign(l) * atan(x) * (2.0 / PI);
}

vec3 beyond(vec3 e) {
    vec4 s = fetchCell(Other, cellOf(e, OtherN), OtherN, 0);
    vec3 c = s.rgb * 1.5 + mix(vec3(0.75, 0.85, 1.0), vec3(1.0, 0.88, 0.7), fract(s.a * 37.0)) * s.a;
    for (int i = 0; i < 4; i++) {
        float r = Beyond[i].w, k = acos(clamp(dot(e, Beyond[i].xyz), -1.0, 1.0));
        if (r <= 0.0) continue;
        float glow = BeyondCol[i].w;
        if (glow < 0.0) c *= smoothstep(r, r * 1.15, k); // um buraco negro: so sombra
        else c = k < r ? BeyondCol[i].rgb * (0.75 + 0.25 * floor(4.0 * sqrt(max(1.0 - k * k / (r * r), 0.0))) / 4.0) : c + BeyondCol[i].rgb * glow * exp(-(k - r) / (r * 1.4));
        if (glow < 0.0) c += BeyondCol[i].rgb * exp(-pow((k / r - 1.5) / 0.28, 2.0)) * 0.9;
    }
    return c;
}

void main() {
    vec3 d0 = normalize(dir), d = onGrid(d0, BodyC, BodyGeo.z);
    // plano do raio: a = do centro para a camera, t = perpendicular
    vec3 a = -BodyC, t = d - a * dot(d, a);
    float st = length(t);
    t = st > 1e-6 ? t / st : vec3(0.0);
    float l = BodyGeo.x, r = shape(l), pl = dot(d, a), h = r * st, phi = 0.0, close = 1e9;
    for (int i = 0; i < 150; i++) {
        float al = abs(l);
        float dt = clamp(0.09 * r, 0.02, 0.9);
        // meio passo: a borda da garganta fica redonda
        float rr = shape(l), acc = h * h * slope(l) / (rr * rr * rr);
        float pm = pl + acc * dt * 0.5, lm = l + pm * dt * 0.5, rm = shape(lm);
        phi += h / (rm * rm) * dt;
        l += pm * dt;
        pl += h * h * slope(lm) / (rm * rm * rm) * dt;
        r = shape(l);
        close = min(close, r);
        if (r > 34.0 && l * pl > 0.0) break;
    }
    // direcao final nos eixos do lado em que ele saiu
    float q = atan(h / r, abs(pl)), ang = phi + q;
    vec3 e = a * cos(ang) + t * sin(ang);
    float b = dot(d, BodyC), alpha = smoothstep(Edge, mix(Edge, 1.0, 0.12), b);
    vec3 c;
    if (l > 0.0) {
        float keep = smoothstep(Edge, mix(Edge, 1.0, 0.35), b);
        c = liveSky(normalize(mix(d0, e, keep)));
    } else c = beyond(normalize(OtherRot * (e - 2.0 * Axis * dot(e, Axis))));
    // luz presa na borda da garganta, em degraus
    float rim = exp(-pow((close - 1.0) / 0.05, 2.0)) * smoothstep(0.45, 0.95, h);
    float shimmer = 0.75 + 0.25 * noise3(t * 5.0 + Time * 0.35);
    c += vec3(0.62, 0.80, 1.0) * floor(rim * shimmer * 6.0 + 0.4) / 6.0 * 0.30;
    fragColor = vec4(c * alpha, alpha);
}
