const float PI = 3.14159265;

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

// Direcao -> face do cubo e posicao dentro dela, com angulo uniforme.
vec3 toFace(vec3 m) {
    vec3 a = abs(m);
    vec2 s;
    float f;
    if (a.x >= a.y && a.x >= a.z) { f = m.x > 0.0 ? 0.0 : 1.0; s = m.zy / a.x; }
    else if (a.y >= a.z) { f = m.y > 0.0 ? 2.0 : 3.0; s = m.xz / a.y; }
    else { f = m.z > 0.0 ? 4.0 : 5.0; s = m.xy / a.z; }
    return vec3(atan(s) * (2.0 / PI) + 0.5, f);
}

vec3 fromFace(vec3 u) {
    vec2 s = tan((u.xy - 0.5) * (PI * 0.5));
    vec3 d = u.z < 0.5 ? vec3(1.0, s.y, s.x) : u.z < 1.5 ? vec3(-1.0, s.y, s.x) : u.z < 2.5 ? vec3(s.x, 1.0, s.y)
           : u.z < 3.5 ? vec3(s.x, -1.0, s.y) : u.z < 4.5 ? vec3(s.x, s.y, 1.0) : vec3(s.x, s.y, -1.0);
    return normalize(d);
}

// id = coluna, linha, face; n = pixels por lado
vec3 cellOf(vec3 m, float n) {
    vec3 u = toFace(m);
    return vec3(min(floor(u.xy * n), n - 1.0), u.z);
}
vec3 cellCenter(vec3 id, float n) { return fromFace(vec3((id.xy + 0.5) / n, id.z)); }

vec4 fetchCell(sampler2D map, vec3 id, float n, int level) {
    float col = mod(id.z, 3.0), row = floor(id.z / 3.0 + 0.01);
    return texelFetch(map, ivec2(id.xy + vec2(col, row) * n + 0.5), level);
}

// Pontilhado ordenado 4x4, 0 a 1.
float bayer(vec2 p) {
    ivec2 i = ivec2(mod(p, 4.0));
    int k = i.x + i.y * 4;
    int v = int[16](0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)[k];
    return (float(v) + 0.5) / 16.0;
}

float noise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec2 e = vec2(0.0, 1.0);
    return mix(mix(mix(hash(i), hash(i + e.yxx), f.x), mix(hash(i + e.xyx), hash(i + e.yyx), f.x), f.y),
               mix(mix(hash(i + e.xxy), hash(i + e.yxy), f.x), mix(hash(i + e.xyy), hash(i + e.yyy), f.x), f.y), f.z);
}

// Encaixa a direcao numa grade presa ao centro do corpo: silhueta e brilho saem em pixels.
vec3 onGrid(vec3 d, vec3 c, float g) {
    float k = dot(d, c);
    if (g <= 0.0 || k < 0.15) return d;
    vec3 u = normalize(abs(c.y) > 0.96 ? cross(vec3(1.0, 0.0, 0.0), c) : cross(vec3(0.0, 1.0, 0.0), c)), v = cross(c, u);
    vec2 p = vec2(dot(d, u), dot(d, v)) / k;
    p = (floor(p / g) + 0.5) * g;
    return normalize(c + u * p.x + v * p.y);
}
