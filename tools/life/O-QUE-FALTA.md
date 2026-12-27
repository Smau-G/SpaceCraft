# Sobrevivência, máquinas e Create: o que falta

Código em `src/main/java/dev/spacecraft/life`, geradores em `tools/life`, ramo `sobrevivencia` do repositório.

## Pronto
- Dínamo, motor de tração, eixo atrás das 8 máquinas, chave inglesa, óculos, textos do Shift, JEI e Ponder no formato do Create (cena `create`, 13 de 13; `vitrine`, 4 de 4).
- Tabela de trajetória, mortes, temperatura (cena `morte`, 16 de 16).
- Barômetro, termômetro, gravímetro, medidor de radiação, Analisador Planetário com relatório (cena `medir`, 3 de 3). Usam as fichas dos mundos.
- Receitas antigas de combustível retiradas.

Esses testes rodaram na minha cópia antiga, antes de juntar com o ramo principal de 27/12, 17:42 UTC.

## Falta, em ordem
1. Rodar `create`, `medir`, `vida`, `morte` e `tutoriais` no ramo já juntado.
2. Analisador Planetário: antena com ruído nas faces e visual abaixo do nível do Create.
3. Energia, oxigênio e temperatura da nave: contas por tamanho, tripulação e tempo de viagem; painel solar fixo e giratório; paredes com isolamento e resistência. Combinar com "Criar a nave habitável".
4. Tutorial do Ponder dos instrumentos.
5. Servidor dedicado: nunca foi ligado.
6. Mundos gerados no Analisador Planetário: ler os dados que o gerador exporta.
7. Desenhos que faltam: lista em `tools/life/pendencias.json`.
8. Nunca testados: soldador e abastecimento com nave de verdade, roubo de calor pelos bichos, aviso de anoitecer.
9. Cabo de energia e cano ainda não parecem do Create.
10. Telas novas "Latão e ponteiros": aplicar quando a arte entregar.

## Testar
`./gradlew runClient -Pcena=<nome>`; o resultado sai no log como `[VIDA]`.
