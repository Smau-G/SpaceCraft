# Sobrevivência, máquinas e Create: o que falta

Código em `src/main/java/dev/spacecraft/life`, geradores em `tools/life`, ramo `sobrevivencia` do repositório.

Trabalho parado a pedido do Uelder em 27/12, 18:13 UTC. Retomar só quando houver pedido novo.

## Pronto e conferido no código junto com a main de 27/12 (d19c6e6)
- Dínamo, motor de tração, eixo atrás das 8 máquinas, chave inglesa, óculos, textos do Shift, JEI e Ponder no formato do Create (cena `create`, 13 de 13).
- Tabela de trajetória, mortes, temperatura (cena `morte`, 16 de 16); base, ar e máquinas (cena `vida`, 25 de 25).
- Barômetro, termômetro, gravímetro, radiômetro e Analisador Planetário com relatório (cena `medir`, 3 de 3), também nos planetas gerados (128 mundos lidos no teste de servidor).
- `Walls.of(BlockState)`: isolamento e resistência de cada bloco como parede de nave.
- Servidor sem tela: `./gradlew runGameTestServer`.
- Receitas antigas de combustível retiradas.

## Falta, em ordem
1. Já está na main (até e841aecb). Repetir as cenas nela: depois da junção só rodei os testes no meu ramo.
2. "Criar a nave habitável" trocar as etiquetas de parede dela por `Walls.of`.
3. Nunca testados: soldador e abastecimento com nave de verdade, roubo de calor pelos bichos, aviso de anoitecer, vários jogadores.
4. Cabo de energia e cano ainda não parecem do Create.
5. Desenhos que faltam: lista em `tools/life/pendencias.json`.
6. Telas novas "Latão e ponteiros": aplicar quando a arte entregar.
7. Cadeia de receitas da máquina da incursão: combinar com "Criar buracos negros e incursões".

## Como trabalhar
Tudo é feito dentro do repositório. Recursos: `python3 tools/life/gen.py <saida> <pasta universo> <pasta com entregas/texturas> --provisorio`, depois `python3 tools/life/juntar.py <saida> src/main/resources`.
Testes: `./gradlew runClient -Pcena=<nome>`; o resultado sai no log como `[VIDA]`.
