#version 150
#moj_import <spacecraft:cubo.glsl>
#moj_import <spacecraft:ar.glsl>
#moj_import <spacecraft:hospede.glsl>
uniform vec3 BodyC;
uniform vec4 BodyGeo;
uniform vec3 SunDir;
uniform vec3 SunCol;
uniform vec4 Ring;
uniform vec3 RingN;
uniform vec3 ColDark;
uniform vec3 ColMid;
uniform vec3 ColLight;
uniform float Behind;
in vec3 dir;
out vec4 fragColor;

void main() {
    vec3 d = onGrid(normalize(dir), BodyC, BodyGeo.z), c = BodyC * BodyGeo.x;
    float dn = dot(d, RingN), t = dot(c, RingN) / dn;
    if (t <= 0.0) discard;
    vec3 p = d * t - c;
    float r = length(p), x = (r - Ring.x) / (Ring.y - Ring.x);
    if (x < 0.0 || x > 1.0) discard;
    Hit h = hitOf(BodyC, BodyGeo.x, d);
    if (h.ground && t > BodyGeo.x * h.b) discard;
    // largura de uma faixa: nunca menor que um pixel visto daqui
    float want = BodyGeo.w * t / max(abs(dn), 0.08) / (Ring.y - Ring.x);
    float n = clamp(exp2(floor(log2(1.0 / want))), 8.0, 256.0);
    float q = (floor(x * n) + 0.5) / n;
    float a = 0.55 + 0.45 * noise3(vec3(q * 26.0, 3.0, Ring.w)) + 0.35 * (hash(vec3(floor(x * n), n, Ring.w)) - 0.5);
    float inner = smoothstep(0.0, 0.30, q), gap = q > 0.66 && q < 0.73 ? 0.06 : 1.0;
    a = clamp(a * mix(0.25, 1.0, inner) * gap * (q > 0.955 ? 0.35 : 1.0), 0.0, 1.0);
    if (q > 0.88 && q < 0.895) a *= 0.1;
    // graos de gelo girando
    vec3 u = normalize(cross(RingN, vec3(0.31, 0.2, 0.9))), v = cross(RingN, u);
    float th = atan(dot(p, v), dot(p, u)), seg = floor(th * r * n / (Ring.y - Ring.x) * 0.25);
    float grain = hash(vec3(seg, floor(x * n), 5.0));
    float shade = noise3(vec3(q * 40.0, 9.0, 1.0)) * 0.7 + 0.25 * inner + (grain - 0.5) * 0.16;
    shade = floor(shade * 9.0 + 0.5) / 9.0;
    vec3 col = shade < 0.5 ? mix(ColDark, ColMid, shade * 2.0) : mix(ColMid, ColLight, shade * 2.0 - 1.0);
    float back = -dot(p, SunDir);
    float shadow = back > 0.0 ? smoothstep(0.97, 1.015, length(p + SunDir * back)) : 1.0;
    col *= SunCol * (0.04 + 0.96 * shadow) * (dot(c, RingN) * dot(SunDir, RingN) < 0.0 ? 1.0 : 0.6);
    a *= Ring.z;
    vec4 o = vec4(col * a, a);
    fragColor = Behind > 0.5 ? throughHost(o, d) : o;
}
