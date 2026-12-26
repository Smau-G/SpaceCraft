// Atmosfera em formula fechada (aproximacao de Chapman): a mesma conta vale dentro e fora dela, sem emenda.
// Distancias em raios do corpo; alturas em alturas de escala.
struct Air {
    vec3 c;                 // direcao unitaria ate o centro
    float dist, h, x, on;   // distancia ao centro, altitude, raio/altura de escala
    float tau0, haze, k;    // densidade, quanto esconde o chao, ganho visto de dentro
    vec3 top, hor, near, far, sun;
};
struct Hit { float b, perp; bool ground; };

Hit hitOf(vec3 c, float dist, vec3 d) {
    Hit r;
    r.b = dot(d, c);
    r.perp = length(d * r.b - c) * dist;
    r.ground = r.b > 0.0 && r.perp < 1.0;
    return r;
}

// normal no ponto de entrada, sem perder precisao de longe
vec3 entry(vec3 c, float dist, vec3 d, float b, float perp, float rad) {
    return dist * (d * b - c) - d * sqrt(max(rad * rad - perp * perp, 0.0));
}

float chap(float h, float x, float c) { float r = sqrt(x + h); return r / (r * c + 1.0) * exp(-h); }

float airTau(Air a, Hit r) {
    float h = a.h * a.x;
    if (r.ground) return a.tau0 * max(chap(0.0, a.x, sqrt(max(1.0 - r.perp * r.perp, 0.0))) - chap(h, a.x, r.b), 0.0);
    if (r.b <= 0.0) return a.tau0 * chap(h, a.x, -r.b);
    float x0 = max(r.perp, 1.0) * a.x;
    return a.tau0 * max(2.0 * sqrt(x0) * exp(a.x - x0) - chap(h, a.x, r.b), 0.0);
}

// rgb = cor do ar iluminado, a = quanto ele brilha (0 de noite)
vec4 airColor(Air a, vec3 d, Hit r, float tau) {
    float t = r.ground ? a.dist * r.b - sqrt(max(1.0 - r.perp * r.perp, 0.0)) : max(a.dist * r.b, 0.0) + 0.12 * (1.0 - abs(r.b));
    float mu = dot(normalize(d * t - a.c * a.dist), a.sun), g = max(dot(d, a.sun), 0.0);
    float day = smoothstep(-0.16, 0.26, mu), low = smoothstep(0.4, 5.0, tau);
    float tw = exp(-pow((mu - 0.02) / 0.15, 2.0)) * low;
    vec3 col = mix(a.top, a.hor, smoothstep(0.7, 5.5, tau)) * day;
    col = mix(col, a.far * (0.45 + 0.55 * day), tw * 0.75 * (0.25 + 0.75 * g));
    col = mix(col, a.near, tw * 0.95 * pow(g, 5.0));
    return vec4(col, max(day, tw * 0.8));
}

float airAlpha(Air a, Hit r, float tau) { return 1.0 - exp(-tau * (r.ground ? a.haze : a.k)); }
