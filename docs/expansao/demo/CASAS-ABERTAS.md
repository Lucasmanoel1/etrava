# Casas abertas: toda porta tem alguém atrás

Pedido do diretor (2026-12-25): entrar em toda casa, falar com todo mundo, ver móveis diferentes conforme o dono e **não** ser o centro das atenções: ser ignorado, ouvir grosseria, não passar da sala, ser posto para fora. Vem da frustração com jogos abertos em que a porta é pintura.

**É feature ou objetivo?** As duas coisas. A regra é uma feature, está pronta e serve para qualquer casa (D-239). Encher o mundo com ela é o objetivo longo, feito em ondas.

**Estado:** piloto de cinco casas na Rua das Lanternas (D-239), as nove de Covelas (D-243, `COVELAS-CASAS.md`), as oito portas do Fundo e do Meio de Fornal (D-245, `FORNAL-CASAS.md`) e as catorze de Brasa-Velha (D-246, `BRASA-CASAS.md`), no portão do diretor.

## A ideia em uma frase
O jogo não promete que toda casa abre. Promete que **toda porta responde**, e que atrás dela há uma vida que não estava esperando por você.

## Três degraus
| Degrau | O que é | Custo |
|---|---|---|
| **1. A voz** | Bate-se e alguém responde, manda embora ou não atende. Sem interior. | Só texto: 4 a 6 falas |
| **2. O cômodo** | Entra-se. Móveis do ofício de quem mora, um lugar proibido, gente com rotina e falas soltas. | Um mapa pequeno, 1 ou 2 moradores, 1 ou 2 coisas para examinar |
| **3. A pessoa** | Tem conversa própria, relação, segredo ou arco. | O de um personagem inteiro |

Toda casa começa no degrau 1. Sobe quem merecer, e o jogador nunca encontra porta muda.

## As regras da casa (prontas)
- **A porta** depende da hora, de quem está em casa e acordado, e do que a pessoa acha de você. Há quem abra a todos, só a conhecidos ou a ninguém.
- **Conhecido se fica aos poucos:** cumprimentar uma vez por dia soma 1 de opinião, até 10. Insistir no mesmo dia não soma.
- **A parte reservada:** entrar no quarto rende um aviso e seis segundos para voltar. Ficar, ou repetir, é rua.
- **A visita acaba.** Depois de uma ou duas horas a pessoa manda você embora, sem rancor.
- **Posto para fora** custa opinião e a porta fica fechada por um ou mais dias. Roubar ou agredir termina a visita na hora.
- **Casa sem tranca e vazia:** entra-se. Quando a pessoa chega, você é um estranho dentro da casa dela, e a história corre como qualquer ato visto.
- **Ninguém para a vida por você:** quem mora trabalha, come e dorme na hora dele. Várias falas são recusa, resmungo ou resposta a outra pessoa.
- **Falas soltas não se repetem** até acabarem, e mudam com hora, tempo, lugar e opinião.

## O piloto
| Casa | Quem | O que ela testa |
|---|---|---|
| Do varal | Marga Wenk, lavadeira, e Otto, 17 anos | Recebe todos; o lençol separa o quarto; o filho ignora você |
| Das janelas tapadas | Anton Grau, vidraceiro | Só abre a conhecidos; ele janta na rua às 17 h |
| Dos dois turnos | Ivo Brandt e Karl Moss | Ninguém liga para você; só reagem se mexer nas coisas deles |
| O porão | Nadia Fenn, operária dos fósforos | Sem fechadura; entrar com ela fora é invasão; o que há para roubar faz falta |
| Do andaime | só a voz | Degrau 1 |

## Móvel conta quem mora
Antes de montar uma casa, responder a três perguntas: **de que ela vive, o que falta ali, o que ela esconde de visita.** Cada resposta vira um objeto. Regra de corte: se dá para trocar os donos de duas casas sem ninguém notar, uma delas não está pronta.

Reaproveitar móvel é permitido; repetir arranjo, não. Cada onda pode criar até seis móveis novos.

## Censo das portas fechadas
Contagem pelos pontos dos mapas em 2026-12-25; as oficinas entram na onda do bairro delas.

| Lugar | Portas | Observação |
|---|---|---|
| Rua das Lanternas | 5 | feitas |
| Covelas | 9 | feitas (D-243) |
| Fornal, o Fundo | 4 | feitas (D-245): três cômodos e uma voz |
| Fornal, o Meio | 4 | feitas (D-245): Hask e Trenk moram nas duas do traçado; o cortiço é voz |
| Brasa-Velha | 14 | feitas (D-246): cinco cômodos e nove vozes |

## Ondas
1. **Covelas.** Feita: nove interiores com as paredes que a vila já tinha.
2. **Fornal, Fundo e Meio.** Feita nas portas que já existiam; as próximas entram junto com as ondas de `FORNAL-GRANDE.md`: toda casa nova já nasce no degrau 1.
3. **Brasa-Velha.** Feita: cinco cômodos; nove portas só com a voz.
4. **Figurantes:** quem passa na rua não ganha nome nem casa; ganha resposta. É limite de propósito.

Cada onda para no diretor. Se uma casa do piloto parecer vazia, corrige-se a regra antes de fazer mais.

## Fica de fora, por enquanto
- Arrombar fechadura e ladrão profissional: é da versão do submundo.
- Comprar casa ou mobiliar.
- Morador que vai à guarda ou chama vizinho. Boa ideia para depois do posto da guarda (onda 3 de Fornal).
- Nome e casa para cada figurante da multidão.

## Como testar
`CasasTest` cobre as regras. A cada casa nova: `validateContent`, alcance de todo ponto do cômodo (no mesmo teste), fumaça e captura do interior.
