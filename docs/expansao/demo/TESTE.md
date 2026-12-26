# Etapa 9 da demo: teste geral

## 1. Simulação sem janela (pronta)
`gradlew :tools:testeDaDemo` joga 60 dias nas duas origens, em 20 sementes e três jeitos: **parado**, **trabalhador** e **curioso** (conversa até 6 vezes por dia, responde ao acaso e viaja). São 120 partidas em pouco mais de um minuto; o relatório sai em `build/relatorio/demo.md`. Falha se:
- houver exceção, conversa sem saída, fala vazia ou marca sem trocar;
- o fim da demo não sair, sair curto ou com trecho repetido, ou o Cap. I acabar sem epílogo;
- o dinheiro ficar negativo ou o trabalhador passar fome (90);
- o save dos dias 15, 30, 45 e 60 carregar diferente, ou o mundo mudar conforme o tamanho do salto de tempo.

Opções: `-Psementes=20`, `-Pthreads=4`, `-Ppolitica=curioso`.

## 2. Jogo com janela oculta
`gradlew :game-client:fumaca`, `vt01`, `vt03` e `at16`, um de cada vez e com outros jogos fechados.

## 3. Desempenho
`gradlew :game-client:bench -Parea=vila -Pcmds="hora 12;zoom 1"` mede em 1920×1080 com a janela oculta. Fixar sempre o zoom. `-Ptela` mede em tela cheia.

## 4. Duas pessoas jogando
Cada uma joga cerca de 40 minutos, uma por origem, sem ajuda. Quem conhece o jogo fica com Fornal; quem nunca viu, com Covelas. Não explique nada: o que a pessoa não entender é o resultado do teste.

Anotar, com a hora do jogo:
1. Nos primeiros 5 minutos, soube o que podia fazer? O que fez primeiro?
2. Descobriu sozinha o caderno (J), a mochila (I) e o mapa (M)?
3. Alguma conversa pareceu repetida, sem sentido ou com resposta que não combina?
4. Ficou sem saber o que fazer? Em que momento?
5. Dinheiro: sobrou, faltou, teve em que gastar?
6. Algo travou, engasgou, sumiu ou ficou por cima de outra coisa?
7. Pararia de jogar em algum ponto? Qual?

Para mandar um problema: a hora do jogo, onde estava, uma captura e, se der, o arquivo de log do jogo.
