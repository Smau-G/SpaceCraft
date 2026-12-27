// Ar do corpo mais perto da camera, por cima de tudo que esta atras dele.
uniform vec3 HostC;
uniform vec4 HostGeo;   // dist, altitude, x, ligado
uniform vec3 HostAir;   // tau0, haze, k
uniform vec3 HostTop;
uniform vec3 HostHor;
uniform vec3 HostNear;
uniform vec3 HostFar;
uniform vec3 HostSun;

Air hostAir() {
    return Air(HostC, HostGeo.x, HostGeo.y, HostGeo.z, HostGeo.w, HostAir.x, HostAir.y, HostAir.z, HostTop, HostHor, HostNear, HostFar, HostSun);
}

// c com alfa pre-multiplicado. De dia o ceu soma por cima do lado escuro da Lua, como no jogo.
vec4 throughHost(vec4 c, vec3 d) {
    if (HostGeo.w < 0.5) return c;
    Air a = hostAir();
    Hit r = hitOf(a.c, a.dist, d);
    if (r.ground) return vec4(0.0);
    float tau = airTau(a, r);
    float sky = airAlpha(a, r, tau) * airColor(a, d, r, tau).a;
    return vec4(c.rgb * exp(-tau * 0.07) * (1.0 - 0.25 * sky), c.a * (1.0 - sky));
}
