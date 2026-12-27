# Perdidos no espaço: o que a pesquisa vira no jogo

Regra: tirar a ideia e a tensão, nunca a cara, o nome ou a história. Onde o jogo entra: seção 8 de `/mnt/project-files/universo/01-NAVEGACAO-E-PERDIDO.md`.

## O que funciona em cada obra
| Obra | O que prende | O que vira no jogo |
|---|---|---|
| Alien (1979) | O sinal recebido era um aviso, não um pedido de socorro. O monstro fica quase sempre na sombra; o diretor dizia que vale mais o que você acha que viu. A equipe caça com um rastreador que só mostra que algo se mexe. Atirar nele estraga a própria nave | Naves perdidas com sinal de rádio que às vezes mente. Um clandestino que se ouve bem antes de se ver. Um rastreador que apita sem dizer o que é |
| Perdido em Marte | Uma falha puxa a outra, e a saída é juntar o que sobrou: comida plantada no próprio adubo, água tirada de combustível, sonda velha virando rádio, veículo desmontado para ficar leve | Destroço é fonte de peça. O que se acha lá conserta a sua nave no lugar |
| Predador e Alien vs. Predador | Caçador com código: escolhe presa forte, poupa quem não pode lutar, larga a arma para igualar o duelo | Fica com "Criar alienígenas e invasões" (o Sarn). Aqui só a ideia de que os perigos do espaço também se enfrentam entre si |
| Sunshine, O Enigma do Horizonte | Achar a nave que sumiu antes da sua, e entender aos poucos o que houve | Cada destroço tem uma causa, e a causa se lê nas paredes, no estrago e no diário |
| The Expanse | Nave vazia, presa a um asteroide, com algo dentro | Destroço que já tem morador |
| Gravidade, histórias de isolamento | Socorro longe demais, ar contado, silêncio | Dentro do destroço não há ar, só o som do próprio traje e o que vem pelo casco |
| Histórias de naves fantasmas | Entram três e voltam quatro; saqueadores disputam o mesmo achado | Náufrago que pode ser isca; piratas que chegam enquanto você saqueia |

Lido para isto: verbete de Alien na Wikipédia, resumo de Perdido em Marte no LitCharts, regras da caça no AvP Central, lista de naves assustadoras do Space.com, cinco histórias de naves fantasmas na Reactor e "Space Isolation Horror" no TV Tropes. Sunshine, O Enigma do Horizonte e The Expanse vêm da lista do Space.com.

## Quem existe
| Id | Nome | O que é | Aviso | Como se vence |
|---|---|---|---|---|
| `hull_ripper` | Rasga-Casco | Bicho do vácuo do tamanho de um cavalo. Plana entre pedras, crava os ganchos na nave e mói o casco | Pancada surda e raspar no casco | Sair e bater nele, ou acelerar e girar até soltar |
| `star_eater` | Apaga-Estrelas | Enorme, preto, raro. Come luz e metal. Não se vê o bicho, se vê as estrelas sumindo | Estrelas apagando num pedaço do céu, rádio mudo | Apagar os motores e esperar, ou acertar as brasas da boca quando abre |
| `wreck_stowaway` | Clandestino | Mora em nave perdida. Achatado, dobra-se para caber em duto e abre-se como guarda-chuva | Rastreador, batidas na parede, luz que apaga | Luz forte trava ele; no escuro ele corre |
| `raider` e `raider_captain` | Saqueador e Capitão | Gente que se perdeu e não voltou. Traje remendado com pedaço de nave dos outros | Rádio: pedem a carga antes de atirar | Pagar, fugir ou lutar |
| `raider_skiff` | Gralha | Nave pequena deles, torta, feita de três naves | Ponto vermelho no radar | Derrubar vira destroço para saquear |
| `castaway` | Náufrago | Pessoa perdida num destroço, com pouco ar. Troca informação por ar e comida | Pedido de socorro | 1 em 5 é isca dos piratas |

## Regras de justiça
- Nada ataca sem aviso. Piratas falam antes de atirar.
- Um encontro por vez, e 15 minutos de sossego depois.
- Todo perigo tem uma saída sem arma.
- Bater na nave usa `dev.spacecraft.hangar.ShipDamage.hit` (thread das naves).
