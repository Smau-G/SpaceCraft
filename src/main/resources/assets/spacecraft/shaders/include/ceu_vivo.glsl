// Precisa de Map, MapN, Scene, SkyMat e Live declarados antes, e de cubo.glsl.
vec3 paintedSky(vec3 e) {
    vec4 s = fetchCell(Map, cellOf(e, MapN), MapN, 0);
    return s.rgb + mix(vec3(0.75, 0.85, 1.0), vec3(1.0, 0.88, 0.7), fract(s.a * 37.0)) * s.a;
}

// O que esta na direcao e. Dentro da tela vale o quadro ja pintado; fora dela, o mapa fixo; na borda, os dois se misturam.
vec3 liveSky(vec3 e) {
    vec3 far = paintedSky(e);
    if (Live < 0.5) return far;
    vec4 q = SkyMat * vec4(e, 0.0);
    if (q.w <= 0.001) return far;
    vec2 p = q.xy / q.w;
    float k = smoothstep(1.0, 0.86, max(abs(p.x), abs(p.y)));
    return k <= 0.0 ? far : mix(far, texture(Scene, p * 0.5 + 0.5).rgb, k);
}
