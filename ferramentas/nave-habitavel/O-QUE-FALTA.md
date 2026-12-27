# Nave habitável: o que falta

Parado a pedido de Uelder em 27/12/2026, 18:14 UTC. Só retomar quando Uelder pedir.

Código: repositório Smau-G/SpaceCraft, branch `nave-habitavel` (já contém o `main` das 18:06 UTC), pacote `dev.spacecraft.habitat`. Scripts de arte e de cena em `ferramentas/nave-habitavel/`.
Cenas: `gradle runClient -Pcena=` com `hab:prova` (Lua a Marte), `hab:filme` (vídeo), `hab:acoplar`, `hab:tutoriais`, `hab:terra`, `hab:gigante`.

## Pronto e visto em jogo
- Casco livre, rampa, motores, asas solares, tanques do Create, peso, combustível, ar, energia, decolagem, órbita, viagem Lua a Marte e pouso
- Painel com tempo, combustível, ar e energia da viagem; painel solar giratório
- Acoplar duas naves habitáveis, atravessar, viajar juntas e soltar
- Receita de toda peça e 3 tutoriais (vistos antes dos últimos ajustes)
- Sair da Terra e voltar com eixo do Create girando; fogo da descida nas janelas
- Nave gigante de teste (96x40x200, 135 mil blocos): decola e entra em órbita, com uma parada de cerca de 1,5 s na decolagem. Pouso dela não testado. Limite atual: 256x128x256 e 250 mil blocos de casco

## Primeiro ao retomar
- [ ] DEFEITO: parede fraca não queima na descida. `Works.scorch` só age se `h.weak > 0`, e `h.weak` só é refeito na vistoria (a cada 600 ticks, `Habitats.step`). No teste o vidro foi posto em órbita e a vistoria só o viu depois do fogo (fracas=3, furo=null). Sugestão: marcar a vistoria para logo quando um bloco do casco muda, ou refazer ao começar a descida. Depois rodar `hab:terra`
- [ ] Vazamento de ar em voo: nunca visto em jogo
- [ ] Rodar `hab:prova` de novo: depois da junção com o `main` só `hab:terra` foi rodada; as paredes agora usam `life.ship.Walls`

## Conferir em jogo
- [ ] Vários jogadores; servidor dedicado
- [ ] Estruturas móveis do Create a bordo
- [ ] Nave pequena de verdade acoplando na grande (a thread das naves desenha as acopladas a partir de `Habitat.guests`)
- [ ] Tutorial dos sistemas depois da mudança de escala

## Depois
- [ ] Tutorial de acoplar
- [ ] Escolher o local de pouso (hoje é o lugar mais plano perto da origem do mundo)
- [ ] Sons, peças de anel e cilindro, antena, interior da Ciranda e da Harpia
- [ ] LEIA-ME; juntar o ramo no `main`
