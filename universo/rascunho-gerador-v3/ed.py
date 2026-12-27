import json,re,copy
D='/tmp/gn/'
def J(f): return json.load(open(D+f))
def sub(f,*prs):
    p=D+'java/spacecraft/universe/'+f;s=open(p).read()
    for a,b in prs:
        assert s.count(a)>=1,(f,a); s=s.replace(a,b,1)
    open(p,'w').write(s)
# --- dados: insere texto sem reformatar o resto
p=D+'condicoes.json';s=open(p).read()
blk={"note":"O quanto um mundo se parece com a Terra. Cada medida tem o valor da Terra e a folga. Só é prima da Terra o planeta com TODAS as medidas dentro da folga, ar respirável, água e sem face presa. Semelhança: 100 menos 10 por folga de distância, por medida, na média.",
"measures":{"gravity":[1,0.1],"pressure":[1,0.15],"temperature":[15,6],"swing":[26,16],"o2":[21,2.5],"radiation":[0,0.5],"magnetic_field":[1,0.35],"day_ticks":[24000,3000],"water":[0.65,0.2],"star_k":[5772,900]},
"candidate_note":"Planeta rochoso de estrela parecida com o Sol, na distância certa, tem esta chance de nascer perto das medidas da Terra. closeness diz quão perto: até 1 fica dentro de todas as folgas; acima disso quase sempre erra alguma, e vira uma quase prima.",
"candidate_chance":CH if False else 0.05,"closeness":[0.4,1.7],"candidate_base_c":[-30,11],
"guaranteed_ores":["gen_iron_ore","gen_copper_ore","gen_zinc_ore","gen_gold_ore","gen_coal_ore","gen_lapis_ore","gen_redstone_ore","gen_diamond_ore","gen_bauxite_ore"]}
i=s.index('{')+1
s=s[:i]+'\n  "earth_match": '+json.dumps(blk,ensure_ascii=False)+','+s[i:];json.loads(s);open(p,'w').write(s)
p=D+'temas.json';s=open(p).read();t=json.loads(s)
tide=[x for x in t['themes'] if x['id']=='giant_tide'][0]
pal={"ground":{"hue":[[70,115]],"s":[.3,.5],"v":[.42,.56]},"under":{"hue":[[22,38]],"s":[.3,.45],"v":[.34,.46]},"rock":{"hue":[[20,45],[200,230]],"s":[.04,.16],"v":[.36,.5]},
"plant":{"hue":[[60,150]],"s":[.45,.7],"v":[.5,.72]},"accent":{"hue":[[0,60],[270,350]],"s":[.55,.8],"v":[.85,1]},"glow":tide['palette']['glow'],
"horizon":{"hue":[[190,225]],"s":[.14,.32],"v":[.84,.97]},"sky_top":{"from":"horizon","shift":[-6,14],"s_mul":[1.6,2.2],"v_mul":[.7,.88]},"fluid":{"hue":[[185,222]],"s":[.55,.75],"v":[.5,.7]}}
B=lambda i,n,sh,su,un,f,m:{"id":i,"name":n,"share":sh,"surface":su,"under":un,"features":f,"mood":m}
def T(i,pt,en,theme,wow,style,base,amp,freq,rough,sea,bio,recipe,struct,descent,music):
    x=copy.deepcopy(tide)
    x.update(id=i,name={"pt":pt,"en":en},theme=theme,wow=wow,music=music,weight=3,bodies=["planet"],requires=["earthlike"],temperature=[0,30],gravity=[.8,1.25],atmospheres=["breathable_mild"],biomes=bio,palette=pal,descent=descent)
    x['terrain'].update(style=style,shaper="none",base_y=base,amplitude=amp,frequency=freq,roughness=rough,craters=[0,.01],recipe=recipe,caves="Cavernas comuns, com rio no fundo.")
    x['sea']={"fluids":["water"],"level_offset":sea,"coverage":[.45,.85]}
    x['textures']=sorted({b['surface'] for b in bio}|{b['under'] for b in bio}|{"gen_trunk_side","gen_leaves","gen_grass_tuft","gen_flower","gen_kelp","gen_fluid_still"})
    x['hazards']=[{"id":"sister_storm","name":"Temporal","trigger":"A cada 4 a 9 dias","effect":"Chuva forte, vento e raio, como em casa.","warning":"O céu escurece do mar para a terra e os bichos procuram abrigo.","counter":"Um teto.","severity":1,"chance":1},
      {"id":"migration","name":"Travessia dos bichos","trigger":"Duas vezes por mês","effect":"Uma manada grande atravessa tudo em linha reta por 3 minutos.","warning":"O chão treme de leve antes.","counter":"Sair da frente ou subir.","severity":1,"chance":.6}]
    x['structures']=[struct]
    x['creatures']=[{"niche":"grazer","chassis":["quadruped","strider","snail"],"where":"Campina, 3 a 8","chance":1.0},{"niche":"swarm","chassis":["shoal_fish","bird"],"where":"Mar e céu, 8 a 20","chance":1.0},{"niche":"predator","chassis":["quadruped","stalker","long_fish"],"where":"Mata e fundo, 1 a 2","chance":1.0},{"niche":"giant","chassis":["leviathan","quadruped"],"where":"Mar aberto ou campina, 1","chance":.7}]
    return x
