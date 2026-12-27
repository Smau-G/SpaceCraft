# Terrenos dos mundos
`java/.../terrain/`: `Relief.java` (formas comuns: placas, dunas, grade, domos, cones, linhas, caldeiras, patamares) e uma classe por mundo. Só usam o que já existe em `Terrain`, `Noise`, `Craters` e `Paths`.

Ligar em `Surfaces.make`: `case "venus" -> new VenusTerrain(b);` e assim por diante.

Precisa antes:
- as fichas novas de `universo/mundos/` nos recursos (blocos, biomas e minérios vêm delas);
- dois fluidos com bloco registrado: `spacecraft:liquid_methane` (Titã, superfície no y 62) e `spacecraft:ceres_brine` (Ceres). Sem eles `Palette.parse` lança erro; até existirem, dá para trocar por `minecraft:water` na linha do construtor.
- Europa usa `minecraft:water` do y 80 ao fundo, e Io usa `minecraft:lava` no lago das caldeiras. Líquido no topo da coluna conta como `c.top`.

Conferido fora do jogo, com `tools/preview.sh`: emenda da volta ao mundo sem diferença em 20 mil pontos, perto de 1 ms por chunk no pior caso, cor abaixo de 4 µs. **Nada foi aberto no jogo ainda.** `landmarks()` dá os lugares bons para cena de teste.

## Segunda parte
Mais 15 mundos: Ganimedes, Calisto, Encélado, Jápeto, Miranda, Tritão, Caronte, Deimos, Planeta Nove, e as primas `kepler_452b`, `kepler_442b`, `kepler_186f`, `toi_700d`, `teegarden_b`, `kepler_62f` (classes `Kepler452bTerrain` etc.).

- `Relief.java` mudou: **troque o arquivo inteiro**. Ganhou árvores (`tree`, `treeGap`, sete formatos de copa), que saem por `singles()`. Cada chunk guarda só a sua parte, sem precisar de vizinho.
- As primas usam `minecraft:water` com cor própria no pintor do globo; no chão, a cor da água vem do bioma da ficha.
- Fotos da prévia: `fotos/02-nove-mundos-previa.jpg`, `fotos/03-primas-da-terra-previa.jpg`. Mesma conferência da primeira parte, e **também não foi aberto no jogo**.

## Terceira parte
Mais 13 mundos dos sistemas famosos: `proxima_b`, `trappist_1e`, `trappist_1f`, `farewell`, `twinshade`, `janssen`, `draugr`, `poltergeist`, `sirius_mirror`, `shallows`, `hardcloud`, `daybreak`, `tarval`. Foto: `fotos/04-sistemas-famosos-previa.jpg`.

- `Relief.java` mudou de novo (placas hexagonais): use o desta pasta.
- `HardcloudTerrain` devolve AIR abaixo do andar de baixo, até o fundo do mundo, **sem bedrock**: quem cai, cai no vazio. As colunas têm até 3 vãos.
- `JanssenTerrain` usa `minecraft:lava` no y 50. `Trappist1f`, `Shallows`, `Daybreak`, `ProximaB` e `Trappist1e` usam `minecraft:water`; a cor vem do bioma.
- Conferência igual às outras: emenda sem diferença, até 0,8 ms por chunk, cor até 5 µs (Hardcloud é o mais caro). **Não foi aberto no jogo.**
