# Perigos do espaço: piratas, naves perdidas e monstros

**Para encaixar:** `bash ferramentas/encaixar.sh <pasta do mod>`. Copia `java/` e `recursos/`, junta idiomas, tags e tabelas sem apagar nada, e põe `Peril.init(bus)` em `SpaceCraft.java`. Pode rodar de novo.
**Precisa de** `dev.spacecraft.hangar.ShipDamage` (entregas/naves). Se ela ainda não estiver no mod, use `ferramentas/provisorio/ShipDamage.java.txt` só até lá.

## O que tem
| id | nome | o que faz |
|---|---|---|
| hull_ripper | Rasga-Casco | agarra a nave e rói 3 de casco a cada 1,5 s; solta se a nave girar com força ou se levar 16 de dano |
| star_eater | Apaga-Estrelas | atravessa a nave (22 de dano); não acha nave com motor desligado |
| raider_skiff | Gralha | pede 3 pilhas pelo rádio (clique no chat ou `/gralha pagar`); sem pagamento, atira; nave quebrada é abordada e perde 4 pilhas; o roubo cai de volta se a Gralha for derrubada |
| raider, raider_captain | Saqueador, Capitão | atiram, dão coronhada, cortam casco de nave perdida para chegar em você |
| wreck_stowaway | Clandestino | dorme dobrado na nave perdida; luz 9 ou mais o paralisa |
| castaway | Náufrago | três presentes de comida ou ar e ele retribui; em uma de cada cinco naves é isca |

Naves perdidas: 5 histórias (batida, roubada, roída, silenciosa, isca), montadas com 10 blocos novos, armários com saque e diário. Itens: `motion_tracker`, `ripper_hook`, `starless_hide`.

## Quando aparece
`Encounters.zone` segue a seção 8 de `universo/01-NAVEGACAO-E-PERDIDO.md`: nada perto da Terra nem de planetas, um encontro por vez, 15 min de sossego depois. Só no espaço, no sobrevivência.

## Testar
`/perigo piratas|capitao|rasga_casco|apaga_estrelas|nave_perdida` (operador, no espaço).
`./gradlew runClient -Pcena=perigos:retratos,ripper,eater,escuro,piratas,pagar,abordagem,chamado,isca,clandestino,naufrago,tripulacao,tabelas,nave-gnawed` (apague `run/saves/cena` antes).

## Falta
Sons próprios: hoje usa sons do mod que combinam. Assim que existir `entity.<id>.<nome>` no sounds.json, o código passa a usar sozinho.
