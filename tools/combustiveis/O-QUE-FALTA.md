# Combustíveis: o que falta (27/12/2026)

## Pronto
7 máquinas, 21 fluidos, sismógrafo, 47 receitas e páginas do JEI. Já está no main.

Na branch `combustiveis`, conferido no jogo:
- 6 tutoriais do Ponder (cena `combustivel-tutoriais`).
- Fabricador mecânico do Create faz as 7 máquinas; colocar, faltar espaço, quebrar e explodir (cena `combustivel-diagnostico`).
- Usina criogênica lê os gases da ficha de cada mundo. Novo tipo de ar: nitrogênio.
- Servidor separado abre sem erros.

## Falta
- [ ] Juntar a branch ao main ("Construir o mod espacial").
- [ ] Jogar em servidor com mais de um jogador.
- [ ] Usina em planetas gerados: a conta lê `conditions.gases`, mas só os mundos fixos foram vistos no jogo.

## Esperando Uelder
- [ ] Opinião sobre as fotos e o vídeo.

## Como refazer a arte
`python3 tools/combustiveis/export.py src/main/resources` gera modelos, texturas dos fluidos, receitas, traduções e cenários. Apagar depois o `fuel_tags.json` que sobra em `src/main/resources`. Conferir o `git diff` antes de guardar: outras frentes podem ter mexido nesses arquivos.
