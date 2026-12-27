#version 150
// Energia das maquinas da incursao. A cor do vertice escolhe o desenho:
// r = 0 esfera do incursor, 0.5 feixe, 1 membrana do teleportador; g = carga; b = ligado.
in vec2 texCoord0;
in vec4 vertexColor;
uniform float GameTime;
uniform vec4 ColorModulator;
out vec4 fragColor;

float hash(vec3 p) { p = fract(p * vec3(.1031, .1030, .0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }
float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3. - 2. * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1,0,0)), f.x), mix(hash(i + vec3(0,1,0)), hash(i + vec3(1,1,0)), f.x), f.y),
               mix(mix(hash(i + vec3(0,0,1)), hash(i + vec3(1,0,1)), f.x), mix(hash(i + vec3(0,1,1)), hash(i + vec3(1,1,1)), f.x), f.y), f.z);
}
float ridge(vec3 p) { return 1. - abs(noise(p) * 2. - 1.); }
vec3 ember(float v) {
    vec3 a = vec3(.21, .03, .05), b = vec3(.78, .20, .08), c = vec3(1., .62, .25), d = vec3(1., .95, .80);
    v = floor(clamp(v, 0., 1.) * 9. + .5) / 9.;
    return v < .4 ? mix(a, b, v / .4) : v < .75 ? mix(b, c, (v - .4) / .35) : mix(c, d, (v - .75) / .25);
}
vec3 calm(float v) {
    vec3 a = vec3(.04, .08, .16), b = vec3(.22, .42, .56), c = vec3(.66, .84, .84), d = vec3(1., .98, .88);
    v = floor(clamp(v, 0., 1.) * 9. + .5) / 9.;
    return v < .4 ? mix(a, b, v / .4) : v < .75 ? mix(b, c, (v - .4) / .35) : mix(c, d, (v - .75) / .25);
}

void main() {
    float t = GameTime * 1200., charge = vertexColor.g, on = vertexColor.b;
    vec3 col = vec3(0.); float al = 0.;
    if (vertexColor.r < .25) {
        // 8 pontos por bloco: o quadro tem 26 blocos de lado
        vec2 q = (floor(texCoord0 * 208.) + .5) / 208. * 2. - 1.;
        float r = length(q), a = atan(q.y, q.x), R = .20 + .12 * charge;
        if (r < R) {
            float z = sqrt(R * R - r * r) / R; vec2 s = q / R;
            float sw = a + 2.6 * (1. - z) - t * (.35 + charge);
            vec3 n = vec3(cos(sw) * length(s), sin(sw) * length(s), z);
            float v = pow(ridge(n * 2.6 + t * .15), 7.) * (.55 + .45 * charge) + pow(1. - z, 2.4) * .9;
            col = ember(v) * smoothstep(.02, .30, v + .05); al = 1.;
        } else {
            float h = (r - R) / (1. - R), f = pow(1. - h, 3.);
            float rays = pow(ridge(vec3(cos(a) * 3.2, sin(a) * 3.2, h * 2. - t * .8)), 9.);
            float rim = exp(-(r - R) * 46.);
            float v = rim * 1.1 + f * (.16 + .30 * charge) + rays * f * (.25 + .9 * charge) * on;
            v *= smoothstep(1., .82, r);
            col = ember(v) * v; al = clamp(v * .55, 0., 1.) * step(.03, v); col *= step(.03, v);
        }
    } else if (vertexColor.r < .75) {
        // feixe: x atravessa, y corre para cima em blocos
        float x = (floor(texCoord0.x * 48.) + .5) / 48. * 2. - 1., y = floor(texCoord0.y * 8.) / 8.;
        float wob = (noise(vec3(y * .22 - t * 5., 3., t)) - .5) * .30;
        float d = abs(x + wob), n = ridge(vec3(x * 3., y * .35 - t * 9., t * .6));
        float v = exp(-d * 9.) * 1.3 + pow(n, 5.) * (1. - abs(x)) * .55;
        v *= smoothstep(1., .55, abs(x)) * charge;
        col = ember(v) * v; al = clamp(v * .8, 0., 1.);
    } else {
        vec2 q = (floor(texCoord0 * 176.) + .5) / 176. * 2. - 1.;
        float r = length(q); if (r > 1.) discard;
        float a = atan(q.y, q.x);
        vec2 s = q + .05 * vec2(noise(vec3(q * 5., t * .5)), noise(vec3(q * 5. + 9., t * .5)));
        float wave = sin(length(s) * 34. - t * 5.) * .5 + .5;
        float tw = a + 2.2 * log(r + .12) + t * .25;
        float n = pow(ridge(vec3(cos(tw) * 2.4, sin(tw) * 2.4, r * 3. - t * .3)), 4.);
        float v = n * .42 + pow(wave, 6.) * .20 * (1. - r) + pow(r, 9.) * .75 + exp(-r * 9.) * (.25 + on * .6) + .05;
        v *= .35 + .65 * charge;
        float star = step(.9965, hash(vec3(floor(texCoord0 * 176.), 4.))) * (.5 + .5 * sin(t * 3. + a * 40.));
        col = calm(v) + star * .7; al = .72 + .2 * charge; col *= al;
    }
    if (al < .004 && col.r < .004) discard;
    fragColor = vec4(col, al) * vertexColor.a * ColorModulator;
}
