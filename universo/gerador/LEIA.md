# Gerador de sistemas

Dá um universo sem fim a partir de um número: a semente do mundo. O mesmo endereço devolve sempre o mesmo sistema, em qualquer ordem e em qualquer thread.

## Peças
| Arquivo | O que é |
|---|---|
| `estrelas.json` | 11 tipos de estrela, regras de órbita, tamanhos, cinturões, clima, sílabas dos nomes, setores reservados |
| `temas.json` | 37 temas de mundo, 3 deles só para primas da Terra: relevo, biomas, cores, perigos, estruturas, clima da música |
| `criaturas.json` | Bichos montados por peças: 22 corpos, com cabeça, dorso e pele |
| `raros.json` | 16 recursos raríssimos, minérios comuns, meteoros |
| `condicoes.json` | Gases, regras de vida, formações, plantas, vagas de magia e as medidas das primas da Terra (ver `../03-CONDICOES-E-VIDA.md`) |
| `povos.json` | Os 13 povos e onde vivem, e as peças para montar povos só de um mundo |
| `texturas-base.json` | 67 texturas cinza de 16x16, pintadas por mundo |
| `java/spacecraft/universe/` | O gerador, Java 21, sem Minecraft e sem bibliotecas |
| `relatorio-teste.txt` | Resultado do teste com 20 mil sistemas |
| `exemplos.json` | 12 sistemas prontos para olhar |

## Usar no mod
```java
Catalog catalog = new Catalog(nome -> lerRecurso("spacecraft/generator/" + nome));
UniverseGenerator gen = new UniverseGenerator(sementeDoMundo, catalog);
int quantos = gen.systemCount(x, y, z);              // setor de 8 anos-luz
Model.StarSystem s = gen.system(x, y, z, i);         // estrela, órbitas, planetas, luas, cinturões, raros
Model.Planet p = gen.body("gen/3_0_-2/1/4");         // um mundo pelo id
Model.Disc d = gen.disc(p.id());                     // lugar do disco e semente da música
String elui = gen.giantPeople(p);                    // povo nas nuvens de um gigante, ou null
Map<String, Object> ficha = Export.world(p, catalog); // mesma ideia das fichas de mundos/
```
Se o código só tiver um índice por sistema, basta contar os setores em espiral a partir do Sol e guardar (x, y, z, i).

Atenção: `Export.world` usa alguns nomes de campo diferentes de `mundos/*.json` (`day_length` em vez de `day_ticks`, por exemplo) e traz `tints`. Quem ligar os dois faz essa ponte num lugar só.

## Regras que o teste garante
- Até 30 planetas, luas e cinturões por sistema, para caber com duas estrelas nas 32 vagas do código, raio de 20 a 320 u, tudo dentro de 190 mil u, nenhuma órbita se cruza.
- Tema nunca repete no mesmo sistema enquanto houver outro que sirva.
- Chão, planta, fluido e céu sempre se distinguem.
- Em cada cubo de 2x2x2 setores há um sistema **refúgio**: mundo ameno e combustível.
- Nenhum sistema gerado cai em cima do Sol ou dos sistemas famosos.

- Prima da Terra é rara e passa em todas as medidas; dá para recomeçar a vida nela.
- O espaço não acaba e a mesma seed dá sempre o mesmo universo.

## Versão 3
Mudou o limite de corpos (30) e entraram as primas geradas. `Model.Planet` ganhou o campo `earth`. Sistemas salvos com a versão 2 podem mudar.

## Cuidados
- `UniverseGenerator.VERSION` muda quando a conta muda. Guarde a versão junto de cada sistema já visitado, senão uma atualização corta o terreno no meio.
- Mexer em peso, faixa ou lista dos JSON também muda o universo. Depois do lançamento, só acrescentar com versão nova.
- Os blocos gerados são poucos e fixos (`gen_*`). A cor vem da posição: o pintor de blocos pergunta em que mundo o bloco está. O item guarda a cor num componente.
- Recomendação ainda **não testada em jogo**: guardar em memória a ficha dos últimos 64 mundos, e perguntar "que corpo é este?" uma vez por chunk.

## Refazer o teste
```
javac -d saida java/spacecraft/universe/*.java
java -cp saida spacecraft.universe.UniverseTest .                  # 20 mil sistemas, alguns minutos
java -Dsystems=3000 -cp saida spacecraft.universe.UniverseTest .   # volta rápida
```
Com amostra pequena, o teste de distribuição dos temas pode falhar por azar (tema abaixo de 1%): vale o resultado com 20 mil.
