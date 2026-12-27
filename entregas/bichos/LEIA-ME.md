# Bichos dos planetas: como ligar

Feito sobre a `fonte/` de 27/12 (3h UTC), entregue às 17h45 UTC. São 24 bichos feitos um a um (Lua 10, Marte 11, Vênus 3), mais 395 espécies que usam um cérebro só (`GenCreature`): todos os mundos fixos, o cinturão, Europa, e o que o gerador sortear. Esta entrega **substitui** as anteriores inteira.

**Estado:** compila e roda. Cerca de 40 espécies foram vistas no jogo; o resto só no visualizador. O que falta está em `O-QUE-FALTA.md`.

## Encaixar
1. Copie `java/` para `src/main/java/` e `resources/` para `src/main/resources/`, por cima. O pacote `dev.spacecraft.creature` e `client/dev/CreatureScenes.java` são meus; pode sobrescrever inteiro.
2. `dev.spacecraft.creature.ModCreatures.init(bus);` no construtor de `SpaceCraft` (já está na fonte).
3. Junte as linhas de `lang/*.json` aos arquivos de idioma.
4. Acrescente ao `META-INF/accesstransformer.cfg` (sem isso não compila):
   `public net.minecraft.server.network.ServerGamePacketListenerImpl aboveGroundTickCount # quem anda no dorso da Baleia das Nuvens nao esta voando`
5. **Precisa do pacote do gerador** (`dev.spacecraft.universe`, de `universo/gerador/java`): `creature/gen/GenMaker.java` usa `Model.Planet`. Se ele ainda não estiver na fonte, deixe esse arquivo de fora até entrar; nada mais depende dele.
6. Ligue os bichos dos planetas sorteados, no cliente e no servidor, quando o universo é criado:
   `GenKinds.maker = id -> { var b = Universe.body(id); return b == null || b.planet == null ? List.of() : GenMaker.of(b.planet); };`
   Ao trocar de mundo salvo (outra semente), chame `GenKinds.forget()`.

## Bichos montados (`GenCreature`)
- São 22 tipos de entidade, `spacecraft:gen_<corpo>`. A espécie vai no texto `Kind`: `/summon spacecraft:gen_quadruped ~ ~ ~ {Kind:"plow_ox"}`. Sem `Kind`, nasce uma espécie do mundo onde está.
- As espécies dos mundos fixos estão em `resources/spacecraft/creatures.json`. Quem refaz esse arquivo a partir das fichas é `ferramentas/faz.py`.
- As que soltam item ainda não registrado registram o item sozinhas, por último, sem repetir o de ninguém (`ModCreatures.spoils`). Faltam os ícones de `icones-que-faltam.json`; até lá aparecem em roxo.
- Bichos do mar de Europa só nascem onde houver água. Na fonte que tenho, o oceano debaixo do gelo ainda não existe.

## Bom saber
- **Gravidade:** não mexo nela. Vale o seu `EntityGravityMixin`.
- **Nascimento:** é meu (`CreatureSpawner`), por jogador, pelo mundo e bioma em que ele está. Não ponha estes bichos nos `spawners` dos biomas, senão nascem em dobro. Respeita `doMobSpawning` e o modo pacífico.
- **Avisos do que vem aí:** quem cria chuva de meteoros ou tempestade chama antes `Omens.announce(level, METEORS ou STORM, centro, raio, ticks até começar, duração)`. Peço 1200 ticks de antecedência para meteoros e 2400 para tempestade. Há bichos que reagem a isso.
- **Frio do Vulto:** antes de roubar calor ele dispara `HeatStealEvent`, que dá para cancelar. É o gancho para o traje: cancele o evento e gaste bateria.
- **Vácuo:** a tag de entidade `spacecraft:vacuum_native` lista quem não precisa de ar.
- **Tags de ajuste:** `dust_hopper_burrow` e `dune_maw_swim` (chãos), `warm_lights` (luzes que espantam o Vulto; ponha aqui as lâmpadas novas), `cold` de bloco e de item (frio que racha o Prensado), `dust_hopper_lures`, `rust_strider_treats` e `ember_crab_treats` (comidas), `storm_crow_loot` (blocos pequenos e acesos que o Corvo leva) e `storm_crow_wards` (o que o espanta).
- **Viseira embaçada:** a Víbora de Opala aplica o efeito `spacecraft:fogged_visor`; quem desenha a névoa é `client/VisorFog`.
- **Tempestade em Marte:** os Corvos só aparecem depois de um `Omens.announce(..., STORM, ...)`, e os Caranguejos-Vela se enterram antes dela. Sem esse aviso eles não nascem.
- **Itens registrados aqui** (não registre de novo): veja os `registerSimpleItem` em `ModCreatures`. Os ícones dos 11 materiais novos estão com a arte.
- **Sons:** procurados pelo id que o `ModSounds` registra. O que faltar fica mudo.

## Testar
Espécies montadas: `v.<espécie>` (sozinha, de perto), `f.<espécie>` (luta), `g.a.b.c` (lado a lado), `real-<mundo>-<bioma>-<hora>-montado` (terreno de verdade).

`./gradlew runClient -Pcena=bichos:hopper,stalker` filma e escreve linhas `BICHO` no registro. Os nomes das cenas estão em `CreatureScenes.take`.
- Terreno de verdade: `real-mundo-lugar-hora` (e, se quiser, `-bicho` para a câmera esperar por ele), por exemplo `real-moon-tubo0-25` ou `real-venus-venus_lava_plains-25`. Lugar é um nome de `landmarks()` ou de bioma; hora 25 é meio-dia e 75 é meia-noite.
- Apague `run/saves/cena` antes de repetir: reabrir esse mundo trava.
