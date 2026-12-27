# Parado em 27/12 a pedido do coordenador. Para retomar:

1. `g_fauna.py`: sons dos 24 bichos novos (Vênus, Lua, Marte, Cinturão, Europa), pedidos pela thread dos bichos. Escrito, mas ainda NÃO rodou até o fim: parou em um import que faltava (já corrigido). Nenhum som dele foi gerado nem entregue.
   Copiar para junto de `ferramentas/*.py`, rodar, depois `assemble.py`, `dup.py` (procura repetidos), teste no jogo (`-Pcena=sons`) e `deliver.py`. Avisar a thread dos bichos. Vênus e Lua têm prioridade.
2. Próximo grupo de sinfonias: Mercúrio, Fobos e Deimos (campo `music` da ficha de cada mundo). Nada escrito ainda. O coordenador liberou seguir em grupos pequenos, os mundos mais perto primeiro, sem esperar o sim do Uelder; ele ainda pode mudar o rumo.
3. `alsoft.conf`: grava o áudio do jogo em .wav sem placa de som (`ALSOFT_CONF=...`). Se o jogo travar ao abrir, o mundo de teste `run/saves/cena` ficou velho: comece com um novo.

As gravações de base não estão aqui: clonar de novo os repositórios citados em FONTES.md, nos caminhos do começo de `lib.py`.
4. Dois ajustes apontados pelos testes: os três `entity.rust_strider.sail_snap` ainda são parecidos (0,67), e o laço `machine.crusher` termina uns 5 dB mais baixo do que começa e pode pulsar na emenda.
5. Pedido da thread "Criar alienígenas e invasões" (27/12), depois dos bichos de Vênus e da Lua. Fotos em `entregas/alienigenas/fotos/`. Nada escrito ainda.
   - **Tarv**, povo cego que caça pelo som (madeira oca, sopro e cobre, nada de rugido). `entity.tarv_scout`, `tarv_soldier`, `tarv_shieldbearer`, `tarv_breaker`, `tarv_commander`: ambient, hurt, death, listen (leque de placas se abrindo), strike.
     Extras: soldier e commander: charge (1 s subindo), tone (nota sólida que sai da lança); scout: horn (corneta de alarme, 2 toques); commander: horn (grave); shieldbearer: block, stun; breaker: slam (sino enorme batendo no chão).
     `entity.tarv.static` (chiado de rádio), `entity.tarv.hum` (zumbido distante da nave), `entity.tarv.fleet_horn` (toque da frota, 5 s, ouvido no céu todo), `entity.tarv.answer` (nota pura e longa); `entity.tarv_pod`: land (impacto), open, lift.
   - **Numi**, mercadores baixos de tromba, amigáveis (murmúrio nasal, guizos, tecido). `entity.numi_trader`, `numi_porter`, `numi_guide`, `numi_cook`: ambient, hurt, death, greet, refuse. `numi_porter`: strike (empina e investe).
