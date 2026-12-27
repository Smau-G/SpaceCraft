# O que falta nesta parte (mundos, sistemas, gerador)
Atualizado em 27/12/2026, 14:50 de Brasília. Ramo do repositório: `universo`.

## Pronto
- 49 fichas de mundo, 17 sistemas, 420 bichos, 337 itens, 21 receitas (`mundos/`, `itens.json`, `receitas.json`). `ferramentas/validar.py` passa.
- Terrenos em Java de 23 mundos: Vênus, Europa, Mercúrio, Io, Titã, Plutão, Ceres, Fobos, Ganimedes, Calisto, Encélado, Jápeto, Miranda, Tritão, Caronte, Deimos, Planeta Nove e as seis primas da Terra. Entregues em `spacecraft/entregas/mundos/`. Vistos só na prévia fora do jogo.
- Gerador versão 3 (`gerador/`): primas da Terra geradas, raras, cerca de 1 a cada 364 sistemas, com todas as medidas perto das da Terra.

## Em andamento
1. Teste completo da versão 3 do gerador, 20 mil sistemas. O curto, de 4 mil, passou em tudo menos na parte de cada tema, que falha por azar em amostra pequena.

## Falta fazer
2. Terrenos dos sistemas famosos: proxima_b, trappist_1e, trappist_1f, farewell, twinshade, janssen, draugr, poltergeist, sirius_mirror, shallows, hardcloud, daybreak, tarval, endless_shelf. A receita de cada um está no campo `terrain` da ficha.
3. Terreno dos mundos gerados: uma classe que lê tema, formações e plantas do gerador e usa as peças de `Relief.java`.
4. Explicação `03-CONDICOES-E-VIDA.md`: como gravidade, pressão, gases e temperatura decidem bicho e planta.
5. Acertar textos antigos: `00-REGRAS.md`, `01-NAVEGACAO-E-PERDIDO.md` parte 7 (49 discos), `gerador/LEIA.md`.
6. `validar.py`: conferir também que cada prima da Terra tem ar, madeira, comida e todos os minérios comuns.
7. Quando o Create Hemomancia tiver arquivos, escolher o que cada vaga de `magia-vagas.json` solta.

## Depende da construção do mod
- Ligar os terrenos em `Surfaces.java` e registrar os fluidos `liquid_methane` e `ceres_brine`.
- Ligar o gerador: hoje `Universe.system()` só devolve o Sol. Usar a seed do mapa, e dar uma vaga no cosmos a cada sistema na primeira visita.
