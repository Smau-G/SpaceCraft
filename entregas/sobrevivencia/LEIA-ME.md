# Sobrevivência: como ligar no mod

Conferido em jogo sobre a `fonte/` de 26/12, 22:06 UTC, com a cena `./gradlew runClient -Pcena=vida` (o resultado sai no log como `[VIDA]`).

## Ligar
1. Copie `java/dev/spacecraft/life/` para `src/main/java/dev/spacecraft/life/`. Só arquivos novos.
2. Em `SpaceCraft.java`, no fim do construtor: `dev.spacecraft.life.Life.init(bus);` (não precisa do container).
3. `python3 ferramentas/juntar.py recursos <src/main/resources>`. Ele une as etiquetas de mesmo caminho em vez de substituir e não troca imagem nem modelo de item que você já tenha. Os blockstates das máquinas são trocados pelos meus, que usam `facing`, `lit` e `charge`.
4. Em `ShipEntity.tick()`, no lado do servidor: `for (var e : getPassengers()) dev.spacecraft.life.env.Air.addShelter(e);`. Sem isso o piloto fica sem ar dentro da nave.

Os textos ficam em `assets/spacecraft_life/lang/`, para não disputar arquivo com os seus.
Itens de mundos que outra parte já registrou são pulados sozinhos. Não mexo em gravidade.
O alumínio vem do minério de bauxita da Terra, gerado por `neoforge/biome_modifier`.

## Segunda parte (mesa, morte, temperatura)
Conferida com `-Pcena=morte` (16 de 16). Copie de novo `java/` e rode de novo o `juntar.py`.
- **Voo:** no servidor, em `ShipServer.state`, quando `m.jumped()` for falso: `gasto += Fuel.burn(nave.sheet(), nivel, de, para, m.main(), m.vertical())`. Desconte do tanque quando passar de 1 mB.
- **Nave:** `ShipEntity` implementa `dev.spacecraft.life.ship.Vessel`. Ate la a mesa so le a nave posta no espaco dela, e o soldador e o abastecimento nao tem onde agir (ainda sem teste com nave de verdade).
- **Morte:** `env/Rescue.java` cuida de tudo por eventos, nada a ligar.
- **Segredo pedido por Uelder:** nenhum texto do jogo diz que acelerar gasta mais.

## Terceira parte (Create, JEI, Ponder)
Exige o Create: `create/` traz `build.gradle`, `gradle.properties` e `neoforge.mods.toml` prontos.
1. Apague `data/spacecraft/recipe` que veio de mim, senão sobram receitas antigas. Copie `java/` de novo e rode o `juntar.py`.
2. `Vessel.mass()` vale 1; devolva o peso da nave ali, e ligue `Fuel.mass = item -> peso` no init, para a mesa somar carga e peças.
3. Nada mais a ligar: o JEI acha `life/jei/LifeJei` sozinho, e só se estiver instalado; os tutoriais entram por `life/ponder/LifePonder`.

Máquinas agora são `KineticBlockEntity`: quem guardava dados com `saveAdditional` usa `write` e `read`.
Conferido com `-Pcena=create` (13 de 13), `-Pcena=vida` (25 de 25), `-Pcena=morte` (16 de 16) e `-Pcena=tutoriais` (só fotos).

## Outras frentes
- **Bichos:** quem rouba calor chama `Survival.stealHeat(jogador, graus)`. Para o `HeatStealEvent`: `NeoForge.EVENT_BUS.addListener((HeatStealEvent e) -> { Survival.stealHeat(e.getPlayer(), e.getDegrees()); e.setCanceled(true); });`. Ainda não testado junto, a classe não estava na fonte.
- **Clima e radiação de um ponto:** `Climate.at(level, pos)`. **Ar de uma sala:** `Air.breathable(level, pos)`.

## Falta
Várias peças do nível 2 em diante, metais, ligas e os trajes explorador e profundo ainda não têm desenho (a lista está em `ferramentas/pendencias.json`). Até chegarem, aparecem como textura ausente.

## Refazer os recursos
`python3 ferramentas/gen.py <saida> /mnt/project-files/universo <pasta com entregas/texturas>`. Ele para com erro se alguma nave ficar impossível de fabricar.