new=[T("sister_continents","Continentes Irmãos","Sister Continents","Mar azul, campina, mata e serra: parece casa, até você olhar de perto.","A nave fura as nuvens e embaixo há um litoral que você jura conhecer, com o mapa errado.","ocean",[62,72],[34,58],[.0016,.003],[.45,.6],[-4,2],
 [B("sister_meadow","Campina",.4,"gen_moss_ground","gen_cracked_soil",["capim","flores","manadas"],"casa, quase"),B("sister_wood","Mata",.3,"gen_moss_ground","gen_mud",["árvores altas","sombra"],"fresco"),B("sister_shore","Litoral",.15,"gen_sand","gen_sand",["areia","conchas"],"calmo"),B("sister_heights","Serra",.15,"gen_layered_rock","gen_smooth_rock",["paredões","neve no topo"],"vento")],
 "Continentes largos separados por mar de 20 a 40 blocos de fundo, rios, serra no meio da terra e praia na beira.",
 {"id":"empty_cradle","name":"Berço Vazio","look":"Um povoado de pedra, em ordem, com a mesa posta e ninguém.","rarity":"1 a cada 300 chunks","loot":["star_chart_fragment","fuel_cell"]},"Nuvem branca, mar azul e verde na beira: o rádio fica mudo porque ninguém sabe o que dizer.","Violão e cordas, um tema de casa numa escala um pouco torta."),
 T("sister_islands","Arquipélago Irmão","Sister Islands","Mar raso até o horizonte, com milhares de ilhas verdes.","Da altura, as ilhas formam fileiras em curva, como se alguém tivesse escrito no mar.","islands",[56,64],[30,52],[.003,.005],[.4,.55],[2,8],
 [B("isle_wood","Ilha de Mata",.45,"gen_moss_ground","gen_mud",["mata até a areia","rio curto"],"abrigo"),B("isle_sand","Banco de Areia",.3,"gen_sand","gen_sand",["lagoa rasa","coral"],"claro"),B("isle_cliff","Ilha de Paredão",.25,"gen_layered_rock","gen_smooth_rock",["ninhos","gruta na linha da água"],"alto")],
 "Ilhas de 40 a 300 blocos em arcos, mar raso de 6 a 25 blocos entre elas, um canal fundo a cada tantas ilhas.",
 {"id":"signal_hut","name":"Cabana do Sinal","look":"Casa de madeira numa ilha só dela, com uma antena torta ainda ligada.","rarity":"1 a cada 220 chunks","loot":["electronic_parts","oxygen_tank"]},"Pontos verdes em fileira num azul claro; a sombra da nave corre na água rasa.","Marimba, flauta e o mar no tempo da música."),
 T("sister_highlands","Serra Irmã","Sister Highlands","Montanha verde, vale fundo e lago comprido: o mar fica longe.","Você sai de um passo entre duas serras e há um lago do tamanho de um país lá embaixo.","mountains",[70,84],[70,120],[.002,.004],[.5,.65],[-12,-4],
 [B("high_valley","Vale",.4,"gen_moss_ground","gen_mud",["lago comprido","mata fechada"],"abrigado"),B("high_pasture","Pasto Alto",.3,"gen_moss_ground","gen_gravel",["capim baixo","manadas"],"aberto"),B("high_ridge","Crista",.2,"gen_layered_rock","gen_smooth_rock",["paredões","ninhos"],"vertigem"),B("high_snow","Neve",.1,"gen_snow","gen_smooth_rock",["neve o ano todo"],"silêncio")],
 "Cadeias de serra paralelas com vale em U, lagos longos nos vales e mar só nas bordas.",
 {"id":"pass_shelter","name":"Abrigo do Passo","look":"Cabana de pedra com lareira e lenha empilhada, no ponto mais alto do caminho.","rarity":"1 a cada 240 chunks","loot":["fuel_cell","star_chart_fragment"]},"A nave desce entre picos com neve e só vê o verde no último minuto.","Trompa ao longe, resposta de cordas, muito espaço entre as notas.")]
