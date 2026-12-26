#version 150
#moj_import <spacecraft:cubo.glsl>
#moj_import <spacecraft:ar.glsl>
#moj_import <spacecraft:hospede.glsl>
uniform sampler2D Map;
uniform sampler2D Clouds;
uniform sampler2D Patch;
uniform vec3 BodyC;
uniform vec4 BodyGeo;    // dist, altitude em raios, grade, tamanho angular do pixel
uniform mat3 BodyRot;    // espaco -> eixos do corpo
uniform vec3 SunDir;
uniform vec3 SunCol;
uniform vec2 MapInfo;    // pixels por lado, niveis
uniform vec4 CloudGeo;   // raio, opacidade, pixels por lado, giro
uniform vec4 PatchGeo;   // dx e dz do canto, tamanho em blocos, raio do corpo em blocos (0 = sem recorte)
uniform vec4 Ring;       // dentro, fora, forca
uniform vec3 RingN;
uniform vec3 AirInfo;    // tau0, haze, k
uniform float AirX;
uniform vec3 AirTop;
uniform vec3 AirHor;
uniform vec3 AirNear;
uniform vec3 AirFar;
uniform float Cities;
uniform vec4 Mist;       // cor da nevoa do chao e quanto ela cobre: perto do solo o globo some atras dela
uniform float Behind;
in vec3 dir;
out vec4 fragColor;

float seed, cloudSeed;

// Escolhe o nivel em que o pixel do mapa tem tamanho parecido com o da tela; entre dois niveis os pixels trocam um a um.
void pick(vec3 m, float n0, float levels, float t, out vec3 id, out float n, out float level) {
    float l = clamp(log2(BodyGeo.w * t / (PI * 0.5 / n0)), n0 < 2.0 ? 0.0 : -5.0, levels);
    level = floor(l);
    float n1 = n0 * exp2(-level - 1.0);
    id = cellOf(m, max(n1, 1.0));
    if (level < levels && hash(id + 7.3) < smoothstep(0.1, 0.9, l - level)) { n = n1; level += 1.0; }
    else { n = n0 * exp2(-level); id = cellOf(m, n); }
}

vec4 ground(vec3 m, float t, out vec3 mc) {
    vec3 id;
    float n, level;
    pick(m, MapInfo.x, MapInfo.y, t, id, n, level);
    mc = cellCenter(id, n);
    seed = hash(id + n);
    if (level >= 0.0) return fetchCell(Map, id, n, int(level));
    // mais perto que o mapa: borda irregular e granulado
    float a = PI * 0.5 / MapInfo.x;
    vec3 j = vec3(hash(id + 1.7), hash(id + 5.1), hash(id + 9.4)) - 0.5;
    vec4 c = fetchCell(Map, cellOf(normalize(mc + j * a * 0.8), MapInfo.x), MapInfo.x, 0);
    c.rgb *= 1.0 + (seed - 0.5) * 0.12;
    if (PatchGeo.w > 0.0) {
        float len = 2.0 * PI * PatchGeo.w;
        vec2 p = vec2(atan(-mc.z, mc.x), -asin(clamp(mc.y, -1.0, 1.0))) * PatchGeo.w - PatchGeo.xy;
        p.x -= len * floor(p.x / len);
        p /= PatchGeo.z;
        if (p.x < 1.0 && p.y > 0.0 && p.y < 1.0) {
            vec4 q = texelFetch(Patch, ivec2(p * vec2(textureSize(Patch, 0))), 0);
            vec2 e = min(p, 1.0 - p) * 8.0;
            if (q.a * min(e.x, e.y) > seed) c = vec4(q.rgb * (1.0 + (seed - 0.5) * 0.05), c.a);
        }
    }
    return c;
}

vec4 cloudAt(vec3 n, float t) {
    vec3 m = BodyRot * n, id;
    float c = cos(CloudGeo.w), s = sin(CloudGeo.w), k, level;
    m = vec3(m.x * c - m.z * s, m.y, m.x * s + m.z * c);
    pick(m, CloudGeo.z, 6.0, t, id, k, level);
    if (level < 0.0) id = cellOf(m, CloudGeo.z);
    vec4 q = fetchCell(Clouds, id, level < 0.0 ? CloudGeo.z : k, int(max(level, 0.0)));
    q.a = floor(q.a * 5.0 + 0.5) / 5.0;
    cloudSeed = hash(id + 3.0);
    return q;
}

