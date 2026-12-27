# Combustíveis: o que falta (27/12/2026)

## Pronto
7 máquinas, 21 fluidos, sismógrafo, 46 receitas e páginas do JEI. A cena `combustivel` passou em 15 de 15 conferências. Já está no main.

## Em andamento (branch `combustiveis`)
- [ ] Ver no jogo os 6 tutoriais do Ponder (`fuel/ponder/FuelPonder.java`): já compilam, ninguém viu ainda.
- [ ] Juntar a branch ao main.

## Ainda sem teste
- [ ] Usina criogênica puxando o ar de outros planetas (Marte, Titã, gigantes, lugares sem ar).
- [ ] Colocar e quebrar as máquinas à mão em sobrevivência.
- [ ] Receitas das máquinas em um fabricador mecânico do Create de verdade.
- [ ] Servidor com mais de um jogador.
- [ ] Explosão atingindo uma máquina.

## Esperando Uelder
- [ ] Opinião sobre as fotos e o vídeo.

## Como refazer a arte
`python3 tools/combustiveis/export.py src/main/resources` gera modelos, texturas dos fluidos, receitas, traduções e cenários. Apagar depois o `fuel_tags.json` que sobra em `src/main/resources`. Conferir o `git diff` antes de guardar: outras frentes podem ter mexido nesses arquivos.