# acrescenta no fim da lista de temas
last=json.dumps(t['themes'][-1],ensure_ascii=False)
k=s.rstrip().rindex(']');
s=s[:k].rstrip()+',\n    '+',\n    '.join(json.dumps(x,ensure_ascii=False) for x in new)+'\n  ]'+s[k+1:]
assert len(json.loads(s)['themes'])==37,'fim';open(p,'w').write(s)
p=D+'estrelas.json';s=open(p).read();s=re.sub(r'("max_bodies": ?)32',r'\g<1>30',s);assert '30' in s;open(p,'w').write(s)
open(D+'java/spacecraft/universe/EarthMatch.java','w').write('''package spacecraft.universe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * O quanto um mundo se parece com a Terra. cousin = prima da Terra: todas as medidas dentro da folga.
 * off = medidas fora da folga, pelos nomes de condicoes.json, mais "air", "water_kind" e "locked".
 */
public record EarthMatch(double percent, boolean cousin, List<String> off) {
    /** Medida da Terra e folga aceita. */
    public record Measure(double earth, double tolerance) {}

    public record Rules(Map<String, Measure> measures, double candidateChance, Range closeness, Range candidateBase, List<String> guaranteedOres) {
        boolean sunLike(Model.Star star) {
            Measure k = measures.get("star_k");
            return Math.abs(star.kelvin() - k.earth()) <= k.tolerance();
        }
    }

    /** Medidas já escolhidas para um planeta que nasce perto da Terra. */
    record Twin(double gravity, double pressure, double temperature, double swing, double o2, double magnetic, int dayTicks, double water) {
        static Twin roll(Seed s, Rules rules) {
            double k = s.in("closeness", rules.closeness());
            return new Twin(near(s, rules, "gravity", k), Math.max(0.8, Math.min(1.2, near(s, rules, "pressure", k))), near(s, rules, "temperature", k),
                    near(s, rules, "swing", Math.min(1, k)), near(s, rules, "o2", k), near(s, rules, "magnetic_field", k), (int) near(s, rules, "day_ticks", k),
                    near(s, rules, "water", Math.min(1, k)));
        }

        private static double near(Seed s, Rules rules, String key, double closeness) {
            Measure m = rules.measures().get(key);
            return m.earth() + m.tolerance() * closeness * (2 * s.unit(key) - 1);
        }
    }

    static EarthMatch of(Rules rules, Model.Star star, boolean moon, boolean locked, int dayTicks, Model.Surface surface) {
        Conditions c = surface.nature().conditions();
        boolean water = surface.sea() != null && surface.sea().fluid().id().equals("water");
        List<String> off = new ArrayList<>();
        double sum = 0;
        for (Map.Entry<String, Measure> e : rules.measures().entrySet()) {
            double value = switch (e.getKey()) {
                case "magnetic_field" -> surface.nature().magneticField();
                case "day_ticks" -> locked ? 0 : dayTicks;
                case "water" -> water ? surface.sea().coverage() : 0;
                case "star_k" -> star.kelvin();
                default -> c.value(e.getKey());
            };
            double far = Math.abs(value - e.getValue().earth()) / e.getValue().tolerance();
            sum += Math.max(0, 1 - 0.1 * far);
            if (far > 1) off.add(e.getKey());
        }
        if (!surface.atmosphere().breathable()) off.add("air");
        if (!water) off.add("water_kind");
        if (locked) off.add("locked");
        return new EarthMatch(100 * sum / rules.measures().size(), !moon && off.isEmpty(), List.copyOf(off));
    }
}
''')
sub('Catalog.java',("    public final NatureRules nature;","    public final NatureRules nature;\n    public final EarthMatch.Rules earth;"),
("        nature = nature(read(source, \"condicoes.json\"));","        Json conditions = read(source, \"condicoes.json\");\n        nature = nature(conditions);\n        earth = earth(conditions.get(\"earth_match\"));"),
("    private static Growth growth(Json j) {","""    private static EarthMatch.Rules earth(Json j) {
        Map<String, EarthMatch.Measure> measures = new LinkedHashMap<>();
        j.get("measures").map().forEach((k, v) -> measures.put(k, new EarthMatch.Measure(v.list().get(0).num(), v.list().get(1).num())));
        return new EarthMatch.Rules(measures, j.num("candidate_chance"), j.range("closeness"), j.range("candidate_base_c"), j.strings("guaranteed_ores"));
    }

    private static Growth growth(Json j) {"""),
("        for (Theme t : themes) {\n","        for (String id : earth.guaranteedOres()) if (ores.stream().noneMatch(o -> o.id().equals(id))) throw new IllegalArgumentException(\"earth_match: minério \" + id);\n        for (Theme t : themes) {\n"))
sub('Model.java',("Surface surface, List<Planet> moons) {}","Surface surface, EarthMatch earth, List<Planet> moons) {\n        /** Prima da Terra: rara, só com todas as medidas muito perto das da Terra. */\n        public boolean cousin() {\n            return earth != null && earth.cousin();\n        }\n    }"),
("/** Planeta ou lua. Gigante tem giant; mundo de pouso tem surface. Lua não tem moons. */","/** Planeta ou lua. Gigante tem giant; mundo de pouso tem surface e earth. Lua não tem moons. */"))
sub('UniverseGenerator.java',("VERSION = 2","VERSION = 3"),
("        double gravity = s.in(\"gravity\", p.size().gravity());\n        int day = locked ? 0 : s.intIn(\"day\", catalog.orbits.range(\"day_ticks\"));",
"""        EarthMatch.Twin twin = p.size().id().equals("rocky") && catalog.earth.sunLike(star) && !binary && catalog.earth.candidateBase().contains(baseCelsius)
                && s.chance("earthlike", catalog.earth.candidateChance()) ? EarthMatch.Twin.roll(s.with("twin"), catalog.earth) : null;
        locked &= twin == null;
        double gravity = twin != null ? twin.gravity() : s.in("gravity", p.size().gravity());
        int day = twin != null ? twin.dayTicks() : locked ? 0 : s.intIn("day", catalog.orbits.range("day_ticks"));"""),
("        Model.Surface surface = null;\n","        Model.Surface surface = null;\n        EarthMatch earth = null;\n"),
("celsius = warmed(s, gravity, baseCelsius);","celsius = twin != null ? twin.temperature() : warmed(s, gravity, baseCelsius);"),
("star.type(), binary, belt, haven), themes);\n            themes.add(surface.theme().id());","star.type(), binary, belt, haven, twin), themes);\n            themes.add(surface.theme().id());\n            earth = EarthMatch.of(catalog.earth, star, false, locked, day, surface);"),
("star.type(), binary, belt, haven), themes);\n            themes.add(ms.theme().id());","star.type(), binary, belt, haven, null), themes);\n            themes.add(ms.theme().id());\n            int moonDay = m.intIn(\"day\", catalog.orbits.range(\"day_ticks\"));"),
("360 * m.unit(\"phase\"), 0, g, m.intIn(\"day\", catalog.orbits.range(\"day_ticks\")), false, moonCelsius, null, null, 0, 0, ms, List.of()","360 * m.unit(\"phase\"), 0, g, moonDay, false, moonCelsius, null, null, 0, 0, ms,\n                    EarthMatch.of(catalog.earth, star, true, false, moonDay, ms), List.of()"),
("bands, surface, List.copyOf(moons)","bands, surface, earth, List.copyOf(moons)"))
sub('SurfaceMaker.java',("boolean belt, boolean gentle) {}","boolean belt, boolean gentle, EarthMatch.Twin twin) {}"),
("/** O que já se sabe do mundo antes de escolher o tema. */","/** O que já se sabe do mundo antes de escolher o tema. twin = medidas perto das da Terra, ou null. */"),
("t.bodies().contains(site.moon() ? \"moon\" : \"planet\")\n","t.bodies().contains(site.moon() ? \"moon\" : \"planet\")\n                && t.requires().contains(\"earthlike\") == (site.twin() != null)\n"),
("double pressure = s.in(\"pressure\", air.pressure());","EarthMatch.Twin twin = site.twin();\n        double pressure = twin != null ? twin.pressure() : s.in(\"pressure\", air.pressure());"),
("        double day = mean + swing,","        if (twin != null) swing = twin.swing() / 2;\n        double day = mean + swing,"),
("s.in(\"coverage\", theme.sea().coverage()));","twin != null ? twin.water() : s.in(\"coverage\", theme.sea().coverage()));"),
("nature.gases(s.with(\"gases\"), air.id());","nature.gases(s.with(\"gases\"), air.id(), twin == null ? -1 : twin.o2());"),
("air.breathable(), site.locked()));","air.breathable(), site.locked(), twin));"),
("        List<Catalog.Ore> rest = new ArrayList<>(","        if (site.twin() != null) fit.stream().filter(o -> o.weight() > 0 && catalog.earth.guaranteedOres().contains(o.id())).forEach(out::add);\n        List<Catalog.Ore> rest = new ArrayList<>("),
("fit.stream().filter(o -> o.weight() > 0).toList());","fit.stream().filter(o -> o.weight() > 0 && !out.contains(o)).toList());"))
sub('NatureMaker.java',("/** Porcentagem de cada gás, somando 100. Vazio = sem ar. */","/** Porcentagem de cada gás, somando 100. Vazio = sem ar. o2 >= 0 fixa o oxigênio e o resto se ajeita em volta. */"),
("gases(Seed s, String atmosphere) {","gases(Seed s, String atmosphere, double o2) {"),
("        double sum = parts.values()","        if (o2 >= 0) {\n            parts.remove(\"O2\");\n            parts.put(\"O2\", parts.values().stream().mapToDouble(v -> v).sum() * o2 / (100 - o2));\n        }\n        double sum = parts.values()"),
("boolean breathable, boolean locked) {","boolean breathable, boolean locked, EarthMatch.Twin twin) {"),
("        if (c.sea()) takeFrom","        if (twin != null) takeFrom(f, plants, plants.stream().filter(p -> p.id().equals(\"grass\")).toList(), life, scale, flora);\n        if (c.sea()) takeFrom"),
("gases, 2.2 * m * m * (locked ? 0.3 : 1),","gases, twin != null ? twin.magnetic() : 2.2 * m * m * (locked ? 0.3 : 1),"))
sub('Export.java',("        o.put(\"twist\", map(","        if (false) o.put(\"twist\", map(")) if False else None
sub('Export.java',("        nature(o, s, c);","        nature(o, s, c);\n        o.put(\"earth_match\", map(\"percent\", r(p.earth().percent()), \"cousin\", p.cousin(), \"off\", p.earth().off()));"))
sub('UniverseTest.java',("star, false, false, false)).size()","star, false, false, false, null)).size()"),
("for (Catalog.Theme t : c.themes) count.put(t.id(), 0);","for (Catalog.Theme t : c.themes) if (!t.requires().contains(\"earthlike\")) count.put(t.id(), 0);"),
("for (Model.Planet p : worlds) count.merge(p.surface().theme().id(), 1, Integer::sum);","for (Model.Planet p : worlds) count.computeIfPresent(p.surface().theme().id(), (k, v) -> v + 1);"),
("        seeds(c);\n","        seeds(c);\n        endless(c);\n        cousins(c, systems, planets, all);\n"),
("    private void statistics(","""    /** O espaço não acaba: sistemas muito longe do Sol existem, são os mesmos na segunda conta e não repetem os de perto. */
    private void endless(Catalog c) {
        UniverseGenerator g = new UniverseGenerator(SEED, c), h = new UniverseGenerator(SEED, c);
        int broken = 0, moved = 0, worlds = 0;
        Set<String> seen = new HashSet<>();
        int[] far = {1_000, 50_000, 1_000_000, 100_000_000, 1_000_000_000};
        for (int d : far) for (int n = 0; n < 200; n++) {
            int x = (n & 1) == 0 ? d + n : -d - n, y = (n & 2) == 0 ? n : -d / 2 + n, z = (n & 4) == 0 ? d / 3 + n : -d + n;
            try {
                for (int i = 0; i < g.systemCount(x, y, z); i++) {
                    Model.StarSystem s = g.system(x, y, z, i);
                    if (!Export.fingerprint(s, c).equals(Export.fingerprint(h.system(x, y, z, i), c))) moved++;
                    for (Model.Planet p : s.landable()) {
                        worlds++;
                        seen.add(p.name() + p.gravity() + p.temperature());
                        if (!g.body(p.id()).equals(p)) moved++;
                    }
                }
            } catch (RuntimeException e) {
                broken++;
            }
        }
        check("sem fim", broken + moved == 0 && seen.size() == worlds, String.format(Locale.ROOT, "%d mundos em setores de mil a 1 bilhão de distância do Sol: %d erros, %d mudaram na segunda conta, %d repetidos",
                worlds, broken, moved, worlds - seen.size()));
    }

    /** Prima da Terra é rara, passa em todas as medidas e dá para recomeçar a vida nela. */
    private void cousins(Catalog c, List<Model.StarSystem> systems, List<Model.Planet> planets, List<Model.Planet> all) {
        int near = 0, wrong = 0, poor = 0;
        double lowest = 100, bestOther = 0;
        List<Model.Planet> found = new ArrayList<>();
        Map<String, Integer> kinds = new TreeMap<>(), missed = new TreeMap<>();
        for (Model.Planet p : all) {
            Model.Surface s = p.surface();
            boolean earthlike = s.theme().requires().contains("earthlike");
            if (!p.cousin()) {
                bestOther = Math.max(bestOther, p.earth().percent());
                if (earthlike) {
                    near++;
                    p.earth().off().forEach(k -> missed.merge(k, 1, Integer::sum));
                }
                continue;
            }
            found.add(p);
            kinds.merge(s.theme().namePt(), 1, Integer::sum);
            lowest = Math.min(lowest, p.earth().percent());
            Conditions k = s.nature().conditions();
            if (p.moon() || p.locked() || !s.atmosphere().breathable() || Math.abs(p.gravity() - 1) > 0.1 || Math.abs(k.pressure() - 1) > 0.15 || Math.abs(k.o2() - 21) > 2.5
                    || Math.abs(p.temperature() - 15) > 6 || Math.abs(p.dayTicks() - 24000) > 3000 || !s.sea().fluid().id().equals("water")) wrong++;
            boolean ores = c.earth.guaranteedOres().stream().allMatch(id -> s.ores().stream().anyMatch(o -> o.id().equals(id)));
            boolean wood = s.nature().flora().stream().anyMatch(f -> f.kind().use().contains("adeira")), seed = s.nature().flora().stream().anyMatch(f -> f.kind().id().equals("grass"));
            boolean meat = s.creatures().stream().anyMatch(m -> m.drops().stream().anyMatch(d -> d.id().equals("alien_meat")));
            if (!ores || !wood || !seed || !meat || s.danger() > 2) poor++;
        }
        double every = found.isEmpty() ? Double.POSITIVE_INFINITY : (double) systems.size() / found.size();
        check("primas da Terra", !found.isEmpty() && every >= 200 && every <= 1000 && wrong == 0 && poor == 0, String.format(Locale.ROOT,
                "%d em %d sistemas (1 a cada %.0f); %d fora das medidas, %d sem minério, madeira, semente ou carne; semelhança mínima %.1f%%; %d quase primas; a mais parecida que não é prima: %.1f%%",
                found.size(), systems.size(), every, wrong, poor, lowest, near, bestOther));
        line("       tipos %s; o que faltou às quase primas %s", kinds, missed);
        for (Model.Planet p : found.subList(0, Math.min(5, found.size()))) line("       %s %s", p.id(), p.name());
    }

    private void statistics("""))