vec3 lightAt(float mu, float air) {
    float lit = mix(clamp(mu * 3.2 + 0.05, 0.0, 1.0), clamp(mu * 2.0 + 0.2, 0.0, 1.0), air) * (0.72 + 0.28 * max(mu, 0.0));
    lit = clamp(floor(lit * 13.0 + 0.32 + seed * 0.36) / 13.0, 0.0, 1.0);
    vec3 warm = mix(vec3(1.0), mix(AirNear, vec3(1.0), 0.35), air * (1.0 - smoothstep(0.02, 0.42, mu)));
    return SunCol * warm * lit + vec3(0.010, 0.013, 0.026) * (1.0 + 2.0 * air);
}

float ringDensity(float r) {
    float x = (r - Ring.x) / (Ring.y - Ring.x);
    if (x < 0.0 || x > 1.0) return 0.0;
    return x > 0.66 && x < 0.73 ? 0.05 : 0.75;
}

void main() {
    vec3 d = onGrid(normalize(dir), BodyC, BodyGeo.z);
    float dist = BodyGeo.x, hasAir = AirInfo.x > 0.0 ? 1.0 : 0.0;
    Hit r = hitOf(BodyC, dist, d);
    vec4 c = vec4(0.0);
    if (r.ground) {
        vec3 n = entry(BodyC, dist, d, r.b, r.perp, 1.0), mc;
        float t = dist * r.b - sqrt(1.0 - r.perp * r.perp);
        vec4 a = ground(BodyRot * n, t, mc);
        vec3 nc = mc * BodyRot;
        float mu = dot(nc, SunDir);
        vec3 l = lightAt(mu, hasAir);
        if (CloudGeo.y > 0.0 && mu > 0.0) {
            vec4 s = cloudAt(normalize(nc + SunDir * (CloudGeo.x - 1.0) / max(mu, 0.3)), t);
            l *= 1.0 - 0.42 * s.a * CloudGeo.y;
        }
        if (Ring.z > 0.0) {
            float k = -dot(nc, RingN) / dot(SunDir, RingN);
            if (k > 0.0) l *= 1.0 - 0.8 * Ring.z * ringDensity(length(nc + SunDir * k));
        }
        c = vec4(a.rgb * l, 1.0);
        if (a.b > a.r * 1.45 && Cities > 0.5) {
            float g = pow(max(dot(reflect(d, nc), SunDir), 0.0), 22.0);
            c.rgb += SunCol * vec3(1.0, 0.93, 0.78) * floor(g * 5.0 + seed) / 5.0 * 0.38;
        }
        float city = (1.0 - a.a) * Cities * (1.0 - smoothstep(-0.12, 0.05, mu));
        if (city > 0.12) c.rgb += mix(vec3(0.85, 0.45, 0.13), vec3(1.0, 0.84, 0.5), city) * city;
    }
    if (CloudGeo.y > 0.0 && dist > CloudGeo.x && r.b > 0.0 && r.perp < CloudGeo.x) {
        vec3 n = entry(BodyC, dist, d, r.b, r.perp, CloudGeo.x) / CloudGeo.x;
        vec4 q = cloudAt(n, dist * r.b - sqrt(CloudGeo.x * CloudGeo.x - r.perp * r.perp));
        float o = q.a * CloudGeo.y * 0.93;
        seed = cloudSeed;
        c = mix(c, vec4(q.rgb * lightAt(dot(n, SunDir), hasAir), 1.0), o);
    }
    if (hasAir > 0.5) {
        Air a = Air(BodyC, dist, BodyGeo.y, AirX, 1.0, AirInfo.x, AirInfo.y, AirInfo.z, AirTop, AirHor, AirNear, AirFar, SunDir);
        float tau = airTau(a, r), k = airAlpha(a, r, tau);
        vec4 s = airColor(a, d, r, tau);
        c = vec4(s.rgb * k + c.rgb * (1.0 - k * s.a), 1.0 - (1.0 - c.a) * (1.0 - k * s.a));
        c.rgb += (hash(vec3(gl_FragCoord.xy, 1.0)) - 0.5) / 255.0 * c.a;
    }
    if (r.ground) c.rgb = mix(c.rgb, Mist.rgb, Mist.a);
    fragColor = Behind > 0.5 ? throughHost(c, d) : c;
}
