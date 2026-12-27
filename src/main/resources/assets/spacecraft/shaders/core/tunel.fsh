#version 150
#moj_import <spacecraft:cubo.glsl>
uniform vec3 Axis;   // para onde a nave vai
uniform vec4 Open;   // boca do tunel e boca da saida (angulos), brilho da carga, tempo
uniform vec3 From;
uniform vec3 To;
in vec3 dir;
out vec4 fragColor;

const float N = 256.0;

// Quadradinhos em volta do eixo: no logaritmo do angulo eles continuam quadrados e so crescem ao passar pela nave.
vec3 ramp(float v) {
    vec3 a = From * 0.05 + vec3(0.018, 0.014, 0.055), b = From * 0.16 + vec3(0.075, 0.055, 0.235), c = mix(From, To, 0.55) * 0.80, d = To * 0.92 + 0.08, e = To * 0.4 + 0.6;
    return v < 1.0 ? a : v < 2.0 ? mix(a, b, 0.55) : v < 3.0 ? b : v < 4.0 ? c : v < 5.0 ? d : e;
}

void main() {
    vec3 m = normalize(dir), c = normalize(Axis);
    vec3 u = normalize(abs(c.y) > 0.96 ? cross(vec3(1.0, 0.0, 0.0), c) : cross(vec3(0.0, 1.0, 0.0), c)), v = cross(c, u);
    float th = acos(clamp(dot(m, c), -1.0, 1.0)), ph = atan(dot(m, v), dot(m, u));
    float k = N / (2.0 * PI), w = log(max(tan(th * 0.5), 1e-4)) * k;
    float ip = min(floor((ph + PI) * k), N - 1.0);
    float time = Open.w;

    // bordas das bocas seguem a mesma grade, com dentes irregulares
    float ring = floor(w), qth = 2.0 * atan(exp((ring + 0.5) / k)), jag = (hash(vec3(ip, 3.0, 1.0)) - 0.5) * 0.07 + (noise3(vec3(cos(ip / k), sin(ip / k), time * 0.4) * 3.0) - 0.5) * 0.16;
    float mouth = Open.x * (1.0 + jag), hole = Open.y * (1.0 + jag);
    vec3 glow = To * 0.5 + 0.5;

    if (qth > mouth) {
        // fora da boca: o anel de luz que cresce na carga
        float q = max(Open.x, 0.02), r = (qth - mouth) / q, a = Open.z * exp(-max(r, 0.0) * 2.2);
        a = floor(a * 6.0 + bayer(vec2(ip, ring))) / 6.0;
        // riscos puxados para a boca
        float s = floor(w + time * 46.0), h = hash(vec3(ip, floor(s / 14.0), 9.0));
        if (h > 0.975 && Open.z > 0.05) a = max(a, Open.z * 0.7 * step(qth, 2.2));
        fragColor = vec4(glow * a, a * 0.85);
        return;
    }
    if (qth < hole) {
        float r = (hole - qth) / max(hole, 0.02), a = floor(exp(-r * 9.0) * 5.0 + bayer(vec2(ip, ring))) / 5.0;
        fragColor = vec4(glow * a, a);
        return;
    }

    // paredes: duas camadas correndo em velocidades diferentes
    float slow = floor(w - time * 44.0), fast = floor(w - time * 105.0);
    float z = slow / k;
    float tw = (ip + 0.5) / k + z * 0.55;
    vec3 p = vec3(cos(tw), sin(tw), 0.0);
    float n = noise3(vec3(p.xy * 2.2, z * 1.3)) * 0.62 + noise3(vec3(p.xy * 6.0, z * 3.4) + 17.0) * 0.38;
    float rib = abs(fract(z * 0.8) - 0.5) * 2.0;                      // costelas do tunel, como aros de um tubo
    float lum = (n - 0.24) * 7.4 + (rib > 0.93 ? 1.3 : 0.0);
    lum += 2.6 * exp(-th * 5.5) - 1.1 * smoothstep(1.0, 2.6, th);     // claro no fundo, escuro atras
    vec3 col = ramp(floor(clamp(lum, 0.0, 5.9) + bayer(vec2(ip, slow)) - 0.5));
    // riscos de estrela
    float lane = hash(vec3(ip, 7.0, 2.0)), run = floor((fast + lane * 400.0) / 34.0), at = mod(fast + lane * 400.0, 34.0);
    if (hash(vec3(ip, run, 5.0)) > 0.93 && at < 20.0) col = at > 15.0 ? vec3(1.0) : mix(col, glow, 0.35 + at / 30.0);
    // luz do outro lado
    float core = exp(-th * 16.0);
    col = mix(col, vec3(1.0), floor(core * 5.0 + bayer(vec2(ip, ring))) / 5.0);
    fragColor = vec4(col, 1.0);
}
