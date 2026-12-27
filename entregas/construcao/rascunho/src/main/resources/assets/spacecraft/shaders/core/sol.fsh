#version 150
#moj_import <spacecraft:cubo.glsl>
#moj_import <spacecraft:ar.glsl>
#moj_import <spacecraft:hospede.glsl>
uniform vec3 BodyC;
uniform vec4 BodyGeo;
uniform vec3 ColDark;
uniform vec3 ColMid;
uniform vec3 ColLight;
uniform float Time;
uniform float Behind;
in vec3 dir;
out vec4 fragColor;

void main() {
    vec3 c = BodyC, d = onGrid(normalize(dir), c, BodyGeo.z);
    float dist = BodyGeo.x;
    Hit r = hitOf(c, dist, d);
    vec4 o;
    vec3 hot = mix(ColLight, vec3(1.0), 0.45);
    if (r.ground) {
        vec3 n = entry(c, dist, d, r.b, r.perp, 1.0);
        float t = dist * r.b - sqrt(1.0 - r.perp * r.perp);
        float k = clamp(exp2(floor(log2(PI * 0.5 / (BodyGeo.w * 0.6 * t)))), 8.0, 512.0);
        vec3 id = cellOf(n, k), m = cellCenter(id, k);
        float w = Time * 0.03;
        float g = noise3(m * 7.0 + vec3(w, -w, w * 0.7)) * 0.5 + noise3(m * 17.0 + vec3(-w * 2.0, w, w)) * 0.32 + noise3(m * 41.0 + w * 3.0) * 0.18;
        float spot = smoothstep(0.70, 0.76, noise3(m * 5.0 + 20.0 + w * 0.3)) * (1.0 - smoothstep(0.35, 0.55, abs(m.y)));
        float face = sqrt(1.0 - r.perp * r.perp);
        float v = floor((g * 1.25 - 0.22 + face * 0.42 - spot * 0.5) * 11.0 + hash(id) * 0.7) / 11.0;
        vec3 col = v < 0.45 ? mix(ColDark, ColMid, clamp(v / 0.45, 0.0, 1.0)) : mix(ColMid, hot, clamp((v - 0.45) / 0.42, 0.0, 1.0));
        o = vec4(col, 1.0);
    } else {
        // distancia angular ate a borda: o brilho tem tamanho na tela, nao no espaco
        float ang = acos(clamp(r.b, -1.0, 1.0)), rad = asin(min(1.0 / dist, 1.0)), e = max(ang - rad, 0.0);
        vec3 u = normalize(cross(vec3(0.0, 1.0, 0.0), c)), v = cross(c, u);
        vec2 p = vec2(dot(d, u), dot(d, v));
        float th = atan(p.y, p.x), size = clamp(rad, 0.02, 0.35);
        float s1 = noise3(vec3(cos(th) * 3.0, sin(th) * 3.0, Time * 0.10)), s2 = noise3(vec3(cos(th) * 9.0, sin(th) * 9.0, Time * 0.16 + 9.0));
        float flare = 0.55 + 0.6 * s1 + 0.5 * s2;
        float corona = exp(-e / (size * 0.20 * flare)) * 0.95;
        float glow = 0.30 * exp(-e / (size * 0.95)) + 0.045 * exp(-e / 0.30);
        // oito raios retos, em cruz como o Sol do jogo
        float ray = pow(abs(cos(th * 2.0)), 60.0) * 0.6 + pow(abs(cos(th * 4.0 + 0.0)), 90.0) * 0.25;
        glow += ray * exp(-e / (size * 1.5)) * 0.42;
        float i = corona + glow;
        float q = bayer(floor(p / BodyGeo.z / r.b + 1000.5));
        i = max(floor(i * 20.0 + q * 0.94 + 0.03) / 20.0, 0.0);
        i *= 1.0 - smoothstep(0.75, 1.0, e / 0.9);
        vec3 col = mix(mix(ColDark, ColMid, smoothstep(0.05, 0.4, i)), hot, smoothstep(0.35, 0.95, i));
        o = vec4(col * min(i, 1.0), min(i, 1.0) * 0.6);
    }
    if (Behind > 0.5 && HostGeo.w > 0.5) {
        Air a = hostAir();
        Hit h = hitOf(a.c, a.dist, d);
        float tau = airTau(a, h);
        o = throughHost(o, d);
        // Sol baixo pega a cor do poente
        o.rgb *= mix(vec3(1.0), mix(HostNear, vec3(1.0), 0.25), smoothstep(2.0, 9.0, tau) * 0.85);
        o.rgb *= r.ground ? 1.0 : 1.0 - 0.45 * o.a;
    }
    fragColor = o;
}
